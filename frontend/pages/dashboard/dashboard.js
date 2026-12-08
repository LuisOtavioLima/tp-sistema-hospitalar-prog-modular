// Dashboard: visão geral do dia com os dados reais da API.
// Os números do topo vêm das listas (pacientes, consultas, internações e quartos)
// e os cards de modalidade e profissional vêm de GET /indicadores.

import { api } from "../../assets/js/api.js";
import { escaparHtml, formatarData, hojeIso, paraIso, plural } from "../../assets/js/helpers.js";

const SITUACOES_CONSULTA = {
    AGENDADA: { texto: "Agendada", classe: "dash-selo--agendada" },
    CONFIRMADA: { texto: "Confirmada", classe: "dash-selo--agendada" },
    EM_ATENDIMENTO: { texto: "Em atendimento", classe: "dash-selo--atendimento" },
    CONCLUIDA: { texto: "Realizada", classe: "dash-selo--realizada" },
    CANCELADA: { texto: "Cancelada", classe: "dash-selo--realizada" },
    NAO_COMPARECEU: { texto: "Não compareceu", classe: "dash-selo--realizada" },
};

export async function init() {
    const hoje = hojeIso();
    document.getElementById("dash-subtitulo").textContent = `Visão geral do dia · ${formatarData(hoje)}`;

    try {
        // as cinco requisições saem juntas; a página espera todas
        const [pacientes, consultasHoje, internacoes, quartos, indicadores] = await Promise.all([
            api.get("/pacientes"),
            api.get(`/consultas?data=${hoje}`),
            api.get("/internacoes?ativas=true"),
            api.get("/quartos"),
            api.get("/indicadores"),
        ]);

        mostrarResumo(pacientes, consultasHoje, internacoes, quartos, indicadores, hoje);
        mostrarConsultasDeHoje(consultasHoje);
        mostrarOcupacaoPorAndar(quartos);
        mostrarAltasPrevistas(internacoes, hoje);
        mostrarContagem("dash-modalidades", indicadores.atendimentosPorModalidade,
            "Nenhum atendimento registrado ainda.");
        mostrarContagem("dash-profissionais", indicadores.atendimentosPorProfissional,
            "Nenhum profissional realizou atendimentos ainda.");
    } catch (erro) {
        const estado = document.getElementById("dash-estado");
        estado.textContent = erro.message;
        estado.hidden = false;
    }
}

function mostrarResumo(pacientes, consultasHoje, internacoes, quartos, indicadores, hoje) {
    texto("dash-pacientes", pacientes.length);
    texto("dash-pacientes-detalhe", `${plural(internacoes.length, "internado agora", "internados agora")}`);

    const concluidas = consultasHoje.filter((c) => c.situacao === "CONCLUIDA").length;
    const restantes = consultasHoje.filter((c) => ["AGENDADA", "CONFIRMADA", "EM_ATENDIMENTO"].includes(c.situacao)).length;
    texto("dash-consultas-hoje", consultasHoje.length);
    texto("dash-consultas-detalhe",
        `${plural(concluidas, "realizada", "realizadas")} · ${plural(restantes, "restante", "restantes")} · `
            + `${plural(indicadores.consultasRealizadas, "concluída", "concluídas")} no total`);

    const altasHoje = internacoes.filter((i) => i.dataPrevistaAlta === hoje).length;
    texto("dash-internacoes", internacoes.length);
    texto("dash-internacoes-detalhe", `${plural(altasHoje, "alta prevista", "altas previstas")} para hoje`);

    const leitos = quartos.reduce((soma, q) => soma + q.capacidadeMaxima, 0);
    const ocupados = quartos.reduce((soma, q) => soma + q.ocupacaoAtual, 0);
    const porcentagem = leitos === 0 ? 0 : Math.round((ocupados / leitos) * 100);
    texto("dash-ocupacao", leitos === 0 ? "—" : `${porcentagem}%`);
    document.getElementById("dash-ocupacao-barra").style.width = `${porcentagem}%`;
    texto("dash-ocupacao-detalhe", leitos === 0
        ? "Nenhum quarto cadastrado."
        : `${ocupados} de ${leitos} leitos ocupados · ${plural(indicadores.quartosDisponiveis, "quarto", "quartos")} `
            + `com vaga, ${plural(indicadores.quartosOcupados, "lotado", "lotados")}`);
}

function mostrarConsultasDeHoje(consultas) {
    const corpo = document.getElementById("dash-consultas");
    if (consultas.length === 0) {
        corpo.innerHTML = `<tr><td colspan="5" class="dash-vazio">Nenhuma consulta marcada para hoje.</td></tr>`;
        return;
    }
    // a API já devolve em ordem de horário
    corpo.innerHTML = consultas.map((consulta) => {
        const situacao = SITUACOES_CONSULTA[consulta.situacao] ?? { texto: consulta.situacao, classe: "" };
        const tipo = consulta.especialidade || (consulta.tipo === "ROTINA" ? "Rotina" : consulta.tipo);
        return `
            <tr>
                <td class="dash-mono">${escaparHtml(consulta.horario.slice(0, 5))}</td>
                <td>${escaparHtml(consulta.paciente.nome)}</td>
                <td>${escaparHtml(consulta.profissional?.nome ?? "—")}</td>
                <td>${escaparHtml(tipo)}</td>
                <td><span class="dash-selo ${situacao.classe}">${situacao.texto}</span></td>
            </tr>`;
    }).join("");
}

function mostrarOcupacaoPorAndar(quartos) {
    const lista = document.getElementById("dash-andares");
    if (quartos.length === 0) {
        lista.innerHTML = `<p class="dash-vazio">Nenhum quarto cadastrado.</p>`;
        return;
    }
    // soma capacidade e ocupação de cada andar
    const andares = new Map();
    for (const quarto of quartos) {
        const andar = andares.get(quarto.andar) ?? { leitos: 0, ocupados: 0 };
        andar.leitos += quarto.capacidadeMaxima;
        andar.ocupados += quarto.ocupacaoAtual;
        andares.set(quarto.andar, andar);
    }
    lista.innerHTML = [...andares.entries()]
        .sort(([a], [b]) => a - b)
        .map(([numero, andar]) => barra(`${numero}º andar`, `${andar.ocupados}/${andar.leitos} leitos`,
            andar.leitos === 0 ? 0 : (andar.ocupados / andar.leitos) * 100))
        .join("");
}

function mostrarAltasPrevistas(internacoes, hoje) {
    const limite = new Date(`${hoje}T00:00:00`);
    limite.setDate(limite.getDate() + 3);
    const ate = paraIso(limite);

    // altas atrasadas também aparecem, porque ainda precisam ser registradas
    const proximas = internacoes
        .filter((i) => i.dataPrevistaAlta <= ate)
        .sort((a, b) => a.dataPrevistaAlta.localeCompare(b.dataPrevistaAlta));

    const lista = document.getElementById("dash-altas");
    if (proximas.length === 0) {
        lista.innerHTML = `<p class="dash-vazio">Nenhuma alta prevista para os próximos 3 dias.</p>`;
        return;
    }
    lista.innerHTML = proximas.map((internacao) => {
        const atrasada = internacao.dataPrevistaAlta < hoje ? " (atrasada)" : "";
        return `
            <div class="dash-alta">
                <div class="dash-alta__info">
                    <strong>${escaparHtml(internacao.paciente.nome)}</strong>
                    <span>Quarto ${internacao.quarto.numeroIdentificacao} · ${internacao.quarto.andar}º andar ·
                        Alta prevista ${formatarData(internacao.dataPrevistaAlta)}${atrasada}</span>
                </div>
                <a class="dash-botao dash-botao--secundario" href="#internacoes">Registrar alta</a>
            </div>`;
    }).join("");
}

// transforma um mapa { "nome": quantidade } em barras, da maior para a menor
function mostrarContagem(id, contagem, mensagemVazia) {
    const lista = document.getElementById(id);
    const itens = Object.entries(contagem ?? {}).sort(([, a], [, b]) => b - a);
    if (itens.length === 0) {
        lista.innerHTML = `<p class="dash-vazio">${mensagemVazia}</p>`;
        return;
    }
    const maior = itens[0][1];
    lista.innerHTML = itens
        .map(([nome, quantidade]) => barra(escaparHtml(nome), String(quantidade), (quantidade / maior) * 100))
        .join("");
}

function barra(rotulo, valor, porcentagem) {
    return `
        <div class="dash-andar">
            <div class="dash-andar__info"><span>${rotulo}</span><span>${valor}</span></div>
            <div class="dash-progresso"><div class="dash-progresso__barra" style="width: ${Math.round(porcentagem)}%;"></div></div>
        </div>`;
}

function texto(id, valor) {
    document.getElementById(id).textContent = valor;
}
