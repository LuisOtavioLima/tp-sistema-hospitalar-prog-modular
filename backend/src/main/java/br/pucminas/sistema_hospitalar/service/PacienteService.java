package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ConsultaRepository;
import br.pucminas.sistema_hospitalar.repository.InternacaoRepository;
import br.pucminas.sistema_hospitalar.repository.AtendimentoEmergenciaRepository;
import br.pucminas.sistema_hospitalar.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.dto.RegistroHistoricoResponse;
import br.pucminas.sistema_hospitalar.model.Consulta;
import br.pucminas.sistema_hospitalar.model.Internacao;
import br.pucminas.sistema_hospitalar.model.AtendimentoEmergencia;
import br.pucminas.sistema_hospitalar.model.ProcedimentoCirurgico;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;

@Service
public class PacienteService {

    private final PacienteRepository repository;
    private final ConsultaRepository consultaRepository;
    private final InternacaoRepository internacaoRepository;
    private final AtendimentoEmergenciaRepository emergenciaRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;

    public PacienteService(PacienteRepository repository, ConsultaRepository consultaRepository,
                           InternacaoRepository internacaoRepository,
                           AtendimentoEmergenciaRepository emergenciaRepository,
                           ProcedimentoCirurgicoRepository procedimentoRepository) {
        this.repository = repository;
        this.consultaRepository = consultaRepository;
        this.internacaoRepository = internacaoRepository;
        this.emergenciaRepository = emergenciaRepository;
        this.procedimentoRepository = procedimentoRepository;
    }

    public Paciente salvar(Paciente paciente) {
        return repository.salvar(paciente);
    }

    public List<Paciente> listarTodos() {
        return repository.listarTodos();
    }

    public Paciente buscarPorId(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado: " + id));
    }

    public Paciente atualizar(Long id, Paciente pacienteAtualizado) {
        Paciente pacienteExistente = buscarPorId(id);
        pacienteAtualizado.setId(pacienteExistente.getId());
        return repository.salvar(pacienteAtualizado);
    }

    public void remover(Long id) {
        if (!repository.remover(id)) {
            throw new RecursoNaoEncontradoException("Paciente não encontrado: " + id);
        }
    }

    public List<RegistroHistoricoResponse> buscarHistorico(Long pacienteId) {
        buscarPorId(pacienteId);
        List<RegistroHistoricoResponse> historico = new ArrayList<>();

        consultaRepository.listarTodas().stream()
                .filter(c -> c.getPaciente().getId().equals(pacienteId))
                .map(this::historicoConsulta).forEach(historico::add);
        internacaoRepository.listarTodos().stream()
                .filter(i -> i.getPaciente().getId().equals(pacienteId))
                .map(this::historicoInternacao).forEach(historico::add);
        emergenciaRepository.listarTodos().stream()
                .filter(a -> a.getPaciente().getId().equals(pacienteId))
                .map(this::historicoEmergencia).forEach(historico::add);
        procedimentoRepository.listarTodos().stream()
                .filter(p -> p.getPaciente().getId().equals(pacienteId))
                .map(this::historicoProcedimento).forEach(historico::add);

        return historico.stream()
                .sorted(Comparator.comparing(RegistroHistoricoResponse::data,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private RegistroHistoricoResponse historicoConsulta(Consulta c) {
        return new RegistroHistoricoResponse("CONSULTA", c.getId(), c.getData(), c.getHorario(),
                c.getMotivo(), c.getProfissional().getNome(), c.getSituacao().name(), c.getObservacoes());
    }

    private RegistroHistoricoResponse historicoInternacao(Internacao i) {
        return new RegistroHistoricoResponse("INTERNACAO", i.getId(), i.getDataEntrada(), null,
                "Quarto " + i.getQuarto().getNumeroIdentificacao(), i.getProfissional().getNome(),
                i.isAtiva() ? "ATIVA" : "ENCERRADA", juntar(i.getObservacoes(), i.getObservacoesAlta()));
    }

    private RegistroHistoricoResponse historicoEmergencia(AtendimentoEmergencia a) {
        return new RegistroHistoricoResponse("EMERGENCIA", a.getId(), a.getData(), a.getHorario(),
                a.getMotivo(), a.getProfissional() == null ? null : a.getProfissional().getNome(),
                a.getSituacao().name(), null);
    }

    private RegistroHistoricoResponse historicoProcedimento(ProcedimentoCirurgico p) {
        return new RegistroHistoricoResponse("PROCEDIMENTO", p.getId(),
                p.getDataHoraPrevista() == null ? p.getData() : p.getDataHoraPrevista().toLocalDate(),
                p.getDataHoraPrevista() == null ? p.getHorario() : p.getDataHoraPrevista().toLocalTime(),
                p.getDescricao(), p.getCirurgiao() == null ? null : p.getCirurgiao().getNome(),
                p.getSituacao().name(), juntar(p.getObservacoesPreOperatorias(), p.getObservacoesPosOperatorias()));
    }

    private String juntar(String primeira, String segunda) {
        if (primeira == null || primeira.isBlank()) return segunda;
        if (segunda == null || segunda.isBlank()) return primeira;
        return primeira + " | Alta: " + segunda;
    }
}
