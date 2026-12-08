package br.pucminas.sistema_hospitalar.exception;

public class AtendimentoIndisponivelException extends RuntimeException {
    public AtendimentoIndisponivelException(String mensagem) { super(mensagem); }
}
