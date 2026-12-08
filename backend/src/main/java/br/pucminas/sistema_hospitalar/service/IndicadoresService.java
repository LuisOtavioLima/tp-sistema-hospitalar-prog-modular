package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.IndicadoresResponse;
import br.pucminas.sistema_hospitalar.model.*;
import br.pucminas.sistema_hospitalar.repository.*;
import br.pucminas.sistema_hospitalar.util.OperacoesFuncionais;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IndicadoresService {
    private final ConsultaRepository consultaRepository;
    private final AtendimentoEmergenciaRepository emergenciaRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;
    private final QuartoRepository quartoRepository;

    public IndicadoresService(ConsultaRepository consultaRepository,
                              AtendimentoEmergenciaRepository emergenciaRepository,
                              ProcedimentoCirurgicoRepository procedimentoRepository,
                              QuartoRepository quartoRepository) {
        this.consultaRepository = consultaRepository;
        this.emergenciaRepository = emergenciaRepository;
        this.procedimentoRepository = procedimentoRepository;
        this.quartoRepository = quartoRepository;
    }

    public IndicadoresResponse calcular(LocalDate inicio, LocalDate fim) {
        List<Consulta> consultas = OperacoesFuncionais.filtrar(consultaRepository.listarTodas(), consulta ->
                consulta.getSituacao() == SituacaoConsulta.CONCLUIDA
                        && (inicio == null || !consulta.getData().isBefore(inicio))
                        && (fim == null || !consulta.getData().isAfter(fim)));

        Map<String, Long> modalidades = OperacoesFuncionais.agrupar(consultas,
                        c -> c.getTipo().getDescricao()).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> (long) entry.getValue().size()));
        adicionar(modalidades, "Atendimento de emergência", emergenciaRepository.listarTodos().size());
        adicionar(modalidades, "Procedimento cirúrgico", procedimentoRepository.listarTodos().size());

        List<String> profissionais = new ArrayList<>();
        consultas.stream().map(Consulta::getProfissional).filter(p -> p != null)
                .map(ProfissionalSaude::getNome).forEach(profissionais::add);
        emergenciaRepository.listarTodos().stream().map(AtendimentoEmergencia::getProfissional)
                .filter(p -> p != null).map(ProfissionalSaude::getNome).forEach(profissionais::add);
        procedimentoRepository.listarTodos().stream().map(ProcedimentoCirurgico::getCirurgiao)
                .filter(p -> p != null).map(ProfissionalSaude::getNome).forEach(profissionais::add);
        Map<String, Long> porProfissional = OperacoesFuncionais.agrupar(profissionais, Function.identity())
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> (long) entry.getValue().size()));

        List<Quarto> quartos = quartoRepository.listarTodos();
        long disponiveis = OperacoesFuncionais.contar(quartos, Quarto::verificarDisponibilidade);
        long ocupados = quartos.size() - disponiveis;
        return new IndicadoresResponse(consultas.size(), modalidades, porProfissional, disponiveis, ocupados);
    }

    private void adicionar(Map<String, Long> contagem, String modalidade, long quantidade) {
        if (quantidade > 0) contagem.merge(modalidade, quantidade, Long::sum);
    }
}
