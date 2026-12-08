package br.pucminas.sistema_hospitalar.model;

// Situação de uma internação, calculada a partir das datas registradas
public enum SituacaoInternacao {
    AGUARDANDO_ENTRADA, // criada, mas a entrada no quarto ainda não foi registrada
    ATIVA,              // paciente ocupando um leito
    ENCERRADA           // alta registrada, leito liberado
}
