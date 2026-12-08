// Página de consultas: agenda do dia, filtros, ações de situação e fila de emergência.
// O roteador (utils.js) chama init() toda vez que a página abre.
import { api } from "../../assets/js/api.js";
import { escaparHtml, formatarData, hojeIso, ligarBotoesDeFechar, paraIso, plural } from "../../assets/js/helpers.js";

// horários da grade da agenda, de 30 em 30 minutos
const HORARIOS = [];
for (let hora = 8; hora < 18; hora++) {
    HORARIOS.push(`${String(hora).padStart(2, "0")}:00`, `${String(hora).padStart(2, "0")}:30`);
}

const POR_PAGINA = 10;

// texto e classe de cor de cada situação (a classe é a mesma na agenda e na tabela)
const SITUACOES = {
    AGENDADA: { texto: "Agendada", classe: "agendada" },
    CONFIRMADA: { texto: "Confirmada", classe: "confirmada" },
    EM_ATENDIMENTO: { texto: "Em atendimento", classe: "atendimento" },
    CONCLUIDA: { texto: "Realizada", classe: "realizada" },
    CANCELADA: { texto: "Cancelada", classe: "cancelada" },
    NAO_COMPARECEU: { texto: "Não compareceu", classe: "cancelada" },
};

const PRIORIDADES = {
    CRITICA: "Crítica",
    ALTA: "Alta",
    MODERADA: "Moderada",
    BAIXA: "Baixa",
};

// ações disponíveis em cada situação, na ordem em que aparecem na tabela
const ACOES_POR_SITUACAO = {
    AGENDADA: ["ver", "confirmar", "editar", "faltou", "cancelar"],
    CONFIRMADA: ["ver", "iniciar", "editar", "faltou", "cancelar"],
    EM_ATENDIMENTO: ["ver", "concluir"],
    CONCLUIDA: ["ver"],
    CANCELADA: ["ver", "reagendar", "excluir"],
    NAO_COMPARECEU: ["ver", "reagendar", "excluir"],
};

const TEXTO_ACAO = {
    ver: "Ver",
    confirmar: "Confirmar",
    iniciar: "Iniciar",
    concluir: "Concluir",
    editar: "Editar",
    faltou: "Não compareceu",
    cancelar: "Cancelar",
    reagendar: "Reagendar",
    excluir: "Excluir",
};

// ações que só mudam a situação: POST /consultas/{id}/<rota>
const ACOES_DE_SITUACAO = {
    confirmar: { rota: "confirmar", sucesso: "Consulta confirmada." },
    iniciar: { rota: "iniciar", sucesso: "Atendimento iniciado." },
    faltou: {
        rota: "nao-compareceu",
        sucesso: "Falta registrada. O horário foi liberado.",
        pergunta: "Registrar que o paciente não compareceu? O horário volta a ficar livre.",
    },
    cancelar: {
        rota: "cancelar",
        sucesso: "Consulta cancelada. O horário foi liberado.",
        pergunta: "Cancelar esta consulta? O horário volta a ficar livre.",
    },
};

const estado = {
    raiz: null,
    profissionais: [],
    pacientes: [],
    consultas: [],
    pagina: 1,
    consultaEmEdicao: null,
    consultaSelecionada: null,
    emergenciaSelecionada: null,
};

export async function init() {
    estado.raiz = document.querySelector(".consultas-container");
    estado.pagina = 1;

    const filtros = elemento("#consultas-filtros");
    filtros.elements.data.value = hojeIso();

    ligarBotoesDeFechar(estado.raiz);
    ligarEventos();

    await carregarCadastros();
    await Promise.all([atualizarConsultas(), atualizarEmergencias()]);
}

// ---------- utilidades ----------

function elemento(seletor) {
    return estado.raiz.querySelector(seletor);
}

function horaCurta(horario) {
    // a API manda "14:00:00"; a tela mostra "14:00"
    return horario ? horario.slice(0, 5) : "—";
}

function dataAgenda() {
    return elemento("#consultas-filtros").elements.data.value || hojeIso();
}

// todo profissional tem especialidade (ex.: "Clínica geral"), mas só o médico especialista
// atende consulta especializada; o tipo vem no JSON da API
function ehEspecialista(profissional) {
    return profissional.tipo === "ESPECIALISTA" && Boolean(profissional.especialidade);
}

function descreverProfissional(profissional) {
    if (profissional.especialidade) {
        return profissional.especialidade;
    }
    if (Array.isArray(profissional.procedimentosRealizados)) {
        return "Cirurgião";
    }
    if (Array.isArray(profissional.consultasRealizadas)) {
        return "Clínico geral";
    }
    return "Profissional de saúde";
}

function mostrarAviso(mensagem, tipo = "sucesso") {
    const aviso = elemento("#consultas-aviso");
    aviso.textContent = mensagem;
    aviso.className = `consultas-aviso ${tipo}`;
    aviso.hidden = false;
    clearTimeout(mostrarAviso.timer);
    // o aviso de sucesso some sozinho; o de erro fica até a próxima ação
    if (tipo === "sucesso") {
        mostrarAviso.timer = setTimeout(() => (aviso.hidden = true), 5000);
    }
}

function mostrarErroNoModal(modal, mensagem) {
    const erro = modal.querySelector("[data-erro]");
    erro.textContent = mensagem;
    erro.hidden = !mensagem;
}

function opcoes(lista, rotulo, primeiraOpcao) {
    const inicio = primeiraOpcao ? `<option value="">${escaparHtml(primeiraOpcao)}</option>` : "";
    return inicio + lista.map((item) => `<option value="${item.id}">${escaparHtml(rotulo(item))}</option>`).join("");
}

function rotuloPaciente(paciente) {
    return paciente.cpf ? `${paciente.nome} · CPF ${paciente.cpf}` : paciente.nome;
}

function rotuloProfissional(profissional) {
    return `${profissional.nome} · ${descreverProfissional(profissional)}`;
}

// ---------- carregamento ----------

async function carregarCadastros() {
    try {
        [estado.profissionais, estado.pacientes] = await Promise.all([api.get("/profissionais"), api.get("/pacientes")]);
    } catch (erro) {
        estado.profissionais = [];
        estado.pacientes = [];
        mostrarAviso(erro.message, "erro");
    }

    const filtros = elemento("#consultas-filtros").elements;
    filtros.profissionalId.innerHTML = opcoes(estado.profissionais, rotuloProfissional, "Todos");
    filtros.pacienteId.innerHTML = opcoes(estado.pacientes, rotuloPaciente, "Todos");
}

function parametrosDosFiltros() {
    const filtros = elemento("#consultas-filtros").elements;
    const parametros = new URLSearchParams();
    for (const nome of ["data", "profissionalId", "pacienteId", "situacao"]) {
        if (filtros[nome].value) {
            parametros.set(nome, filtros[nome].value);
        }
    }
    return parametros;
}

async function atualizarConsultas() {
    const parametrosTabela = parametrosDosFiltros();
    try {
        // a agenda mostra todas as consultas do dia (para ver o que está livre),
        // e a tabela mostra só o que bate com os filtros
        const [daTabela, doDia] = await Promise.all([
            api.get(`/consultas?${parametrosTabela}`),
            api.get(`/consultas?data=${dataAgenda()}`),
        ]);
        estado.consultas = daTabela;
        renderizarAgenda(doDia);
        renderizarTabela();
    } catch (erro) {
        mostrarAviso(erro.message, "erro");
        elemento("#consultas-agenda").innerHTML = `<p class="consultas-vazio">Não foi possível carregar a agenda.</p>`;
        elemento("#consultas-linhas").innerHTML =
            `<tr><td colspan="7" class="consultas-vazio">Não foi possível carregar as consultas.</td></tr>`;
        elemento("#consultas-total").textContent = "—";
        elemento("#consultas-mostrando").textContent = "";
        elemento("#consultas-paginas").innerHTML = "";
    }
}

// ---------- agenda do dia ----------

function renderizarAgenda(consultasDoDia) {
    const data = dataAgenda();
    const agenda = elemento("#consultas-agenda");
    elemento("#consultas-agenda-data").textContent = `${formatarData(data)} · por profissional`;

    const filtroProfissional = elemento("#consultas-filtros").elements.profissionalId.value;
    const colunas = estado.profissionais.filter((p) => !filtroProfissional || String(p.id) === filtroProfissional);

    if (colunas.length === 0) {
        agenda.style.gridTemplateColumns = "";
        agenda.innerHTML = `<p class="consultas-vazio">Nenhum profissional cadastrado.
            Cadastre na página <a href="#profissionais">Profissionais</a> para montar a agenda.</p>`;
        return;
    }

    // consulta cancelada ou com falta libera o horário, então não aparece na grade
    const ocupando = consultasDoDia.filter((c) => c.situacao !== "CANCELADA" && c.situacao !== "NAO_COMPARECEU");
    const porProfissionalEHora = new Map(ocupando.map((c) => [`${c.profissional.id}|${horaCurta(c.horario)}`, c]));

    // horários fora da grade de 30 minutos também aparecem, para nenhuma consulta sumir
    const horarios = [...new Set([...HORARIOS, ...ocupando.map((c) => horaCurta(c.horario))])].sort();

    const agora = new Date();
    const htmlColunas = colunas.map((p) => `
        <div class="consultas-agenda-profissional">
            <strong>${escaparHtml(p.nome)}</strong><span>${escaparHtml(descreverProfissional(p))}</span>
        </div>`).join("");

    const htmlLinhas = horarios.map((horario) => {
        const celulas = colunas.map((p) => {
            const consulta = porProfissionalEHora.get(`${p.id}|${horario}`);
            if (consulta) {
                const situacao = SITUACOES[consulta.situacao];
                return `
                    <button type="button" class="consultas-slot ${situacao.classe}" data-ver="${consulta.id}"
                            aria-label="${escaparHtml(`${horario}, ${consulta.paciente.nome}, ${situacao.texto}`)}">
                        <strong>${escaparHtml(consulta.paciente.nome)}</strong><span>${situacao.texto}</span>
                    </button>`;
            }
            const passou = new Date(`${data}T${horario}`) < agora;
            if (passou) {
                return `<div class="consultas-slot livre passado" aria-label="${horario}, horário encerrado"><span>—</span></div>`;
            }
            return `
                <button type="button" class="consultas-slot livre" data-livre="${p.id}|${horario}"
                        aria-label="${escaparHtml(`${horario}, ${p.nome}, livre. Agendar`)}">
                    <strong>Livre</strong>
                </button>`;
        }).join("");
        return `<span class="consultas-agenda-hora">${horario}</span>${celulas}`;
    }).join("");

    agenda.style.gridTemplateColumns = `56px repeat(${colunas.length}, minmax(140px, 1fr))`;
    agenda.innerHTML = `<div></div>${htmlColunas}${htmlLinhas}`;
}

// ---------- tabela ----------

function renderizarTabela() {
    const total = estado.consultas.length;
    const paginas = Math.max(1, Math.ceil(total / POR_PAGINA));
    estado.pagina = Math.min(estado.pagina, paginas);

    const inicio = (estado.pagina - 1) * POR_PAGINA;
    const visiveis = estado.consultas.slice(inicio, inicio + POR_PAGINA);

    elemento("#consultas-total").textContent = plural(total, "resultado", "resultados");

    const linhas = elemento("#consultas-linhas");
    if (total === 0) {
        linhas.innerHTML = `<tr><td colspan="7" class="consultas-vazio">Nenhuma consulta encontrada com esses filtros.</td></tr>`;
    } else {
        linhas.innerHTML = visiveis.map(linhaDaConsulta).join("");
    }

    elemento("#consultas-mostrando").textContent = total === 0 ? ""
        : `Mostrando ${inicio + 1}–${inicio + visiveis.length} de ${plural(total, "consulta", "consultas")}`;

    const botoesPagina = Array.from({ length: paginas }, (_, i) => i + 1).map((numero) => `
        <button type="button" class="consultas-btn consultas-btn-pagina ${numero === estado.pagina ? "ativa" : ""}"
                data-pagina="${numero}" ${numero === estado.pagina ? 'aria-current="page"' : ""}>${numero}</button>`).join("");
    elemento("#consultas-paginas").innerHTML = paginas === 1 ? "" : `
        <button type="button" class="consultas-btn consultas-btn-contorno" data-pagina="${estado.pagina - 1}"
                ${estado.pagina === 1 ? "disabled" : ""}>Anterior</button>
        ${botoesPagina}
        <button type="button" class="consultas-btn consultas-btn-contorno" data-pagina="${estado.pagina + 1}"
                ${estado.pagina === paginas ? "disabled" : ""}>Próxima</button>`;
}

function linhaDaConsulta(consulta) {
    const situacao = SITUACOES[consulta.situacao];
    const detalheProfissional = consulta.especialidade
        ? `Especializada · ${consulta.especialidade}`
        : descreverProfissional(consulta.profissional);
    const acoes = ACOES_POR_SITUACAO[consulta.situacao].map((acao) => `
        <button type="button" class="consultas-link ${acao === "cancelar" || acao === "excluir" ? "perigo" : ""}"
                data-acao="${acao}" data-id="${consulta.id}">${TEXTO_ACAO[acao]}</button>`).join("");

    return `
        <tr>
            <td class="consultas-mono">${formatarData(consulta.data)}</td>
            <td class="consultas-mono">${horaCurta(consulta.horario)}</td>
            <td><strong>${escaparHtml(consulta.paciente.nome)}</strong></td>
            <td>${escaparHtml(consulta.profissional.nome)}<span class="consultas-sub">${escaparHtml(detalheProfissional)}</span></td>
            <td class="consultas-motivo">${escaparHtml(consulta.motivo)}</td>
            <td><span class="consultas-status ${situacao.classe}">${situacao.texto}</span></td>
            <td><div class="consultas-acoes">${acoes}</div></td>
        </tr>`;
}

// ---------- ações das consultas ----------

async function executarAcao(acao, id) {
    const consulta = estado.consultas.find((c) => c.id === id) ?? (await api.get(`/consultas/${id}`));

    if (acao === "ver") return abrirDetalhes(consulta);
    if (acao === "editar") return abrirModalConsulta(consulta);
    if (acao === "reagendar") return abrirReagendar(consulta);
    if (acao === "concluir") return abrirObservacoes(consulta);

    if (acao === "excluir") {
        if (!confirm(`Excluir a consulta de ${consulta.paciente.nome}? Essa ação não pode ser desfeita.`)) return;
        return executar(() => api.delete(`/consultas/${id}`), "Consulta excluída.");
    }

    const config = ACOES_DE_SITUACAO[acao];
    if (config.pergunta && !confirm(config.pergunta)) return;
    return executar(() => api.post(`/consultas/${id}/${config.rota}`), config.sucesso);
}

// faz a chamada, mostra o resultado e recarrega a página
async function executar(chamada, mensagemDeSucesso) {
    try {
        await chamada();
        mostrarAviso(mensagemDeSucesso);
    } catch (erro) {
        mostrarAviso(erro.message, "erro");
    }
    await atualizarConsultas();
}

function abrirDetalhes(consulta) {
    const situacao = SITUACOES[consulta.situacao];
    const campos = [
        ["Paciente", consulta.paciente.nome],
        ["Profissional", `${consulta.profissional.nome} · ${descreverProfissional(consulta.profissional)}`],
        ["Tipo", consulta.especialidade ? `Especializada (${consulta.especialidade})` : "Rotina"],
        ["Data e horário", `${formatarData(consulta.data)} às ${horaCurta(consulta.horario)}`],
        ["Situação", situacao.texto],
        ["Motivo", consulta.motivo],
        ["Observações médicas", consulta.observacoes || "Nenhuma observação registrada."],
    ];
    const modal = elemento("#consultas-modal-detalhes");
    modal.querySelector("[data-detalhes]").innerHTML = campos
        .map(([rotulo, valor]) => `<dt>${rotulo}</dt><dd>${escaparHtml(valor)}</dd>`).join("");
    modal.showModal();
}

// ---------- agendar e editar ----------

function preencherProfissionaisDoModal(form, selecionado) {
    const especializada = form.elements.tipo.value === "ESPECIALIZADA";
    const especialidade = form.elements.especialidade.value;
    // na consulta especializada, só aparecem os profissionais daquela especialidade
    const lista = especializada
        ? estado.profissionais.filter((p) => ehEspecialista(p) && p.especialidade.toLowerCase() === especialidade.toLowerCase())
        : estado.profissionais;
    form.elements.profissionalId.innerHTML = opcoes(lista, rotuloProfissional, lista.length ? null : "Nenhum profissional disponível");
    if (selecionado && lista.some((p) => String(p.id) === String(selecionado))) {
        form.elements.profissionalId.value = selecionado;
    }
}

function atualizarCamposDoTipo(form, profissionalSelecionado) {
    const especializada = form.elements.tipo.value === "ESPECIALIZADA";
    form.querySelector("[data-so-especializada]").hidden = !especializada;
    form.elements.especialidade.required = especializada;
    preencherProfissionaisDoModal(form, profissionalSelecionado ?? form.elements.profissionalId.value);
}

function abrirModalConsulta(consulta = null, sugestao = {}) {
    const modal = elemento("#consultas-modal-consulta");
    const form = elemento("#consultas-form-consulta");
    estado.consultaEmEdicao = consulta;
    form.reset();
    mostrarErroNoModal(modal, "");

    const especialidades = [...new Set(estado.profissionais.filter(ehEspecialista).map((p) => p.especialidade))].sort();
    form.elements.especialidade.innerHTML = especialidades.length
        ? especialidades.map((e) => `<option>${escaparHtml(e)}</option>`).join("")
        : `<option value="">Nenhum especialista cadastrado</option>`;
    form.elements.pacienteId.innerHTML = opcoes(estado.pacientes, rotuloPaciente,
        estado.pacientes.length ? null : "Nenhum paciente cadastrado");

    // na edição, a API só deixa trocar profissional, data, horário e motivo
    const editando = consulta !== null;
    form.elements.tipo.disabled = editando;
    form.elements.especialidade.disabled = editando;
    form.elements.pacienteId.disabled = editando;
    modal.querySelector("h2").textContent = editando ? "Editar consulta" : "Agendar consulta";
    modal.querySelector("[data-enviar]").textContent = editando ? "Salvar" : "Agendar";

    if (editando) {
        form.elements.tipo.value = consulta.especialidade ? "ESPECIALIZADA" : "ROTINA";
        if (consulta.especialidade) {
            form.elements.especialidade.value = consulta.especialidade;
        }
        form.elements.pacienteId.value = consulta.paciente.id;
        form.elements.data.value = consulta.data;
        form.elements.horario.value = horaCurta(consulta.horario);
        form.elements.motivo.value = consulta.motivo;
        atualizarCamposDoTipo(form, consulta.profissional.id);
    } else {
        form.elements.data.value = sugestao.data ?? dataAgenda();
        form.elements.horario.value = sugestao.horario ?? "";
        const profissional = estado.profissionais.find((p) => String(p.id) === String(sugestao.profissionalId));
        // clicou no horário livre de um especialista: já sugere a consulta especializada
        if (profissional && ehEspecialista(profissional)) {
            form.elements.tipo.value = "ESPECIALIZADA";
            form.elements.especialidade.value = profissional.especialidade;
        }
        atualizarCamposDoTipo(form, sugestao.profissionalId);
    }

    form.elements.data.min = editando ? "" : hojeIso();
    modal.showModal();
}

async function salvarConsulta(evento) {
    evento.preventDefault();
    const modal = elemento("#consultas-modal-consulta");
    const form = evento.target;
    const campos = form.elements;
    const consulta = estado.consultaEmEdicao;

    if (!campos.profissionalId.value || (!consulta && !campos.pacienteId.value)) {
        mostrarErroNoModal(modal, "Escolha o paciente e o profissional responsável.");
        return;
    }

    const comum = {
        profissionalId: Number(campos.profissionalId.value),
        data: campos.data.value,
        horario: campos.horario.value,
        motivo: campos.motivo.value.trim(),
    };

    try {
        if (consulta) {
            await api.put(`/consultas/${consulta.id}`, comum);
            mostrarAviso("Consulta atualizada.");
        } else {
            const especializada = campos.tipo.value === "ESPECIALIZADA";
            await api.post("/consultas", {
                ...comum,
                tipo: campos.tipo.value,
                pacienteId: Number(campos.pacienteId.value),
                especialidade: especializada ? campos.especialidade.value : null,
            });
            mostrarAviso("Consulta agendada.");
            // a agenda passa a mostrar o dia da consulta que acabou de ser marcada
            elemento("#consultas-filtros").elements.data.value = comum.data;
        }
        modal.close();
        await atualizarConsultas();
    } catch (erro) {
        // 409 (horário ocupado) e 400 (profissional incompatível) aparecem aqui, dentro do modal
        mostrarErroNoModal(modal, erro.message);
    }
}

// ---------- reagendar e concluir ----------

function resumoDaConsulta(consulta) {
    return `${consulta.paciente.nome} com ${consulta.profissional.nome}, ${formatarData(consulta.data)} às ${horaCurta(consulta.horario)}`;
}

function abrirReagendar(consulta) {
    const modal = elemento("#consultas-modal-reagendar");
    const form = elemento("#consultas-form-reagendar");
    estado.consultaSelecionada = consulta;
    form.reset();
    mostrarErroNoModal(modal, "");
    modal.querySelector("[data-resumo]").textContent = resumoDaConsulta(consulta);
    form.elements.data.min = hojeIso();
    form.elements.data.value = dataAgenda() < hojeIso() ? hojeIso() : dataAgenda();
    modal.showModal();
}

async function salvarReagendamento(evento) {
    evento.preventDefault();
    const modal = elemento("#consultas-modal-reagendar");
    const campos = evento.target.elements;
    try {
        await api.post(`/consultas/${estado.consultaSelecionada.id}/reagendar`, {
            data: campos.data.value,
            horario: campos.horario.value,
        });
        modal.close();
        mostrarAviso("Consulta reagendada.");
        await atualizarConsultas();
    } catch (erro) {
        mostrarErroNoModal(modal, erro.message);
    }
}

function abrirObservacoes(consulta) {
    const modal = elemento("#consultas-modal-observacoes");
    const form = elemento("#consultas-form-observacoes");
    estado.consultaSelecionada = consulta;
    form.reset();
    mostrarErroNoModal(modal, "");
    modal.querySelector("[data-resumo]").textContent = resumoDaConsulta(consulta);
    form.elements.observacoes.value = consulta.observacoes ?? "";
    modal.showModal();
}

async function salvarConclusao(evento) {
    evento.preventDefault();
    const modal = elemento("#consultas-modal-observacoes");
    const observacoes = evento.target.elements.observacoes.value.trim();
    try {
        await api.post(`/consultas/${estado.consultaSelecionada.id}/concluir`, { observacoes });
        modal.close();
        mostrarAviso("Atendimento concluído e registrado no histórico do paciente.");
        await atualizarConsultas();
    } catch (erro) {
        mostrarErroNoModal(modal, erro.message);
    }
}

// ---------- emergências ----------

async function atualizarEmergencias() {
    const situacao = elemento("#consultas-emergencias-situacao").value;
    const linhas = elemento("#consultas-emergencias-linhas");
    try {
        const fila = await api.get(`/consultas/emergencias?situacao=${situacao}`);
        linhas.innerHTML = fila.length === 0
            ? `<tr><td colspan="6" class="consultas-vazio">Nenhum atendimento de emergência nesta situação.</td></tr>`
            : fila.map(linhaDaEmergencia).join("");
    } catch (erro) {
        linhas.innerHTML = `<tr><td colspan="6" class="consultas-vazio">Não foi possível carregar a fila de emergência.</td></tr>`;
    }
}

function linhaDaEmergencia(atendimento) {
    let acoes = "";
    if (atendimento.situacao === "AGUARDANDO") {
        acoes = `<button type="button" class="consultas-link" data-emergencia="iniciar" data-id="${atendimento.id}">Iniciar</button>`;
    } else if (atendimento.situacao === "INICIADO") {
        acoes = `<button type="button" class="consultas-link" data-emergencia="concluir" data-id="${atendimento.id}">Concluir</button>`;
    }
    const prioridade = atendimento.prioridade;
    return `
        <tr>
            <td><span class="consultas-prioridade ${prioridade.toLowerCase()}">${PRIORIDADES[prioridade]}</span></td>
            <td class="consultas-mono">${formatarData(atendimento.data)} ${horaCurta(atendimento.horario)}</td>
            <td><strong>${escaparHtml(atendimento.paciente.nome)}</strong></td>
            <td class="consultas-motivo">${escaparHtml(atendimento.motivo)}</td>
            <td>${atendimento.profissional ? escaparHtml(atendimento.profissional.nome) : "—"}</td>
            <td><div class="consultas-acoes">${acoes || "—"}</div></td>
        </tr>`;
}

function abrirRegistroDeEmergencia() {
    const modal = elemento("#consultas-modal-emergencia");
    const form = elemento("#consultas-form-emergencia");
    form.reset();
    mostrarErroNoModal(modal, "");
    form.elements.pacienteId.innerHTML = opcoes(estado.pacientes, rotuloPaciente,
        estado.pacientes.length ? null : "Nenhum paciente cadastrado");
    modal.showModal();
}

async function salvarEmergencia(evento) {
    evento.preventDefault();
    const modal = elemento("#consultas-modal-emergencia");
    const campos = evento.target.elements;
    if (!campos.pacienteId.value) {
        mostrarErroNoModal(modal, "Escolha o paciente.");
        return;
    }
    try {
        await api.post("/consultas/emergencias", {
            pacienteId: Number(campos.pacienteId.value),
            motivo: campos.motivo.value.trim(),
            prioridade: campos.prioridade.value,
        });
        modal.close();
        mostrarAviso("Emergência registrada na fila.");
        elemento("#consultas-emergencias-situacao").value = "AGUARDANDO";
        await atualizarEmergencias();
    } catch (erro) {
        mostrarErroNoModal(modal, erro.message);
    }
}

async function acaoDeEmergencia(acao, id) {
    if (acao === "concluir") {
        try {
            await api.post(`/consultas/emergencias/${id}/concluir`);
            mostrarAviso("Atendimento de emergência concluído.");
        } catch (erro) {
            mostrarAviso(erro.message, "erro");
        }
        await atualizarEmergencias();
        return;
    }

    const modal = elemento("#consultas-modal-iniciar");
    const form = elemento("#consultas-form-iniciar");
    estado.emergenciaSelecionada = id;
    form.reset();
    mostrarErroNoModal(modal, "");
    const linha = elemento(`[data-emergencia="iniciar"][data-id="${id}"]`).closest("tr");
    modal.querySelector("[data-resumo]").textContent = linha.cells[2].textContent + " · " + linha.cells[3].textContent;
    form.elements.profissionalId.innerHTML = opcoes(estado.profissionais, rotuloProfissional,
        estado.profissionais.length ? null : "Nenhum profissional cadastrado");
    modal.showModal();
}

async function salvarInicioDeEmergencia(evento) {
    evento.preventDefault();
    const modal = elemento("#consultas-modal-iniciar");
    const profissionalId = evento.target.elements.profissionalId.value;
    if (!profissionalId) {
        mostrarErroNoModal(modal, "Escolha o profissional responsável.");
        return;
    }
    try {
        await api.post(`/consultas/emergencias/${estado.emergenciaSelecionada}/iniciar`, {
            profissionalId: Number(profissionalId),
        });
        modal.close();
        mostrarAviso("Atendimento de emergência iniciado.");
        await atualizarEmergencias();
    } catch (erro) {
        mostrarErroNoModal(modal, erro.message);
    }
}

// ---------- eventos ----------

function ligarEventos() {
    const filtros = elemento("#consultas-filtros");
    filtros.addEventListener("change", () => {
        estado.pagina = 1;
        atualizarConsultas();
    });
    filtros.addEventListener("submit", (evento) => evento.preventDefault());
    // "Limpar" volta para o dia de hoje e tira os outros filtros
    filtros.addEventListener("reset", () => {
        setTimeout(() => {
            filtros.elements.data.value = hojeIso();
            estado.pagina = 1;
            atualizarConsultas();
        });
    });

    estado.raiz.querySelectorAll("[data-dia]").forEach((botao) => {
        botao.addEventListener("click", () => {
            const passo = Number(botao.dataset.dia);
            let novaData = hojeIso();
            if (passo !== 0) {
                const [ano, mes, dia] = dataAgenda().split("-").map(Number);
                novaData = paraIso(new Date(ano, mes - 1, dia + passo));
            }
            filtros.elements.data.value = novaData;
            estado.pagina = 1;
            atualizarConsultas();
        });
    });

    elemento("#consultas-btn-agendar").addEventListener("click", () => abrirModalConsulta());

    elemento("#consultas-agenda").addEventListener("click", (evento) => {
        const livre = evento.target.closest("[data-livre]");
        if (livre) {
            const [profissionalId, horario] = livre.dataset.livre.split("|");
            abrirModalConsulta(null, { profissionalId, horario, data: dataAgenda() });
            return;
        }
        const ocupado = evento.target.closest("[data-ver]");
        if (ocupado) {
            api.get(`/consultas/${ocupado.dataset.ver}`)
                .then(abrirDetalhes)
                .catch((erro) => mostrarAviso(erro.message, "erro"));
        }
    });

    elemento("#consultas-linhas").addEventListener("click", (evento) => {
        const botao = evento.target.closest("[data-acao]");
        if (botao) {
            executarAcao(botao.dataset.acao, Number(botao.dataset.id))
                .catch((erro) => mostrarAviso(erro.message, "erro"));
        }
    });

    elemento("#consultas-paginas").addEventListener("click", (evento) => {
        const botao = evento.target.closest("[data-pagina]");
        if (botao && !botao.disabled) {
            estado.pagina = Number(botao.dataset.pagina);
            renderizarTabela();
        }
    });

    const formConsulta = elemento("#consultas-form-consulta");
    formConsulta.addEventListener("submit", salvarConsulta);
    formConsulta.elements.tipo.addEventListener("change", () => atualizarCamposDoTipo(formConsulta));
    formConsulta.elements.especialidade.addEventListener("change", () => preencherProfissionaisDoModal(formConsulta));

    elemento("#consultas-form-reagendar").addEventListener("submit", salvarReagendamento);
    elemento("#consultas-form-observacoes").addEventListener("submit", salvarConclusao);

    elemento("#consultas-emergencias-situacao").addEventListener("change", atualizarEmergencias);
    elemento("#consultas-btn-emergencia").addEventListener("click", abrirRegistroDeEmergencia);
    elemento("#consultas-form-emergencia").addEventListener("submit", salvarEmergencia);
    elemento("#consultas-form-iniciar").addEventListener("submit", salvarInicioDeEmergencia);
    elemento("#consultas-emergencias-linhas").addEventListener("click", (evento) => {
        const botao = evento.target.closest("[data-emergencia]");
        if (botao) {
            acaoDeEmergencia(botao.dataset.emergencia, Number(botao.dataset.id));
        }
    });
}
