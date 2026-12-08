import { api } from "../../assets/js/api.js";
import { escaparHtml, formatarData, hojeIso, ligarBotoesDeFechar } from "../../assets/js/helpers.js";

const ITENS_POR_PAGINA = 8;

let internacoes = [];
let quartos = [];
let paginaAtual = 1;
let internacaoDaAlta = null; // internação aberta no modal de alta

// chamado pelo roteador (utils.js) toda vez que a página de internações é aberta
export async function init() {
    const pagina = document.querySelector(".int-pagina");
    ligarBotoesDeFechar(pagina);
    paginaAtual = 1;

    pagina.querySelector("[data-modal-alvo='modal-nova-internacao']")
        .addEventListener("click", abrirModalNovaInternacao);

    // qualquer mudança nos filtros volta para a primeira página da tabela
    pagina.querySelectorAll(".int-filtros input, .int-filtros select").forEach((campo) => {
        campo.addEventListener("input", () => {
            paginaAtual = 1;
            renderizarTabela();
        });
    });

    document.getElementById("int-tabela-corpo").addEventListener("click", tratarCliqueNaTabela);
    document.getElementById("int-paginacao-botoes").addEventListener("click", trocarPagina);

    document.querySelector("#modal-nova-internacao form").addEventListener("submit", registrarInternacao);
    document.getElementById("int-quartos-lista").addEventListener("click", avisarSeQuartoLotado);
    document.getElementById("int-entrada").addEventListener("change", ajustarMinimoDaAltaPrevista);
    document.querySelector("#modal-registrar-alta form").addEventListener("submit", confirmarAlta);

    await recarregar();
}

async function recarregar() {
    try {
        // as duas buscas não dependem uma da outra, então rodam ao mesmo tempo
        [internacoes, quartos] = await Promise.all([api.get("/internacoes"), api.get("/quartos")]);
        atualizarIndicadores();
        montarFiltros();
        renderizarTabela();
    } catch (erro) {
        mostrarEstadoNaTabela(erro.message, true);
        document.getElementById("int-paginacao-resumo").textContent = "";
        document.getElementById("int-paginacao-botoes").innerHTML = "";
    }
}

function atualizarIndicadores() {
    const hoje = hojeIso();
    const ativas = internacoes.filter(estaAtiva);
    const leitosTotal = quartos.reduce((soma, quarto) => soma + quarto.capacidadeMaxima, 0);
    const leitosOcupados = quartos.reduce((soma, quarto) => soma + quarto.ocupacaoAtual, 0);

    document.getElementById("int-total-ativas").textContent = ativas.length;
    document.getElementById("int-altas-hoje").textContent =
        ativas.filter((internacao) => internacao.dataPrevistaAlta === hoje).length;
    document.getElementById("int-leitos-livres").textContent = leitosTotal - leitosOcupados;
    document.getElementById("int-leitos-total").textContent = leitosTotal;
    document.getElementById("int-rotulo-ativas").textContent = `Ativas (${ativas.length})`;
    document.getElementById("int-rotulo-encerradas").textContent = `Encerradas (${internacoes.length - ativas.length})`;
}

// as opções de andar e de responsável saem das próprias internações
function montarFiltros() {
    const selectAndar = document.getElementById("int-filtro-andar");
    const andarEscolhido = selectAndar.value;
    const andares = [...new Set(internacoes.map((internacao) => internacao.quarto.andar))].sort((a, b) => a - b);
    selectAndar.innerHTML = `<option value="">Todos</option>`
        + andares.map((andar) => `<option value="${andar}">${nomeDoAndar(andar)}</option>`).join("");
    selectAndar.value = andares.includes(Number(andarEscolhido)) ? andarEscolhido : "";

    const selectResponsavel = document.getElementById("int-filtro-responsavel");
    const responsavelEscolhido = selectResponsavel.value;
    const profissionais = new Map(); // Map pelo id para não repetir o mesmo profissional
    internacoes.forEach((internacao) => profissionais.set(internacao.profissional.id, internacao.profissional));
    selectResponsavel.innerHTML = `<option value="">Todos</option>` + [...profissionais.values()]
        .sort((a, b) => a.nome.localeCompare(b.nome))
        .map((profissional) => `<option value="${profissional.id}">${escaparHtml(profissional.nome)}</option>`)
        .join("");
    selectResponsavel.value = profissionais.has(Number(responsavelEscolhido)) ? responsavelEscolhido : "";
}

function aplicarFiltros() {
    const situacao = document.querySelector("input[name='int-situacao']:checked").value;
    const busca = document.getElementById("int-filtro-paciente").value.trim().toLowerCase();
    const andar = document.getElementById("int-filtro-andar").value;
    const responsavel = document.getElementById("int-filtro-responsavel").value;
    const entradaMinima = document.getElementById("int-filtro-entrada").value;

    return internacoes.filter((internacao) => {
        if (situacao === "ativas" && !estaAtiva(internacao)) return false;
        if (situacao === "encerradas" && estaAtiva(internacao)) return false;
        if (busca) {
            const nome = internacao.paciente.nome.toLowerCase();
            const cpf = internacao.paciente.cpf || "";
            const buscaSoNumeros = busca.replace(/\D/g, "");
            const achouCpf = buscaSoNumeros !== "" && cpf.replace(/\D/g, "").includes(buscaSoNumeros);
            if (!nome.includes(busca) && !achouCpf) return false;
        }
        if (andar !== "" && internacao.quarto.andar !== Number(andar)) return false;
        if (responsavel !== "" && internacao.profissional.id !== Number(responsavel)) return false;
        // datas no formato "aaaa-mm-dd" podem ser comparadas como texto
        if (entradaMinima && internacao.dataEntrada < entradaMinima) return false;
        return true;
    });
}

function renderizarTabela() {
    const filtradas = aplicarFiltros();

    if (internacoes.length === 0) {
        mostrarEstadoNaTabela("Nenhuma internação registrada ainda. Use “+ Nova internação” para registrar a primeira.");
    } else if (filtradas.length === 0) {
        mostrarEstadoNaTabela("Nenhuma internação encontrada com esses filtros.");
    } else {
        const totalPaginas = Math.ceil(filtradas.length / ITENS_POR_PAGINA);
        paginaAtual = Math.min(paginaAtual, totalPaginas);
        const inicio = (paginaAtual - 1) * ITENS_POR_PAGINA;
        const daPagina = filtradas.slice(inicio, inicio + ITENS_POR_PAGINA);
        document.getElementById("int-tabela-corpo").innerHTML = daPagina.map(montarLinha).join("");
    }

    montarPaginacao(filtradas.length);
}

function montarLinha(internacao) {
    const status = calcularStatus(internacao);

    return `
        <tr>
            <td class="int-tabela__nome">${escaparHtml(internacao.paciente.nome)}</td>
            <td>${escaparHtml(internacao.profissional.nome)}</td>
            <td>${internacao.quarto.numeroIdentificacao} · ${nomeDoAndar(internacao.quarto.andar)}</td>
            <td class="int-mono">${formatarData(internacao.dataEntrada)}</td>
            <td class="int-mono">${formatarData(internacao.dataPrevistaAlta)}</td>
            <td class="int-mono ${internacao.dataEfetivaAlta ? "" : "int-tabela__vazio"}">
                ${formatarData(internacao.dataEfetivaAlta)}
            </td>
            <td><span class="int-selo ${status.classe}">${status.texto}</span></td>
            <td class="int-tabela__acoes">
                <button type="button" class="int-link" data-acao="ver" data-id="${internacao.id}">Ver</button>
                ${estaAtiva(internacao)
                    ? `<button type="button" class="int-link" data-acao="alta" data-id="${internacao.id}">Registrar alta</button>`
                    : ""}
            </td>
        </tr>`;
}

// a situação vem calculada pelo back-end (ATIVA, ENCERRADA ou AGUARDANDO_ENTRADA)
function estaAtiva(internacao) {
    return internacao.situacao === "ATIVA";
}

function calcularStatus(internacao) {
    if (!estaAtiva(internacao)) {
        return { texto: "Alta concedida", classe: "int-selo--encerrada" };
    }
    const hoje = hojeIso();
    if (internacao.dataPrevistaAlta === hoje) {
        return { texto: "Alta prevista hoje", classe: "int-selo--hoje" };
    }
    if (internacao.dataPrevistaAlta < hoje) {
        return { texto: "Alta atrasada", classe: "int-selo--atrasada" };
    }
    return { texto: "Ativa", classe: "int-selo--ativa" };
}

function montarPaginacao(total) {
    const resumo = document.getElementById("int-paginacao-resumo");
    const botoes = document.getElementById("int-paginacao-botoes");

    if (total === 0) {
        resumo.textContent = "";
        botoes.innerHTML = "";
        return;
    }

    const totalPaginas = Math.ceil(total / ITENS_POR_PAGINA);
    const inicio = (paginaAtual - 1) * ITENS_POR_PAGINA + 1;
    const fim = Math.min(paginaAtual * ITENS_POR_PAGINA, total);
    resumo.textContent = `Mostrando ${inicio}–${fim} de ${total} ${total === 1 ? "internação" : "internações"}`;

    let html = `<button type="button" class="int-pagina-botao" data-pagina="${paginaAtual - 1}"
        ${paginaAtual === 1 ? "disabled" : ""}>Anterior</button>`;
    for (let numero = 1; numero <= totalPaginas; numero++) {
        const atual = numero === paginaAtual;
        html += `<button type="button" class="int-pagina-botao ${atual ? "int-pagina-botao--atual" : ""}"
            data-pagina="${numero}" ${atual ? 'aria-current="page"' : ""}>${numero}</button>`;
    }
    html += `<button type="button" class="int-pagina-botao" data-pagina="${paginaAtual + 1}"
        ${paginaAtual === totalPaginas ? "disabled" : ""}>Próxima</button>`;
    botoes.innerHTML = html;
}

function trocarPagina(evento) {
    const botao = evento.target.closest("button[data-pagina]");
    if (!botao || botao.disabled) return;
    paginaAtual = Number(botao.dataset.pagina);
    renderizarTabela();
}

function tratarCliqueNaTabela(evento) {
    const botao = evento.target.closest("button[data-acao]");
    if (!botao) return;

    const internacao = internacoes.find((i) => i.id === Number(botao.dataset.id));
    if (botao.dataset.acao === "alta") {
        abrirModalAlta(internacao);
    } else {
        abrirDetalhes(internacao);
    }
}

// ---------- nova internação ----------

async function abrirModalNovaInternacao() {
    const modal = document.getElementById("modal-nova-internacao");
    modal.querySelector("form").reset();
    esconderAlerta("int-alerta-nova");
    document.getElementById("int-entrada").value = hojeIso();
    ajustarMinimoDaAltaPrevista();
    modal.showModal();

    try {
        const [pacientes, profissionais, quartosAtuais] = await Promise.all([
            api.get("/pacientes"), api.get("/profissionais"), api.get("/quartos"),
        ]);
        quartos = quartosAtuais;
        montarOpcoesDePaciente(pacientes);
        montarOpcoesDeProfissional(profissionais);
        montarCardsDeQuarto();
    } catch (erro) {
        mostrarAlerta("int-alerta-nova", erro.message);
    }
}

function montarOpcoesDePaciente(pacientes) {
    // quem já está internado aparece desabilitado (regra: sem internações simultâneas)
    const internados = new Set(internacoes.filter(estaAtiva).map((i) => i.paciente.id));
    const select = document.getElementById("int-paciente");

    if (pacientes.length === 0) {
        select.innerHTML = `<option value="">Nenhum paciente cadastrado</option>`;
        return;
    }
    select.innerHTML = `<option value="">Selecione…</option>` + pacientes
        .sort((a, b) => a.nome.localeCompare(b.nome))
        .map((paciente) => {
            const jaInternado = internados.has(paciente.id);
            return `<option value="${paciente.id}" ${jaInternado ? "disabled" : ""}>
                ${escaparHtml(paciente.nome)} — CPF ${escaparHtml(paciente.cpf)}${jaInternado ? " (já internado)" : ""}
            </option>`;
        })
        .join("");
}

function montarOpcoesDeProfissional(profissionais) {
    const select = document.getElementById("int-profissional");

    if (profissionais.length === 0) {
        select.innerHTML = `<option value="">Nenhum profissional cadastrado</option>`;
        return;
    }
    select.innerHTML = `<option value="">Selecione…</option>` + profissionais
        .map((profissional) => {
            const especialidade = profissional.especialidade ? ` — ${escaparHtml(profissional.especialidade)}` : "";
            return `<option value="${profissional.id}">${escaparHtml(profissional.nome)}${especialidade}</option>`;
        })
        .join("");
}

function montarCardsDeQuarto() {
    const lista = document.getElementById("int-quartos-lista");

    if (quartos.length === 0) {
        lista.innerHTML = `<p class="int-campo__dica">Nenhum quarto cadastrado. Cadastre na página de Quartos.</p>`;
        return;
    }

    lista.innerHTML = quartos.map((quarto) => {
        const lotado = quarto.ocupacaoAtual >= quarto.capacidadeMaxima;
        const livres = quarto.capacidadeMaxima - quarto.ocupacaoAtual;

        let leitos = "";
        for (let i = 0; i < quarto.capacidadeMaxima; i++) {
            leitos += `<span class="int-leito ${i < quarto.ocupacaoAtual ? "int-leito--ocupado" : "int-leito--livre"}"></span>`;
        }

        return `
            <label class="int-quarto" data-quarto-id="${quarto.id}">
                <input type="radio" name="quarto" value="${quarto.id}" ${lotado ? "disabled" : ""} />
                <span class="int-quarto__conteudo">
                    <span class="int-quarto__titulo">
                        Quarto ${quarto.numeroIdentificacao} · ${nomeDoAndar(quarto.andar)}
                        ${lotado ? `<span class="int-selo int-selo--lotado">Lotado</span>` : ""}
                    </span>
                    <span class="int-leitos" aria-hidden="true">${leitos}</span>
                    <span class="int-quarto__texto">
                        ${quarto.ocupacaoAtual} de ${quarto.capacidadeMaxima} leitos ocupados${lotado ? "" : ` · ${livres} ${livres === 1 ? "livre" : "livres"}`}
                    </span>
                </span>
            </label>`;
    }).join("");
}

// clicar num quarto lotado mostra o aviso na tela em vez de não fazer nada
function avisarSeQuartoLotado(evento) {
    const card = evento.target.closest(".int-quarto");
    if (!card) return;

    const quarto = quartos.find((q) => q.id === Number(card.dataset.quartoId));
    if (quarto.ocupacaoAtual >= quarto.capacidadeMaxima) {
        mostrarAlerta("int-alerta-nova", `O quarto ${quarto.numeroIdentificacao} atingiu a capacidade máxima `
            + `(${quarto.ocupacaoAtual}/${quarto.capacidadeMaxima}). Selecione outro quarto.`, "Quarto sem vaga.");
    } else {
        esconderAlerta("int-alerta-nova");
    }
}

function ajustarMinimoDaAltaPrevista() {
    // a alta prevista não pode ser antes da entrada
    document.getElementById("int-alta-prevista").min = document.getElementById("int-entrada").value;
}

async function registrarInternacao(evento) {
    evento.preventDefault();

    const quartoMarcado = document.querySelector("#int-quartos-lista input[name='quarto']:checked");
    const dados = {
        pacienteId: Number(document.getElementById("int-paciente").value) || null,
        profissionalId: Number(document.getElementById("int-profissional").value) || null,
        quartoId: quartoMarcado ? Number(quartoMarcado.value) : null,
        dataEntrada: document.getElementById("int-entrada").value || null,
        dataPrevistaAlta: document.getElementById("int-alta-prevista").value || null,
        observacoes: document.getElementById("int-observacoes").value.trim() || null,
    };

    if (!dados.pacienteId || !dados.profissionalId || !dados.quartoId || !dados.dataEntrada || !dados.dataPrevistaAlta) {
        mostrarAlerta("int-alerta-nova", "Preencha paciente, profissional, quarto e as duas datas.");
        return;
    }

    const botao = document.getElementById("int-salvar-nova");
    botao.disabled = true;
    try {
        await api.post("/internacoes", dados);
        document.getElementById("modal-nova-internacao").close();
        await recarregar();
    } catch (erro) {
        if (erro.status === 409) {
            // QuartoSemVagasException: alguém ocupou a última vaga antes de salvar
            mostrarAlerta("int-alerta-nova", erro.message, "Quarto sem vaga.");
            quartos = await api.get("/quartos");
            montarCardsDeQuarto();
        } else {
            mostrarAlerta("int-alerta-nova", erro.message);
        }
    } finally {
        botao.disabled = false;
    }
}

// ---------- alta ----------

function abrirModalAlta(internacao) {
    internacaoDaAlta = internacao;
    const modal = document.getElementById("modal-registrar-alta");
    modal.querySelector("form").reset();
    esconderAlerta("int-alerta-alta");

    document.getElementById("int-resumo-alta").innerHTML = montarResumo(internacao, false);
    document.getElementById("int-aviso-alta").textContent =
        `Ao confirmar, um leito do quarto ${internacao.quarto.numeroIdentificacao} é liberado `
        + "e a internação passa a constar no histórico médico do paciente.";

    const campoData = document.getElementById("int-alta-efetiva");
    campoData.min = internacao.dataEntrada; // não aceita alta anterior à entrada
    campoData.value = hojeIso() < internacao.dataEntrada ? internacao.dataEntrada : hojeIso();

    modal.showModal();
}

async function confirmarAlta(evento) {
    evento.preventDefault();

    const dados = {
        data: document.getElementById("int-alta-efetiva").value || null,
        observacoes: document.getElementById("int-alta-observacoes").value.trim() || null,
    };
    if (!dados.data) {
        mostrarAlerta("int-alerta-alta", "Informe a data efetiva de alta.");
        return;
    }

    const botao = document.getElementById("int-confirmar-alta");
    botao.disabled = true;
    try {
        await api.post(`/internacoes/${internacaoDaAlta.id}/alta`, dados);
        document.getElementById("modal-registrar-alta").close();
        await recarregar();
    } catch (erro) {
        // ex.: data de alta anterior à entrada
        mostrarAlerta("int-alerta-alta", erro.message);
    } finally {
        botao.disabled = false;
    }
}

// ---------- detalhes ----------

function abrirDetalhes(internacao) {
    document.getElementById("int-detalhes-situacao").textContent = calcularStatus(internacao).texto;
    document.getElementById("int-detalhes").innerHTML = montarResumo(internacao, true);
    document.getElementById("modal-detalhes").showModal();
}

// lista <dt>/<dd> usada no modal de alta e no de detalhes
function montarResumo(internacao, completo) {
    const linhas = [
        ["Paciente", `${escaparHtml(internacao.paciente.nome)}`, "int-resumo-alta__destaque"],
        ["Quarto", `${internacao.quarto.numeroIdentificacao} · ${nomeDoAndar(internacao.quarto.andar)}`],
        ["Responsável", escaparHtml(internacao.profissional.nome)],
        ["Entrada", formatarData(internacao.dataEntrada), "int-mono"],
        ["Alta prevista", formatarData(internacao.dataPrevistaAlta), "int-mono"],
    ];
    if (completo) {
        linhas.push(
            ["Alta efetiva", formatarData(internacao.dataEfetivaAlta), "int-mono"],
            ["Observações", escaparHtml(internacao.observacoes || "—")],
            ["Obs. da alta", escaparHtml(internacao.observacoesAlta || "—")],
        );
    }
    return linhas
        .map(([rotulo, valor, classe = ""]) => `<dt>${rotulo}</dt><dd class="${classe}">${valor}</dd>`)
        .join("");
}

// ---------- pequenos ajudantes da página ----------

function nomeDoAndar(andar) {
    return andar === 0 ? "Térreo" : `${andar}º andar`;
}

function mostrarEstadoNaTabela(mensagem, erro = false) {
    document.getElementById("int-tabela-corpo").innerHTML = `
        <tr>
            <td colspan="8" class="int-tabela__estado ${erro ? "int-tabela__estado--erro" : ""}">
                ${escaparHtml(mensagem)}
            </td>
        </tr>`;
}

function mostrarAlerta(id, mensagem, titulo = "") {
    const alerta = document.getElementById(id);
    alerta.querySelector(".int-alerta__texto").innerHTML =
        (titulo ? `<strong>${escaparHtml(titulo)}</strong> ` : "") + escaparHtml(mensagem);
    alerta.hidden = false;
}

function esconderAlerta(id) {
    document.getElementById(id).hidden = true;
}
