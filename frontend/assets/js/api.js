// Comunicação com o back-end (Spring Boot).
// Qualquer página pode importar: import { api } from "../../assets/js/api.js";

export const API_URL = "http://localhost:8080";

// Faz a requisição e devolve o JSON da resposta.
// Se o back-end responder com erro, lança um Error com a mensagem que ele mandou
// e com o status HTTP (erro.status), para a página decidir o que mostrar.
async function requisitar(caminho, metodo = "GET", corpo) {
    const opcoes = { method: metodo, headers: {} };

    if (corpo !== undefined) {
        opcoes.headers["Content-Type"] = "application/json";
        opcoes.body = JSON.stringify(corpo);
    }

    let resposta;
    try {
        resposta = await fetch(API_URL + caminho, opcoes);
    } catch (erroDeRede) {
        // fetch só cai aqui quando nem chegou no servidor (back-end desligado, por exemplo)
        const erro = new Error("Não foi possível conectar ao servidor. Verifique se o back-end está rodando.");
        erro.status = 0;
        throw erro;
    }

    const texto = await resposta.text();

    if (!resposta.ok) {
        const erro = new Error(lerMensagemDeErro(texto, resposta.status));
        erro.status = resposta.status;
        throw erro;
    }

    // 204 (No Content) ou corpo vazio: não tem JSON para ler
    return texto ? JSON.parse(texto) : null;
}

// O GlobalExceptionHandler devolve ou um texto simples ("Quarto não encontrado")
// ou um objeto com um erro por campo ({ "capacidadeMaxima": "..." }).
function lerMensagemDeErro(texto, status) {
    try {
        const json = JSON.parse(texto);
        if (json && typeof json === "object") {
            return Object.values(json).join(" ");
        }
    } catch {
        // não era JSON, então é o texto simples da mensagem
    }
    return texto || `Erro ${status} ao falar com o servidor.`;
}

export const api = {
    get: (caminho) => requisitar(caminho),
    post: (caminho, corpo = {}) => requisitar(caminho, "POST", corpo),
    put: (caminho, corpo) => requisitar(caminho, "PUT", corpo),
    delete: (caminho) => requisitar(caminho, "DELETE"),
};
