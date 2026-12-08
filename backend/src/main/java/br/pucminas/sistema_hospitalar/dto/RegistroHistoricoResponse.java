package br.pucminas.sistema_hospitalar.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record RegistroHistoricoResponse(
        String tipo,
        Long id,
        LocalDate data,
        LocalTime horario,
        String descricao,
        String profissional,
        String situacao,
        String observacoes) { }
