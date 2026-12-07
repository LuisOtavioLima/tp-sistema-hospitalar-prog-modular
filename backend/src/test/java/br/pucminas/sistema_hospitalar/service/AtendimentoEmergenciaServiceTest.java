package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.model.AtendimentoEmergencia;
import br.pucminas.sistema_hospitalar.model.EspecialistaDeTeste;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.PrioridadeAtendimento;
import br.pucminas.sistema_hospitalar.model.SituacaoEmergencia;
import br.pucminas.sistema_hospitalar.repository.AtendimentoEmergenciaRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Ordenação dos atendimentos de emergência com o Comparator POR_PRIORIDADE
class AtendimentoEmergenciaServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 7);

    private AtendimentoEmergenciaRepository repository;
    private AtendimentoEmergenciaService service;
    private final Paciente paciente = new Paciente(1L, "Maria", "52998224725", "maria@email.com", null, null);

    @BeforeEach
    void preparar() {
        repository = new AtendimentoEmergenciaRepository();
        service = new AtendimentoEmergenciaService(repository, new PacienteRepository(),
                new ProfissionalSaudeRepository());
    }

    private void registrar(String motivo, PrioridadeAtendimento prioridade, LocalTime chegada) {
        repository.salvar(new AtendimentoEmergencia(HOJE, chegada, paciente, motivo, prioridade));
    }

    private List<String> motivos(List<AtendimentoEmergencia> atendimentos) {
        return atendimentos.stream().map(AtendimentoEmergencia::getMotivo).toList();
    }

    @Test
    void ordenaDaPrioridadeMaisCriticaParaAMenosCritica() {
        registrar("Febre", PrioridadeAtendimento.BAIXA, LocalTime.of(8, 0));
        registrar("Fratura", PrioridadeAtendimento.ALTA, LocalTime.of(8, 5));
        registrar("Infarto", PrioridadeAtendimento.CRITICA, LocalTime.of(8, 10));
        registrar("Corte", PrioridadeAtendimento.MODERADA, LocalTime.of(8, 15));

        List<AtendimentoEmergencia> fila = service.listarPorSituacao(SituacaoEmergencia.AGUARDANDO);

        assertEquals(List.of("Infarto", "Fratura", "Corte", "Febre"), motivos(fila));
    }

    @Test
    void mesmaPrioridadeAtendePrimeiroQuemChegouAntes() {
        registrar("Chegou depois", PrioridadeAtendimento.ALTA, LocalTime.of(9, 30));
        registrar("Chegou antes", PrioridadeAtendimento.ALTA, LocalTime.of(9, 0));
        registrar("Crítico tardio", PrioridadeAtendimento.CRITICA, LocalTime.of(10, 0));

        List<AtendimentoEmergencia> fila = service.listarPorSituacao(SituacaoEmergencia.AGUARDANDO);

        assertEquals(List.of("Crítico tardio", "Chegou antes", "Chegou depois"), motivos(fila));
    }

    @Test
    void filaMostraSoASituacaoPedida() {
        registrar("Febre", PrioridadeAtendimento.BAIXA, LocalTime.of(8, 0));
        AtendimentoEmergencia iniciado = new AtendimentoEmergencia(HOJE, LocalTime.of(8, 1), paciente,
                "Infarto", PrioridadeAtendimento.CRITICA);
        iniciado.iniciar(new EspecialistaDeTeste(1L, "Bruno", "Cardiologia"));
        repository.salvar(iniciado);

        assertEquals(List.of("Febre"), motivos(service.listarPorSituacao(SituacaoEmergencia.AGUARDANDO)));
        assertEquals(List.of("Infarto"), motivos(service.listarPorSituacao(SituacaoEmergencia.INICIADO)));
    }

    @Test
    void mesmaListagemAceitaOutroCriterioEOutraOrdem() {
        registrar("Febre", PrioridadeAtendimento.BAIXA, LocalTime.of(8, 0));
        registrar("Infarto", PrioridadeAtendimento.CRITICA, LocalTime.of(8, 10));
        registrar("Fratura", PrioridadeAtendimento.ALTA, LocalTime.of(8, 5));

        // sem método novo: só as graves, da menos para a mais crítica
        List<AtendimentoEmergencia> graves = service.listar(
                a -> a.getPrioridade().compareTo(PrioridadeAtendimento.ALTA) >= 0,
                AtendimentoEmergenciaService.POR_PRIORIDADE.reversed());

        assertEquals(List.of("Fratura", "Infarto"), motivos(graves));
    }
}
