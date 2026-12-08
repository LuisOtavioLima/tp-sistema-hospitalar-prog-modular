package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.ConsultaRequest;
import br.pucminas.sistema_hospitalar.dto.ConsultaUpdateRequest;
import br.pucminas.sistema_hospitalar.dto.ReagendamentoRequest;
import br.pucminas.sistema_hospitalar.exception.AtendimentoIndisponivelException;
import br.pucminas.sistema_hospitalar.exception.ProfissionalIncompativelException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Consulta;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.DadosDeTeste;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.SituacaoConsulta;
import br.pucminas.sistema_hospitalar.model.TipoConsulta;
import br.pucminas.sistema_hospitalar.repository.ConsultaRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testes das regras de agendamento do ConsultaService, usando o banco H2 em memória dos testes
// (src/test/resources). O @DirtiesContext descarta o banco depois de cada teste, então um não interfere
// no outro. É AFTER_EACH, e não BEFORE_EACH, porque com @Nested o BEFORE fecha o contexto já injetado.
// Cada regra tem o cenário de sucesso e o de bloqueio.
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ConsultaServiceTest {

    // sempre no futuro, senão o agendamento é recusado por ser no passado
    private static final LocalDate DIA = LocalDate.now().plusDays(7);
    private static final LocalTime NOVE_HORAS = LocalTime.of(9, 0);
    private static final LocalTime DEZ_HORAS = LocalTime.of(10, 0);
    private static final LocalTime ONZE_HORAS = LocalTime.of(11, 0);

    @Autowired
    private ConsultaRepository consultaRepository;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private ProfissionalSaudeRepository profissionalRepository;
    @Autowired
    private ConsultaService service;

    private Paciente maria;
    private Paciente joao;
    private ProfissionalSaude clinica;
    private ProfissionalSaude cardiologista;
    private ProfissionalSaude ortopedista;

    @BeforeEach
    void preparar() {
        maria = pacienteRepository.salvar(DadosDeTeste.paciente("Maria", "52998224725"));
        joao = pacienteRepository.salvar(DadosDeTeste.paciente("João", "11144477735"));
        clinica = profissionalRepository.salvar(DadosDeTeste.clinico("Ana"));
        cardiologista = profissionalRepository.salvar(DadosDeTeste.especialista("Bruno", "Cardiologia"));
        ortopedista = profissionalRepository.salvar(DadosDeTeste.especialista("Carla", "Ortopedia"));
    }

    private Consulta agendarRotina(Paciente paciente, ProfissionalSaude profissional, LocalTime horario) {
        return service.agendar(new ConsultaRequest(TipoConsulta.ROTINA, paciente.getId(), profissional.getId(),
                DIA, horario, "Check-up", null));
    }

    private Consulta agendarEspecializada(Paciente paciente, ProfissionalSaude profissional,
                                          LocalTime horario, String especialidade) {
        return service.agendar(new ConsultaRequest(TipoConsulta.ESPECIALIZADA, paciente.getId(),
                profissional.getId(), DIA, horario, "Dor no peito", especialidade));
    }

    @Nested
    class DisponibilidadeDoProfissional {

        @Test
        void agendaQuandoOProfissionalEstaLivre() {
            agendarRotina(maria, clinica, DEZ_HORAS);
            Consulta outra = agendarRotina(joao, clinica, ONZE_HORAS);

            assertEquals(SituacaoConsulta.AGENDADA, outra.getSituacao());
            assertEquals(2, consultaRepository.listarTodas().size());
        }

        @Test
        void bloqueiaSegundoAtendimentoNoMesmoHorario() {
            agendarRotina(maria, clinica, DEZ_HORAS);

            AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                    () -> agendarRotina(joao, clinica, DEZ_HORAS));

            assertTrue(erro.getMessage().contains("O profissional Ana"));
            assertEquals(1, consultaRepository.listarTodas().size());
        }

        @Test
        void consultaCanceladaLiberaOHorario() {
            Consulta primeira = agendarRotina(maria, clinica, DEZ_HORAS);
            service.cancelar(primeira.getId());

            assertDoesNotThrow(() -> agendarRotina(joao, clinica, DEZ_HORAS));
        }

        @Test
        void naoComparecimentoLiberaOHorario() {
            Consulta primeira = agendarRotina(maria, clinica, DEZ_HORAS);
            service.registrarNaoComparecimento(primeira.getId());

            assertDoesNotThrow(() -> agendarRotina(joao, clinica, DEZ_HORAS));
        }

        @Test
        void editarParaHorarioOcupadoEBloqueadoENaoAlteraAConsulta() {
            agendarRotina(maria, clinica, DEZ_HORAS);
            Consulta deJoao = agendarRotina(joao, clinica, ONZE_HORAS);

            assertThrows(AtendimentoIndisponivelException.class, () -> service.atualizar(deJoao.getId(),
                    new ConsultaUpdateRequest(clinica.getId(), DIA, DEZ_HORAS, "Retorno")));

            assertEquals(ONZE_HORAS, service.buscarPorId(deJoao.getId()).getHorario());
        }

        @Test
        void editarMantendoOMesmoHorarioNaoConflitaComElaMesma() {
            Consulta consulta = agendarRotina(maria, clinica, DEZ_HORAS);

            Consulta editada = service.atualizar(consulta.getId(),
                    new ConsultaUpdateRequest(clinica.getId(), DIA, DEZ_HORAS, "Retorno"));

            assertEquals("Retorno", editada.getMotivo());
        }

        @Test
        void reagendarParaHorarioOcupadoEBloqueado() {
            Consulta deMaria = agendarRotina(maria, clinica, DEZ_HORAS);
            service.cancelar(deMaria.getId());
            agendarRotina(joao, clinica, DEZ_HORAS);

            assertThrows(AtendimentoIndisponivelException.class,
                    () -> service.reagendar(deMaria.getId(), new ReagendamentoRequest(DIA, DEZ_HORAS)));
            assertEquals(SituacaoConsulta.CANCELADA, service.buscarPorId(deMaria.getId()).getSituacao());
        }

        @Test
        void naoAgendaNoPassado() {
            // regra de negócio comum (400), e não conflito de agenda (409)
            assertThrows(RegraNegocioException.class, () -> service.agendar(
                    new ConsultaRequest(TipoConsulta.ROTINA, maria.getId(), clinica.getId(),
                            LocalDate.now().minusDays(1), DEZ_HORAS, "Check-up", null)));
        }
    }

    @Nested
    class AtendimentosSimultaneosDoPaciente {

        @Test
        void pacienteComDoisAtendimentosEmHorariosDiferentes() {
            agendarRotina(maria, clinica, DEZ_HORAS);

            assertDoesNotThrow(() -> agendarEspecializada(maria, cardiologista, ONZE_HORAS, "Cardiologia"));
        }

        @Test
        void bloqueiaPacienteNoMesmoHorarioComOutroProfissional() {
            agendarRotina(maria, clinica, DEZ_HORAS);

            AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                    () -> agendarEspecializada(maria, cardiologista, DEZ_HORAS, "Cardiologia"));

            assertTrue(erro.getMessage().contains("O paciente Maria"));
            assertEquals(1, consultaRepository.listarTodas().size());
        }

        @Test
        void pacientesDiferentesNoMesmoHorarioComProfissionaisDiferentes() {
            agendarRotina(maria, clinica, DEZ_HORAS);

            assertDoesNotThrow(() -> agendarEspecializada(joao, cardiologista, DEZ_HORAS, "Cardiologia"));
        }

        @Test
        void reagendarParaHorarioEmQueOPacienteJaEstaOcupadoEBloqueado() {
            agendarRotina(maria, clinica, DEZ_HORAS);
            Consulta cardiologia = agendarEspecializada(maria, cardiologista, ONZE_HORAS, "Cardiologia");

            assertThrows(AtendimentoIndisponivelException.class,
                    () -> service.reagendar(cardiologia.getId(), new ReagendamentoRequest(DIA, DEZ_HORAS)));
        }
    }

    @Nested
    class CompatibilidadeDeEspecialidade {

        @Test
        void agendaComEspecialistaDaMesmaEspecialidade() {
            Consulta consulta = agendarEspecializada(maria, cardiologista, DEZ_HORAS, "cardiologia");

            assertEquals(TipoConsulta.ESPECIALIZADA, consulta.getTipo());
        }

        @Test
        void bloqueiaEspecialistaDeOutraEspecialidade() {
            ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                    () -> agendarEspecializada(maria, ortopedista, DEZ_HORAS, "Cardiologia"));

            assertTrue(erro.getMessage().contains("Carla"));
            assertTrue(consultaRepository.listarTodas().isEmpty());
        }

        @Test
        void bloqueiaProfissionalSemEspecialidade() {
            assertThrows(ProfissionalIncompativelException.class,
                    () -> agendarEspecializada(maria, clinica, DEZ_HORAS, "Cardiologia"));
        }

        @Test
        void bloqueiaTrocaParaProfissionalIncompativelAoEditar() {
            Consulta consulta = agendarEspecializada(maria, cardiologista, DEZ_HORAS, "Cardiologia");

            assertThrows(ProfissionalIncompativelException.class, () -> service.atualizar(consulta.getId(),
                    new ConsultaUpdateRequest(ortopedista.getId(), DIA, DEZ_HORAS, "Retorno")));

            assertEquals(cardiologista.getId(), service.buscarPorId(consulta.getId()).getProfissional().getId());
        }

        @Test
        void metodoDeCompatibilidadeDoProfissional() {
            assertTrue(cardiologista.atendeEspecialidade("CARDIOLOGIA"));
            assertFalse(cardiologista.atendeEspecialidade("Ortopedia"));
            assertFalse(cardiologista.atendeEspecialidade(null));
            assertFalse(clinica.atendeEspecialidade("Cardiologia"));
        }
    }

    @Nested
    class FiltrosComPredicate {

        @BeforeEach
        void agendarVarias() {
            agendarRotina(maria, clinica, ONZE_HORAS);
            agendarEspecializada(joao, cardiologista, DEZ_HORAS, "Cardiologia");
            Consulta cancelada = agendarRotina(joao, clinica, NOVE_HORAS);
            service.cancelar(cancelada.getId());
        }

        @Test
        void filtraPorProfissionalResponsavel() {
            List<Consulta> daAna = service.listar(FiltrosConsulta.porProfissional(clinica.getId()));

            assertEquals(2, daAna.size());
            assertTrue(daAna.stream().allMatch(c -> c.getProfissional().getId().equals(clinica.getId())));
        }

        @Test
        void filtraPorSituacao() {
            List<Consulta> canceladas = service.listar(FiltrosConsulta.porSituacao(SituacaoConsulta.CANCELADA));

            assertEquals(1, canceladas.size());
            assertEquals(joao.getId(), canceladas.get(0).getPaciente().getId());
        }

        @Test
        void combinaCriteriosSemMetodoNovo() {
            List<Consulta> agendadasDaAna = service.listar(FiltrosConsulta.porProfissional(clinica.getId())
                    .and(FiltrosConsulta.porSituacao(SituacaoConsulta.AGENDADA)));

            assertEquals(1, agendadasDaAna.size());
            assertEquals(maria.getId(), agendadasDaAna.get(0).getPaciente().getId());
        }

        @Test
        void filtroNuloNaoRestringe() {
            assertEquals(3, service.listar(FiltrosConsulta.porProfissional(null)
                    .and(FiltrosConsulta.porSituacao(null))).size());
        }

        @Test
        void ordenaPorDataEHorarioOuPorOutroCriterio() {
            List<Consulta> porHorario = service.listar(FiltrosConsulta.todas());
            assertEquals(NOVE_HORAS, porHorario.get(0).getHorario());
            assertEquals(ONZE_HORAS, porHorario.get(2).getHorario());

            List<Consulta> porPaciente = service.listar(FiltrosConsulta.todas(),
                    Comparator.comparing(c -> c.getPaciente().getNome()));
            assertEquals("João", porPaciente.get(0).getPaciente().getNome());
            assertEquals("Maria", porPaciente.get(2).getPaciente().getNome());
        }
    }
}
