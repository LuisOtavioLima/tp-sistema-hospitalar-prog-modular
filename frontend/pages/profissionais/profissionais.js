import { api } from "../../assets/js/api.js";
import { escaparHtml, hojeIso, ligarBotoesDeFechar, paraIso } from "../../assets/js/helpers.js";

const ITENS_POR_PAGINA = 8;
// horários de atendimento mostrados na grade da agenda (de hora em hora)
const HORARIOS = [8, 9, 10, 11, 14, 15, 16];
const DIAS_DA_SEMANA = ["Seg", "Ter", "Qua", "Qui", "Sex"];

let profissionais = []; // lista que veio da API (já com o filtro de especialidade)
let consultas = [];
let paginaAtual = 1;
let profissionalDaAgenda = null;
let segundaDaSemana = null; // primeiro dia da semana mostrada na agenda
let profissionalEmEdicao = null; // null quando o modal está cadastrando um novo

const NOMES_DOS_TIPOS = {
    CLINICO_GERAL: "Médico clínico geral",
    ESPECIALISTA: "Médico especialista",
    CIRURGIAO: "Cirurgião",
};

// especialidade usada pelo back-end quando o campo fica em branco
const ESPECIALIDADE_PADRAO = {
    CLINICO_GERAL: "Clínica geral",
    CIRURGIAO: "Cirurgia geral",
};

// chamado pelo roteador (utils.js) toda vez que a página de profissionais é aberta
export async function init() {
    const pagina = document.querySelector(".prof-pagina");
    ligarBotoesDeFechar(pagina);
    paginaAtual = 1;
    profissionalDaAgenda = null;

    pagina.querySelector("[data-modal-alvo='modal-novo-profissional']")
        .addEventListener("click", () => abrirModalCadastro());
    document.getElementById("prof-excluir").addEventListener("click", excluirProfissional);
    document.querySelector("#modal-novo-profissional form").addEventListener("submit", salvarProfissional);
    document.getElementById("prof-tipo").addEventListener("change", liberarCampoEspecialidade);

    // a especialidade é filtrada pela API (?especialidade=), o resto aqui no navegador
    document.getElementById("prof-filtro-especialidade").addEventListener("change", carregarProfissionais);
    document.getElementById("prof-filtro-busca").addEventListener("input", voltarParaPrimeiraPagina);
    document.getElementById("prof-filtro-data").addEventListener("input", voltarParaPrimeiraPagina);
    document.getElementById("prof-limpar").addEventListener("click", limparFiltros);

    document.getElementById("prof-tabela-corpo").addEventListener("click", tratarCliqueNaTabela);
    document.getElementById("prof-paginacao-botoes").addEventListener("click", trocarPagina);

    document.getElementById("prof-semana-anterior").addEventListener("click", () => mudarSemana(-7));
    document.getElementById("prof-semana-proxima").addEventListener("click", () => mudarSemana(7));
    document.getElementById("prof-fechar-agenda").addEventListener("click", fecharAgenda);

    await carregarTudo();
}

async function carregarTudo() {
    // as consultas servem para a coluna "Hoje", o filtro de data e a agenda.
    // Se elas falharem, a lista de profissionais continua aparecendo.
    try {
        consultas = await api.get("/consultas");
    } catch (erro) {
        consultas = [];
        console.error("Não foi possível carregar as consultas:", erro.message);
    }

    try {
        await montarOpcoesDeEspecialidade();
        await carregarProfissionais();
    } catch (erro) {
        mostrarEstadoNaTabela(erro.message, true);
    }
}

async function montarOpcoesDeEspecialidade() {
    const todos = await api.get("/profissionais");
    const select = document.getElementById("prof-filtro-especialidade");
    const escolhida = select.value;
    const especialidades = [...new Set(todos.map((p) => p.especialidade).filter(Boolean))].sort();

    select.innerHTML = `<option value="">Todas</option>` + especialidades
        .map((especialidade) => `<option>${escaparHtml(especialidade)}</option>`)
        .join("");
    select.value = especialidades.includes(escolhida) ? escolhida : "";
}

async function carregarProfissionais() {
    const especialidade = document.getElementById("prof-filtro-especialidade").value;
    const caminho = especialidade
        ? `/profissionais?especialidade=${encodeURIComponent(especialidade)}`
        : "/profissionais";

    try {
        profissionais = await api.get(caminho);
        paginaAtual = 1;
        renderizarTabela();
    } catch (erro) {
        mostrarEstadoNaTabela(erro.message, true);
    }
}

function voltarParaPrimeiraPagina() {
    paginaAtual = 1;
    renderizarTabela();
}

function limparFiltros() {
    document.getElementById("prof-filtro-busca").value = "";
    document.getElementById("prof-filtro-data").value = "";
    document.getElementById("prof-filtro-especialidade").value = "";
    carregarProfissionais();
}

function aplicarFiltros() {
    const busca = document.getElementById("prof-filtro-busca").value.trim().toLowerCase();
    const data = document.getElementById("prof-filtro-data").value;

    return profissionais.filter((profissional) => {
        const nome = (profissional.nome || "").toLowerCase();
        const registro = (profissional.registroProfissional || "").toLowerCase();
        if (busca && !nome.includes(busca) && !registro.includes(busca)) return false;
        // "Disponível em": precisa ter pelo menos um horário livre nesse dia
        if (data && horariosLivresNoDia(profissional.id, data) === 0) return false;
        return true;
    });
}

function renderizarTabela() {
    const filtrados = aplicarFiltros();

    if (profissionais.length === 0 && !document.getElementById("prof-filtro-especialidade").value) {
        mostrarEstadoNaTabela("Nenhum profissional cadastrado ainda. Use “+ Novo profissional” para cadastrar.");
    } else if (filtrados.length === 0) {
        mostrarEstadoNaTabela("Nenhum profissional encontrado com esses filtros.");
    } else {
        const totalPaginas = Math.ceil(filtrados.length / ITENS_POR_PAGINA);
        paginaAtual = Math.min(paginaAtual, totalPaginas);
        const inicio = (paginaAtual - 1) * ITENS_POR_PAGINA;
        document.getElementById("prof-tabela-corpo").innerHTML = filtrados
            .slice(inicio, inicio + ITENS_POR_PAGINA)
            .map(montarLinha)
            .join("");
    }
    montarPaginacao(filtrados.length);
}

function montarLinha(profissional) {
    const consultasHoje = consultasDoDia(profissional.id, hojeIso()).length;

    return `
        <tr>
            <td class="prof-tabela__nome">
                ${escaparHtml(profissional.nome)}
                <span class="prof-tipo">${tipoDoProfissional(profissional)}</span>
            </td>
            <td class="prof-mono">${escaparHtml(profissional.registroProfissional)}</td>
            <td>${escaparHtml(profissional.especialidade || "—")}</td>
            <td class="prof-mono">${escaparHtml(profissional.telefone || "—")}</td>
            <td class="prof-tabela__email">${escaparHtml(profissional.email || "—")}</td>
            <td><span class="prof-mono">${consultasHoje}</span> ${consultasHoje === 1 ? "consulta" : "consultas"}</td>
            <td class="prof-tabela__acoes">
                <button type="button" class="prof-link" data-acao="agenda" data-id="${profissional.id}">Agenda</button>
                <button type="button" class="prof-link" data-acao="editar" data-id="${profissional.id}">Editar</button>
            </td>
        </tr>`;
}

// o back-end manda o tipo de cada profissional (CLINICO_GERAL, ESPECIALISTA ou CIRURGIAO)
function tipoDoProfissional(profissional) {
    return NOMES_DOS_TIPOS[profissional.tipo] ?? "Profissional da saúde";
}

function montarPaginacao(total) {
    const resumo = document.getElementById("prof-paginacao-resumo");
    const botoes = document.getElementById("prof-paginacao-botoes");
    if (total === 0) {
        resumo.textContent = "";
        botoes.innerHTML = "";
        return;
    }

    const totalPaginas = Math.ceil(total / ITENS_POR_PAGINA);
    const inicio = (paginaAtual - 1) * ITENS_POR_PAGINA + 1;
    const fim = Math.min(paginaAtual * ITENS_POR_PAGINA, total);
    resumo.textContent = `Mostrando ${inicio}–${fim} de ${total} ${total === 1 ? "profissional" : "profissionais"}`;

    let html = `<button type="button" class="prof-pagina-botao" data-pagina="${paginaAtual - 1}"
        ${paginaAtual === 1 ? "disabled" : ""}>Anterior</button>`;
    for (let numero = 1; numero <= totalPaginas; numero++) {
        const atual = numero === paginaAtual;
        html += `<button type="button" class="prof-pagina-botao ${atual ? "prof-pagina-botao--atual" : ""}"
            data-pagina="${numero}" ${atual ? 'aria-current="page"' : ""}>${numero}</button>`;
    }
    html += `<button type="button" class="prof-pagina-botao" data-pagina="${paginaAtual + 1}"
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
    const botao = evento.target.closest("button[data-id]");
    if (!botao) return;
    const profissional = profissionais.find((p) => p.id === Number(botao.dataset.id));
    if (botao.dataset.acao === "editar") {
        abrirModalCadastro(profissional);
    } else {
        abrirAgenda(profissional);
    }
}

// ---------- consultas e disponibilidade ----------

// consultas canceladas ou com falta não ocupam o horário (mesma regra do back-end)
function ocupaAgenda(consulta) {
    return consulta.situacao !== "CANCELADA" && consulta.situacao !== "NAO_COMPARECEU";
}

function consultasDoDia(profissionalId, dataIso) {
    return consultas.filter((consulta) => consulta.profissional
        && consulta.profissional.id === profissionalId
        && consulta.data === dataIso
        && ocupaAgenda(consulta));
}

function horarioOcupado(profissionalId, dataIso, hora) {
    // o horário vem como "08:00" ou "08:00:00"; só a hora interessa para a grade
    return consultasDoDia(profissionalId, dataIso).some((consulta) => Number(consulta.horario.slice(0, 2)) === hora);
}

function horariosLivresNoDia(profissionalId, dataIso) {
    const diaDaSemana = new Date(`${dataIso}T00:00`).getDay(); // 0 = domingo, 6 = sábado
    if (diaDaSemana === 0 || diaDaSemana === 6) return 0;
    return HORARIOS.filter((hora) => !horarioOcupado(profissionalId, dataIso, hora)
        && !jaPassou(dataIso, hora)).length;
}

function jaPassou(dataIso, hora) {
    return new Date(`${dataIso}T${String(hora).padStart(2, "0")}:00`) < new Date();
}

// ---------- agenda semanal ----------

function abrirAgenda(profissional) {
    profissionalDaAgenda = profissional;
    // começa na segunda-feira da semana atual
    const hoje = new Date();
    const diasDesdeSegunda = (hoje.getDay() + 6) % 7;
    segundaDaSemana = new Date(hoje.getFullYear(), hoje.getMonth(), hoje.getDate() - diasDesdeSegunda);

    const secao = document.getElementById("prof-disponibilidade");
    secao.hidden = false;
    document.getElementById("prof-disp-profissional").innerHTML = `${escaparHtml(profissional.nome)} · `
        + `${escaparHtml(profissional.especialidade || tipoDoProfissional(profissional))} · `
        + `<span class="prof-mono">${escaparHtml(profissional.registroProfissional)}</span>`;
    montarGrade();
    secao.scrollIntoView({ behavior: "smooth", block: "start" });
}

function mudarSemana(dias) {
    segundaDaSemana = new Date(segundaDaSemana.getFullYear(), segundaDaSemana.getMonth(),
        segundaDaSemana.getDate() + dias);
    montarGrade();
}

function fecharAgenda() {
    profissionalDaAgenda = null;
    document.getElementById("prof-disponibilidade").hidden = true;
}

function montarGrade() {
    const dias = DIAS_DA_SEMANA.map((_, i) => new Date(segundaDaSemana.getFullYear(),
        segundaDaSemana.getMonth(), segundaDaSemana.getDate() + i));
    const diaMes = (data) => `${String(data.getDate()).padStart(2, "0")}/${String(data.getMonth() + 1).padStart(2, "0")}`;

    document.getElementById("prof-semana-intervalo").textContent =
        `${diaMes(dias[0])} – ${diaMes(dias[4])}/${dias[4].getFullYear()}`;

    const cabecalho = `<thead><tr><td></td>${dias
        .map((data, i) => `<th scope="col">${DIAS_DA_SEMANA[i]} ${diaMes(data)}</th>`).join("")}</tr></thead>`;

    const linhas = HORARIOS.map((hora) => {
        const celulas = dias.map((data) => {
            const dataIso = paraIso(data);
            if (horarioOcupado(profissionalDaAgenda.id, dataIso, hora)) {
                return `<td class="prof-slot prof-slot--consulta">Consulta</td>`;
            }
            if (jaPassou(dataIso, hora)) {
                return `<td class="prof-slot prof-slot--fora">Passou</td>`;
            }
            return `<td class="prof-slot prof-slot--livre">Livre</td>`;
        }).join("");
        return `<tr><th scope="row">${String(hora).padStart(2, "0")}:00</th>${celulas}</tr>`;
    }).join("");

    document.getElementById("prof-grade").innerHTML = `${cabecalho}<tbody>${linhas}</tbody>`;
}

// ---------- cadastro ----------

// sem parâmetro abre o cadastro; com um profissional, abre a edição dele
function abrirModalCadastro(profissional = null) {
    profissionalEmEdicao = profissional;
    const modal = document.getElementById("modal-novo-profissional");
    modal.querySelector("form").reset();

    const editando = profissional !== null;
    document.getElementById("modal-novo-profissional-titulo").textContent =
        editando ? "Editar profissional da saúde" : "Novo profissional da saúde";
    document.getElementById("prof-salvar").textContent = editando ? "Salvar alterações" : "Salvar profissional";
    document.getElementById("prof-excluir").hidden = !editando;
    // o tipo define a classe do profissional no back-end, então não muda na edição
    document.getElementById("prof-tipo").disabled = editando;

    if (editando) {
        document.getElementById("prof-nome").value = profissional.nome ?? "";
        document.getElementById("prof-registro").value = profissional.registroProfissional ?? "";
        document.getElementById("prof-tipo").value = profissional.tipo ?? "";
        document.getElementById("prof-especialidade").value = profissional.especialidade ?? "";
        document.getElementById("prof-telefone").value = profissional.telefone ?? "";
        document.getElementById("prof-email").value = profissional.email ?? "";
    }
    liberarCampoEspecialidade();
    esconderAlerta();
    modal.showModal();
}

// todo profissional tem especialidade; só no especialista ela é obrigatória
function liberarCampoEspecialidade() {
    const tipo = document.getElementById("prof-tipo").value;
    const campo = document.getElementById("prof-especialidade");
    const dica = document.getElementById("prof-especialidade-dica");
    campo.required = tipo === "ESPECIALISTA";
    campo.placeholder = ESPECIALIDADE_PADRAO[tipo] ? `Em branco: ${ESPECIALIDADE_PADRAO[tipo]}` : "Ex.: Cardiologia";
    dica.textContent = tipo === "ESPECIALISTA" || !tipo
        ? "Obrigatória para médico especialista."
        : `Opcional. Se ficar em branco, será "${ESPECIALIDADE_PADRAO[tipo]}".`;
}

async function salvarProfissional(evento) {
    evento.preventDefault();

    const valor = (id) => document.getElementById(id).value.trim();
    const dados = {
        tipo: valor("prof-tipo") || null,
        nome: valor("prof-nome"),
        registroProfissional: valor("prof-registro"),
        especialidade: valor("prof-especialidade") || null,
        telefone: valor("prof-telefone"),
        email: valor("prof-email"),
    };

    if (!dados.tipo || !dados.nome || !dados.registroProfissional || !dados.telefone || !dados.email) {
        mostrarAlerta("Preencha todos os campos obrigatórios.");
        return;
    }
    if (dados.tipo === "ESPECIALISTA" && !dados.especialidade) {
        mostrarAlerta("Informe a especialidade do médico especialista.");
        return;
    }

    const botao = document.getElementById("prof-salvar");
    botao.disabled = true;
    try {
        if (profissionalEmEdicao) {
            await api.put(`/profissionais/${profissionalEmEdicao.id}`, dados);
        } else {
            await api.post("/profissionais", dados);
        }
        document.getElementById("modal-novo-profissional").close();
        await montarOpcoesDeEspecialidade();
        await carregarProfissionais();
    } catch (erro) {
        // ex.: registro repetido ou e-mail inválido
        mostrarAlerta(erro.message);
    } finally {
        botao.disabled = false;
    }
}

async function excluirProfissional() {
    if (!profissionalEmEdicao) return;
    if (!confirm(`Excluir ${profissionalEmEdicao.nome}? Esta ação não pode ser desfeita.`)) return;

    try {
        await api.delete(`/profissionais/${profissionalEmEdicao.id}`);
        document.getElementById("modal-novo-profissional").close();
        await montarOpcoesDeEspecialidade();
        await carregarProfissionais();
    } catch (erro) {
        // 409: o profissional já tem consultas ou internações e não pode ser apagado
        mostrarAlerta(erro.message);
    }
}

// ---------- pequenos ajudantes da página ----------

function mostrarEstadoNaTabela(mensagem, erro = false) {
    document.getElementById("prof-tabela-corpo").innerHTML = `
        <tr>
            <td colspan="7" class="prof-tabela__estado ${erro ? "prof-tabela__estado--erro" : ""}">
                ${escaparHtml(mensagem)}
            </td>
        </tr>`;
    document.getElementById("prof-paginacao-resumo").textContent = "";
    document.getElementById("prof-paginacao-botoes").innerHTML = "";
}

function mostrarAlerta(mensagem) {
    const alerta = document.getElementById("prof-alerta");
    alerta.textContent = mensagem;
    alerta.hidden = false;
}

function esconderAlerta() {
    document.getElementById("prof-alerta").hidden = true;
}
