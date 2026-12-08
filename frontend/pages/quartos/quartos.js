import { api } from "../../assets/js/api.js";
import { escaparHtml, formatarData, ligarBotoesDeFechar, plural } from "../../assets/js/helpers.js";

const NOMES_TIPO = { ENFERMARIA: "Enfermaria", APARTAMENTO: "Apartamento", UTI: "UTI" };

// guarda todos os quartos (sem filtro) para os indicadores e para o modal de edição
let todosOsQuartos = [];
let quartoEmEdicao = null; // null = cadastrando um quarto novo

// chamado pelo roteador (utils.js) toda vez que a página de quartos é aberta
export async function init() {
    const pagina = document.querySelector(".qto-pagina");
    ligarBotoesDeFechar(pagina);

    pagina.querySelector("[data-modal-alvo='modal-novo-quarto']")
        .addEventListener("click", () => abrirModalQuarto(null));

    // filtros: andar e situação vão para a API (?andar=&disponiveis=), o número filtra aqui mesmo
    document.getElementById("qto-filtro-numero").addEventListener("input", carregarListaFiltrada);
    document.getElementById("qto-filtro-andar").addEventListener("change", carregarListaFiltrada);
    pagina.querySelectorAll("input[name='qto-situacao']").forEach((radio) => {
        radio.addEventListener("change", carregarListaFiltrada);
    });

    // os botões dos cards são criados depois, então o clique é tratado no container
    document.getElementById("qto-andares").addEventListener("click", tratarCliqueNoCard);

    document.querySelector("#modal-novo-quarto form").addEventListener("submit", salvarQuarto);
    document.getElementById("qto-excluir").addEventListener("click", excluirQuarto);

    await recarregar();
}

// busca tudo de novo (depois de salvar ou excluir, por exemplo)
async function recarregar() {
    try {
        todosOsQuartos = await api.get("/quartos");
        atualizarIndicadores();
        montarOpcoesDeAndar();
        await carregarListaFiltrada();
    } catch (erro) {
        mostrarEstado(erro.message, true);
        document.getElementById("qto-andares").innerHTML = "";
    }
}

function atualizarIndicadores() {
    const disponiveis = todosOsQuartos.filter((quarto) => quarto.situacao === "DISPONIVEL").length;
    const leitosTotal = todosOsQuartos.reduce((soma, quarto) => soma + quarto.capacidadeMaxima, 0);
    const leitosOcupados = todosOsQuartos.reduce((soma, quarto) => soma + quarto.ocupacaoAtual, 0);

    document.getElementById("qto-total").textContent = todosOsQuartos.length;
    document.getElementById("qto-disponiveis").textContent = disponiveis;
    document.getElementById("qto-ocupados").textContent = todosOsQuartos.length - disponiveis;
    document.getElementById("qto-leitos-livres").textContent = leitosTotal - leitosOcupados;
    document.getElementById("qto-leitos-total").textContent = leitosTotal;
}

function montarOpcoesDeAndar() {
    const select = document.getElementById("qto-filtro-andar");
    const selecionado = select.value;
    // Set remove os andares repetidos
    const andares = [...new Set(todosOsQuartos.map((quarto) => quarto.andar))].sort((a, b) => a - b);

    select.innerHTML = `<option value="">Todos</option>` + andares
        .map((andar) => `<option value="${andar}">${nomeDoAndar(andar)}</option>`)
        .join("");
    select.value = andares.includes(Number(selecionado)) ? selecionado : "";
}

async function carregarListaFiltrada() {
    const andar = document.getElementById("qto-filtro-andar").value;
    const disponiveis = document.querySelector("input[name='qto-situacao']:checked").value;
    const numero = document.getElementById("qto-filtro-numero").value.trim();

    const parametros = new URLSearchParams();
    if (andar !== "") parametros.append("andar", andar);
    if (disponiveis !== "") parametros.append("disponiveis", disponiveis);

    try {
        let quartos = await api.get(`/quartos?${parametros}`);
        if (numero) {
            quartos = quartos.filter((quarto) => String(quarto.numeroIdentificacao).includes(numero));
        }
        renderizarAndares(quartos);
    } catch (erro) {
        mostrarEstado(erro.message, true);
    }
}

function renderizarAndares(quartos) {
    const container = document.getElementById("qto-andares");

    if (todosOsQuartos.length === 0) {
        mostrarEstado("Nenhum quarto cadastrado ainda. Use “+ Novo quarto” para cadastrar o primeiro.");
        container.innerHTML = "";
        return;
    }
    if (quartos.length === 0) {
        mostrarEstado("Nenhum quarto encontrado com esses filtros.");
        container.innerHTML = "";
        return;
    }
    esconderEstado();

    // agrupa os quartos por andar: { 1: [...], 2: [...] }
    const porAndar = {};
    quartos.forEach((quarto) => {
        porAndar[quarto.andar] = porAndar[quarto.andar] || [];
        porAndar[quarto.andar].push(quarto);
    });

    container.innerHTML = Object.keys(porAndar)
        .sort((a, b) => a - b)
        .map((andar) => montarSecaoDoAndar(Number(andar), porAndar[andar]))
        .join("");
}

function montarSecaoDoAndar(andar, quartos) {
    const leitosLivres = quartos.reduce((soma, q) => soma + (q.capacidadeMaxima - q.ocupacaoAtual), 0);

    return `
        <section class="qto-andar" aria-labelledby="qto-andar-${andar}">
            <div class="qto-andar__topo">
                <h2 id="qto-andar-${andar}" class="qto-andar__titulo">${nomeDoAndar(andar)}</h2>
                <span class="qto-andar__resumo">
                    ${plural(quartos.length, "quarto", "quartos")} · ${plural(leitosLivres, "leito livre", "leitos livres")}
                </span>
            </div>
            <div class="qto-grade">${quartos.map(montarCardDoQuarto).join("")}</div>
        </section>`;
}

function montarCardDoQuarto(quarto) {
    const disponivel = quarto.situacao === "DISPONIVEL";

    // um quadradinho por leito: os primeiros são os ocupados
    let leitos = "";
    for (let i = 0; i < quarto.capacidadeMaxima; i++) {
        const classe = i < quarto.ocupacaoAtual ? "qto-leito--ocupado" : "qto-leito--livre";
        leitos += `<span class="qto-leito ${classe}"></span>`;
    }

    return `
        <article class="qto-card qto-quarto">
            <div class="qto-quarto__topo">
                <h3 class="qto-quarto__titulo">Quarto ${quarto.numeroIdentificacao}</h3>
                <span class="qto-selo ${disponivel ? "qto-selo--disponivel" : "qto-selo--ocupado"}">
                    ${disponivel ? "Disponível" : "Ocupado"}
                </span>
            </div>
            <p class="qto-quarto__tipo">${NOMES_TIPO[quarto.tipo] || quarto.tipo}</p>
            <div class="qto-leitos" aria-hidden="true">${leitos}</div>
            <p class="qto-quarto__ocupacao">
                <span class="qto-mono">${quarto.ocupacaoAtual} de ${quarto.capacidadeMaxima}</span> leitos ocupados
            </p>
            <div class="qto-quarto__acoes">
                <button type="button" class="qto-link" data-acao="ocupantes" data-id="${quarto.id}">Ocupantes</button>
                <button type="button" class="qto-link" data-acao="editar" data-id="${quarto.id}">Editar</button>
            </div>
        </article>`;
}

function tratarCliqueNoCard(evento) {
    const botao = evento.target.closest("button[data-acao]");
    if (!botao) return;

    const quarto = todosOsQuartos.find((q) => q.id === Number(botao.dataset.id));
    if (botao.dataset.acao === "editar") {
        abrirModalQuarto(quarto);
    } else {
        abrirOcupantes(quarto);
    }
}

// ---------- modal de cadastro / edição ----------

function abrirModalQuarto(quarto) {
    quartoEmEdicao = quarto;
    const modal = document.getElementById("modal-novo-quarto");
    modal.querySelector("form").reset();
    esconderAlerta();

    document.getElementById("modal-novo-quarto-titulo").textContent =
        quarto ? `Editar quarto ${quarto.numeroIdentificacao}` : "Novo quarto";
    document.getElementById("qto-excluir").hidden = !quarto;

    if (quarto) {
        document.getElementById("qto-numero").value = quarto.numeroIdentificacao;
        document.getElementById("qto-andar").value = quarto.andar;
        document.getElementById("qto-capacidade").value = quarto.capacidadeMaxima;
        document.getElementById("qto-tipo").value = quarto.tipo;
    }

    // a situação é só informativa: quem calcula é o back-end
    const ocupacao = quarto ? quarto.ocupacaoAtual : 0;
    const disponivel = !quarto || quarto.situacao === "DISPONIVEL";
    document.getElementById("qto-situacao-atual").innerHTML = `
        <span class="qto-selo ${disponivel ? "qto-selo--disponivel" : "qto-selo--ocupado"}">
            ${disponivel ? "Disponível" : "Ocupado"}
        </span>
        <span class="qto-situacao-atual__texto">
            ${quarto ? `${ocupacao} de ${quarto.capacidadeMaxima}` : "0"} leitos ocupados
        </span>`;

    modal.showModal();
}

async function salvarQuarto(evento) {
    evento.preventDefault(); // não deixa o formulário recarregar a página

    const dados = {
        numeroIdentificacao: lerNumero("qto-numero"),
        andar: lerNumero("qto-andar"),
        capacidadeMaxima: lerNumero("qto-capacidade"),
        tipo: document.getElementById("qto-tipo").value || null,
    };

    if (dados.numeroIdentificacao === null || dados.andar === null
        || dados.capacidadeMaxima === null || !dados.tipo) {
        mostrarAlerta("Preencha todos os campos obrigatórios.");
        return;
    }

    const botao = document.getElementById("qto-salvar");
    botao.disabled = true;
    try {
        if (quartoEmEdicao) {
            await api.put(`/quartos/${quartoEmEdicao.id}`, dados);
        } else {
            await api.post("/quartos", dados);
        }
        document.getElementById("modal-novo-quarto").close();
        await recarregar();
    } catch (erro) {
        // ex.: número repetido ou capacidade menor que a ocupação atual
        mostrarAlerta(erro.message);
    } finally {
        botao.disabled = false;
    }
}

async function excluirQuarto() {
    if (!quartoEmEdicao) return;
    if (!confirm(`Excluir o quarto ${quartoEmEdicao.numeroIdentificacao}?`)) return;

    try {
        await api.delete(`/quartos/${quartoEmEdicao.id}`);
        document.getElementById("modal-novo-quarto").close();
        await recarregar();
    } catch (erro) {
        // ex.: quarto com paciente internado não pode ser removido
        mostrarAlerta(erro.message);
    }
}

// ---------- modal de ocupantes ----------

async function abrirOcupantes(quarto) {
    const lista = document.getElementById("qto-ocupantes-lista");
    document.getElementById("modal-ocupantes-titulo").textContent = `Ocupantes do quarto ${quarto.numeroIdentificacao}`;
    document.getElementById("qto-ocupantes-subtitulo").textContent =
        `${quarto.ocupacaoAtual} de ${quarto.capacidadeMaxima} leitos ocupados`;
    lista.innerHTML = "<li>Carregando…</li>";
    document.getElementById("modal-ocupantes").showModal();

    try {
        // histórico do quarto, só as internações que ainda não tiveram alta
        const internacoes = await api.get(`/internacoes?quartoId=${quarto.id}&ativas=true`);
        lista.innerHTML = internacoes.length === 0
            ? "<li>Nenhum paciente internado neste quarto.</li>"
            : internacoes.map((internacao) => `
                <li>
                    <strong>${escaparHtml(internacao.paciente.nome)}</strong>
                    <span class="qto-ocupantes__detalhe">
                        Entrada ${formatarData(internacao.dataEntrada)} ·
                        alta prevista ${formatarData(internacao.dataPrevistaAlta)} ·
                        ${escaparHtml(internacao.profissional.nome)}
                    </span>
                </li>`).join("");
    } catch (erro) {
        lista.innerHTML = `<li>${escaparHtml(erro.message)}</li>`;
    }
}

// ---------- pequenos ajudantes da página ----------

function nomeDoAndar(andar) {
    return andar === 0 ? "Térreo" : `${andar}º andar`;
}

function lerNumero(id) {
    const valor = document.getElementById(id).value;
    return valor === "" ? null : Number(valor);
}

function mostrarEstado(mensagem, erro = false) {
    const estado = document.getElementById("qto-estado");
    estado.textContent = mensagem;
    estado.classList.toggle("qto-estado--erro", erro);
    estado.hidden = false;
}

function esconderEstado() {
    document.getElementById("qto-estado").hidden = true;
}

function mostrarAlerta(mensagem) {
    const alerta = document.getElementById("qto-alerta");
    alerta.textContent = mensagem;
    alerta.hidden = false;
}

function esconderAlerta() {
    document.getElementById("qto-alerta").hidden = true;
}
