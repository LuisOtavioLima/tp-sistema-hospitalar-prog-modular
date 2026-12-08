// Funções pequenas usadas pelas páginas (datas, texto e modais).

// "2026-11-05" -> "05/11/2026"
export function formatarData(dataIso) {
    if (!dataIso) {
        return "—";
    }
    const [ano, mes, dia] = dataIso.split("-");
    return `${dia}/${mes}/${ano}`;
}

// data de hoje no formato do back-end ("2026-12-07"), usando o fuso do computador
export function hojeIso() {
    return paraIso(new Date());
}

export function paraIso(data) {
    const ano = data.getFullYear();
    const mes = String(data.getMonth() + 1).padStart(2, "0");
    const dia = String(data.getDate()).padStart(2, "0");
    return `${ano}-${mes}-${dia}`;
}

// Evita que um texto digitado pelo usuário vire HTML quando usamos innerHTML
export function escaparHtml(texto) {
    return String(texto ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

// "1 leito" / "2 leitos"
export function plural(quantidade, singular, pluralTexto) {
    return `${quantidade} ${quantidade === 1 ? singular : pluralTexto}`;
}

// Liga os botões com data-fechar-modal de todos os <dialog> dentro da página
export function ligarBotoesDeFechar(raiz) {
    raiz.querySelectorAll("[data-fechar-modal]").forEach((botao) => {
        botao.addEventListener("click", () => botao.closest("dialog").close());
    });
}
