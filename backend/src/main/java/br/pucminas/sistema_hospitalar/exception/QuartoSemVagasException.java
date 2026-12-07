package br.pucminas.sistema_hospitalar.exception;

// Lançada quando alguém tenta internar um paciente num quarto que já está lotado.
// Herda de RegraNegocioException porque continua sendo uma regra de negócio,
// mas tem um tratamento próprio no GlobalExceptionHandler (409 Conflict).
public class QuartoSemVagasException extends RegraNegocioException {

    public QuartoSemVagasException(int numeroQuarto, int capacidadeMaxima) {
        super("O quarto " + numeroQuarto + " atingiu a capacidade máxima ("
                + capacidadeMaxima + "/" + capacidadeMaxima + "). Selecione outro quarto.");
    }
}
