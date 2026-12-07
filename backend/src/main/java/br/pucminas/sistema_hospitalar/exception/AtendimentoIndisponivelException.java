package br.pucminas.sistema_hospitalar.exception;

// Lançada quando o horário pedido já está ocupado: pelo profissional (regra 3)
// ou pelo próprio paciente, que não pode ter dois atendimentos simultâneos.
// Herda de RegraNegocioException, mas tem tratamento próprio no GlobalExceptionHandler (409 Conflict).
public class AtendimentoIndisponivelException extends RegraNegocioException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
