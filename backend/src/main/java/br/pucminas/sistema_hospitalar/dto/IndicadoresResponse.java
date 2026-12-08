package br.pucminas.sistema_hospitalar.dto;

import java.util.Map;

public record IndicadoresResponse(
        long consultasRealizadas,
        Map<String, Long> atendimentosPorModalidade,
        Map<String, Long> atendimentosPorProfissional,
        long quartosDisponiveis,
        long quartosOcupados) { }
