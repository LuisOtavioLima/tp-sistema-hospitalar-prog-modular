package br.pucminas.sistema_hospitalar.exception;

// Lançada quando o profissional não pode realizar o atendimento pedido:
// consulta especializada com quem não tem a especialidade, ou procedimento cirúrgico
// com quem não é cirurgião habilitado. O GlobalExceptionHandler devolve 400 (Bad Request).
public class ProfissionalIncompativelException extends RegraNegocioException {

    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
