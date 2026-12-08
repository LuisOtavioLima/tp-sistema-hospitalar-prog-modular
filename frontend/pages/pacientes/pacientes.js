import { API_URL } from "../../assets/js/api.js";

// endereço da API vem do api.js, igual nas outras páginas
const API = `${API_URL}/pacientes`;

export function init() {
    const root = document.querySelector(".pac-pagina");
    if (!root) return;

    const lista = root.querySelector("[data-lista]");
    const status = root.querySelector("[data-status]");
    const busca = root.querySelector("[data-busca]");
    const dialog = root.querySelector("[data-form-dialog]");
    const form = root.querySelector("[data-form]");
    let pacientes = [];
    let selecionado = null;

    async function requisicao(url, options = {}) {
        let resposta;
        try {
            resposta = await fetch(url, {
                ...options,
                headers: { "Content-Type": "application/json", ...options.headers }
            });
        } catch {
            throw new Error("não foi possível conectar ao servidor. Verifique se o back-end está rodando.");
        }
        if (!resposta.ok) {
            const mensagem = await resposta.text();
            throw new Error(lerMensagem(mensagem) || `Falha na API (${resposta.status})`);
        }
        return resposta.status === 204 ? null : resposta.json();
    }

    // erros de validação chegam como { "cpf": "CPF inválido", ... }: junta as mensagens
    function lerMensagem(texto) {
        try {
            const json = JSON.parse(texto);
            if (json && typeof json === "object") return Object.values(json).join(" ");
        } catch {
            // não era JSON: já é a mensagem
        }
        return texto;
    }

    function formatarData(data) {
        return data ? new Date(`${data}T00:00:00`).toLocaleDateString("pt-BR") : "—";
    }

    function elemento(tag, texto, classe) {
        const no = document.createElement(tag);
        no.textContent = texto ?? "—";
        if (classe) no.className = classe;
        return no;
    }

    function renderizarLista() {
        lista.replaceChildren(lista.querySelector(".pac-lista__linha--cabecalho"));
        const termo = busca.value.trim().toLocaleLowerCase("pt-BR");
        const filtrados = pacientes.filter(p => `${p.nome} ${p.cpf}`.toLocaleLowerCase("pt-BR").includes(termo));
        if (filtrados.length === 0) {
            const vazio = elemento("p", pacientes.length ? "Nenhum paciente corresponde à busca." : "Nenhum paciente cadastrado.");
            vazio.className = "pac-vazio";
            lista.append(vazio);
            return;
        }
        for (const paciente of filtrados) {
            const linha = document.createElement("div");
            linha.className = `pac-lista__linha${selecionado?.id === paciente.id ? " pac-lista__linha--selecionada" : ""}`;
            linha.append(elemento("span", paciente.nome, "pac-lista__nome"), elemento("span", paciente.cpf, "pac-mono"),
                elemento("span", formatarData(paciente.dataNascimento), "pac-mono"), elemento("span", paciente.telefone, "pac-mono"),
                elemento("span", paciente.email, "pac-lista__email"));
            const acoes = elemento("span", "", "pac-lista__acoes");
            const ver = elemento("button", "Ver", "pac-link"); ver.type = "button"; ver.addEventListener("click", () => selecionar(paciente));
            const editar = elemento("button", "Editar", "pac-link"); editar.type = "button"; editar.addEventListener("click", () => abrirFormulario(paciente));
            const excluir = elemento("button", "Excluir", "pac-link"); excluir.type = "button"; excluir.addEventListener("click", () => remover(paciente));
            acoes.append(ver, editar, excluir);
            linha.append(acoes);
            lista.append(linha);
        }
    }

    async function selecionar(paciente) {
        selecionado = paciente;
        renderizarLista();
        root.querySelector("[data-detalhe-titulo]").textContent = paciente.nome;
        const detalhe = root.querySelector("[data-detalhe]");
        detalhe.replaceChildren(
            elemento("p", `CPF: ${paciente.cpf}`), elemento("p", `Nascimento: ${formatarData(paciente.dataNascimento)}`),
            elemento("p", `Telefone: ${paciente.telefone}`), elemento("p", `E-mail: ${paciente.email}`),
            elemento("p", `Endereço: ${paciente.endereco || "—"}`));
        const historico = root.querySelector("[data-historico]");
        historico.replaceChildren();
        try {
            const registros = await requisicao(`${API}/${paciente.id}/atendimentos`);
            if (!registros.length) historico.append(elemento("li", "Nenhum atendimento registrado."));
            for (const registro of registros) {
                const item = elemento("li", "", "pac-evento");
                item.append(elemento("span", registro.tipo), elemento("span", `${formatarData(registro.data)}${registro.horario ? ` · ${registro.horario.slice(0, 5)}` : ""}`, "pac-mono"),
                    elemento("strong", registro.descricao), elemento("span", registro.profissional ? `Profissional: ${registro.profissional}` : "Profissional não informado"),
                    elemento("span", `Situação: ${registro.situacao}`));
                if (registro.observacoes) item.append(elemento("span", registro.observacoes, "pac-evento__obs"));
                historico.append(item);
            }
        } catch (erro) {
            historico.append(elemento("li", `Não foi possível carregar o histórico: ${erro.message}`));
        }
    }

    function abrirFormulario(paciente = null) {
        form.reset();
        form.elements.id.value = paciente?.id ?? "";
        for (const campo of ["nome", "cpf", "dataNascimento", "telefone", "email", "endereco"]) {
            form.elements[campo].value = paciente?.[campo] ?? "";
        }
        root.querySelector("[data-form-titulo]").textContent = paciente ? "Editar paciente" : "Novo paciente";
        root.querySelector("[data-form-erro]").textContent = "";
        dialog.showModal();
    }

    // paciente com consultas ou internações não pode ser apagado: a API devolve 409 com o motivo
    async function remover(paciente) {
        if (!confirm(`Excluir ${paciente.nome}? Esta ação não pode ser desfeita.`)) return;
        try {
            await requisicao(`${API}/${paciente.id}`, { method: "DELETE" });
            if (selecionado?.id === paciente.id) {
                selecionado = null;
                root.querySelector("[data-detalhe-titulo]").textContent = "Selecione um paciente";
                root.querySelector("[data-detalhe]").replaceChildren();
                root.querySelector("[data-historico]").replaceChildren();
            }
            await carregar();
            status.textContent = "Paciente excluído.";
        } catch (erro) {
            // a mensagem da API já explica o motivo (ex.: paciente com internação)
            status.textContent = erro.message;
        }
    }

    async function carregar() {
        status.textContent = "Carregando pacientes…";
        try {
            pacientes = await requisicao(API);
            status.textContent = `${pacientes.length} paciente(s) cadastrado(s).`;
            renderizarLista();
            if (selecionado) {
                selecionado = pacientes.find(p => p.id === selecionado.id) ?? null;
                if (selecionado) await selecionar(selecionado);
            }
        } catch (erro) {
            status.textContent = `Não foi possível conectar à API: ${erro.message}`;
        }
    }

    root.querySelector("[data-novo]").addEventListener("click", () => abrirFormulario());
    root.querySelector("[data-cancelar]").addEventListener("click", () => dialog.close());
    root.querySelector("[data-limpar]").addEventListener("click", () => { busca.value = ""; renderizarLista(); });
    busca.addEventListener("input", renderizarLista);
    form.addEventListener("submit", async evento => {
        evento.preventDefault();
        const dados = Object.fromEntries(new FormData(form));
        const id = dados.id;
        delete dados.id;
        try {
            const salvo = await requisicao(id ? `${API}/${id}` : API, {
                method: id ? "PUT" : "POST", body: JSON.stringify(dados)
            });
            dialog.close();
            status.textContent = id ? "Paciente atualizado." : "Paciente cadastrado.";
            await carregar();
            await selecionar(salvo);
        } catch (erro) {
            root.querySelector("[data-form-erro]").textContent = erro.message;
        }
    });

    carregar();
}
