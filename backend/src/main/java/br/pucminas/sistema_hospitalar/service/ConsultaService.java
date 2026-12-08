package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.ConsultaRequest;
import br.pucminas.sistema_hospitalar.dto.ConsultaUpdateRequest;
import br.pucminas.sistema_hospitalar.dto.ReagendamentoRequest;
import br.pucminas.sistema_hospitalar.exception.AtendimentoIndisponivelException;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Consulta;
import br.pucminas.sistema_hospitalar.model.ConsultaEspecializada;
import br.pucminas.sistema_hospitalar.model.ConsultaRotina;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.SituacaoConsulta;
import br.pucminas.sistema_hospitalar.repository.ConsultaRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

@Service
public class ConsultaService {

    // ordem padrão das listagens: da consulta mais cedo para a mais tarde
    public static final Comparator<Consulta> POR_DATA_E_HORARIO =
            Comparator.comparing(Consulta::getData).thenComparing(Consulta::getHorario);

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConsultaRepository repository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalSaudeRepository profissionalRepository;

    public ConsultaService(ConsultaRepository repository, PacienteRepository pacienteRepository,
                           ProfissionalSaudeRepository profissionalRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
    }

    public Consulta agendar(ConsultaRequest dados) {
        Paciente paciente = pacienteRepository.buscarPorId(dados.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado"));
        ProfissionalSaude profissional = buscarProfissional(dados.profissionalId());

        Consulta consulta = switch (dados.tipo()) {
            case ROTINA -> new ConsultaRotina(dados.data(), dados.horario(), paciente, profissional, dados.motivo());
            case ESPECIALIZADA -> new ConsultaEspecializada(dados.data(), dados.horario(), paciente, profissional,
                    dados.motivo(), dados.especialidade());
        };
        consulta.validarCondicoes();
        validarDisponibilidade(profissional, paciente, dados.data(), dados.horario(), null);
        return repository.salvar(consulta);
    }

    // um único método de listagem: o critério (Predicate) e a ordem (Comparator) vêm de quem chama
    public List<Consulta> listar(Predicate<Consulta> criterio, Comparator<Consulta> ordem) {
        return repository.listarTodas().stream()
                .filter(criterio)
                .sorted(ordem)
                .toList();
    }

    public List<Consulta> listar(Predicate<Consulta> criterio) {
        return listar(criterio, POR_DATA_E_HORARIO);
    }

    public Consulta buscarPorId(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta não encontrada"));
    }

    public Consulta atualizar(Long id, ConsultaUpdateRequest dados) {
        Consulta consulta = buscarPorId(id);
        ProfissionalSaude profissional = buscarProfissional(dados.profissionalId());
        validarDisponibilidade(profissional, consulta.getPaciente(), dados.data(), dados.horario(), id);
        consulta.atualizarAgendamento(profissional, dados.data(), dados.horario(), dados.motivo());
        return repository.salvar(consulta);
    }

    public Consulta confirmar(Long id) {
        Consulta consulta = buscarPorId(id);
        consulta.confirmar();
        return repository.salvar(consulta);
    }

    public Consulta iniciar(Long id) {
        Consulta consulta = buscarPorId(id);
        consulta.iniciar();
        return repository.salvar(consulta);
    }

    public Consulta concluir(Long id, String observacoes) {
        Consulta consulta = buscarPorId(id);
        consulta.concluir(observacoes);
        // com o banco, o paciente buscado não fica "vigiado" fora de uma transação,
        // então o histórico só é gravado se o paciente for salvo de novo
        pacienteRepository.buscarPorId(consulta.getPaciente().getId()).ifPresent(paciente -> {
            paciente.adicionarNoHistorico(consulta.resumo());
            pacienteRepository.salvar(paciente);
        });
        return repository.salvar(consulta);
    }

    public Consulta cancelar(Long id) {
        Consulta consulta = buscarPorId(id);
        consulta.cancelar();
        return repository.salvar(consulta);
    }

    public Consulta registrarNaoComparecimento(Long id) {
        Consulta consulta = buscarPorId(id);
        consulta.registrarNaoComparecimento();
        return repository.salvar(consulta);
    }

    public Consulta reagendar(Long id, ReagendamentoRequest dados) {
        Consulta consulta = buscarPorId(id);
        validarDisponibilidade(consulta.getProfissional(), consulta.getPaciente(), dados.data(), dados.horario(), id);
        consulta.reagendar(dados.data(), dados.horario());
        return repository.salvar(consulta);
    }

    public Consulta registrarObservacoes(Long id, String observacoes) {
        Consulta consulta = buscarPorId(id);
        consulta.registrarObservacoes(observacoes);
        return repository.salvar(consulta);
    }

    public void remover(Long id) {
        Consulta consulta = buscarPorId(id);
        // o que já foi atendido faz parte do histórico do paciente
        if (consulta.getSituacao() == SituacaoConsulta.EM_ATENDIMENTO
                || consulta.getSituacao() == SituacaoConsulta.CONCLUIDA) {
            throw new RegraNegocioException("Não é possível remover uma consulta em atendimento ou concluída");
        }
        repository.remover(id);
    }

    private ProfissionalSaude buscarProfissional(Long id) {
        return profissionalRepository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado"));
    }

    // Regras de disponibilidade: nem o profissional (regra 3) nem o paciente podem ter
    // dois atendimentos no mesmo horário. As duas usam o mesmo critério base, só muda de quem é a agenda.
    private void validarDisponibilidade(ProfissionalSaude profissional, Paciente paciente,
                                        LocalDate data, LocalTime horario, Long consultaIgnorada) {
        if (LocalDateTime.of(data, horario).isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível agendar uma consulta para um horário que já passou");
        }

        Predicate<Consulta> mesmoHorario = FiltrosConsulta.noHorario(data, horario)
                .and(FiltrosConsulta.ocupandoAgenda())
                .and(FiltrosConsulta.exceto(consultaIgnorada));
        String quando = data.format(FORMATO_DATA) + " às " + horario;

        if (existe(mesmoHorario.and(FiltrosConsulta.porProfissional(profissional.getId())))) {
            throw new AtendimentoIndisponivelException("O profissional " + profissional.getNome()
                    + " já possui um atendimento agendado em " + quando);
        }
        if (existe(mesmoHorario.and(FiltrosConsulta.porPaciente(paciente.getId())))) {
            throw new AtendimentoIndisponivelException("O paciente " + paciente.getNome()
                    + " já possui um atendimento agendado em " + quando);
        }
    }

    private boolean existe(Predicate<Consulta> criterio) {
        return repository.listarTodas().stream().anyMatch(criterio);
    }
}
