package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.ConsultaRequest;
import br.pucminas.sistema_hospitalar.dto.ConsultaUpdateRequest;
import br.pucminas.sistema_hospitalar.dto.ReagendamentoRequest;
import br.pucminas.sistema_hospitalar.exception.AtendimentoIndisponivelException;
import br.pucminas.sistema_hospitalar.exception.ProfissionalIncompativelException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Consulta;
import br.pucminas.sistema_hospitalar.model.EspecialistaDeTeste;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.SituacaoConsulta;
import br.pucminas.sistema_hospitalar.model.TipoConsulta;
import br.pucminas.sistema_hospitalar.repository.ConsultaRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testes das regras de agendamento do ConsultaService, com os repositórios em memória
// e sem subir o Spring. Cada regra tem o cenário de sucesso e o de bloqueio.
class ConsultaServiceTest {

    // sempre no futuro, senão o agendamento é recusado por ser no passado
    private static final LocalDate DIA = LocalDate.now().plusDays(7);
    private static final LocalTime NOVE_HORAS = LocalTime.of(9, 0);
    private static final LocalTime DEZ_HORAS = LocalTime.of(10, 0);
    private static final LocalTime ONZE_HORAS = LocalTime.of(11, 0);

    private ConsultaRepository consultaRepository;
    private ConsultaService service;

    private Paciente maria;
    private Paciente joao;
    private ProfissionalSaude clinica;
    private ProfissionalSaude cardiologista;
    private ProfissionalSaude ortopedista;

    @BeforeEach
    void preparar() {
        consultaRepository = new ConsultaRepository();
        PacienteRepository pacienteRepository = new PacienteRepository();
        ProfissionalSaudeRepository profissionalRepository = new ProfissionalSaudeRepository();
        service = new ConsultaService(consultaRepository, pacienteRepository, profissionalRepository);

        maria = pacienteRepository.salvar(new Paciente(null, "Maria", "52998224725", "maria@email.com", null, null));
        joao = pacienteRepository.salvar(new Paciente(null, "João", "11144477735", "joao@email.com", null, null));
        clinica = profissionalRepository.salvar(
                new ProfissionalSaude(null, "Ana", "CRM-1", "3199999", "ana@email.com") {
                });
        cardiologista = profissionalRepository.salvar(new EspecialistaDeTeste(null, "Bruno", "Cardiologia"));
        ortopedista = profissionalRepository.salvar(new EspecialistaDeTeste(null, "Carla", "Ortopedia"));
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
            RegraNegocioException erro = assertThrows(RegraNegocioException.class, () -> service.agendar(
                    new ConsultaRequest(TipoConsulta.ROTINA, maria.getId(), clinica.getId(),
                            LocalDate.now().minusDays(1), DEZ_HORAS, "Check-up", null)));

            assertFalse(erro instanceof AtendimentoIndisponivelException);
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

            assertSame(cardiologista, service.buscarPorId(consulta.getId()).getProfissional());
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
            assertTrue(daAna.stream().allMatch(c -> c.getProfissional() == clinica));
        }

        @Test
        void filtraPorSituacao() {
            List<Consulta> canceladas = service.listar(FiltrosConsulta.porSituacao(SituacaoConsulta.CANCELADA));

            assertEquals(1, canceladas.size());
            assertEquals(joao, canceladas.get(0).getPaciente());
        }

        @Test
        void combinaCriteriosSemMetodoNovo() {
            List<Consulta> agendadasDaAna = service.listar(FiltrosConsulta.porProfissional(clinica.getId())
                    .and(FiltrosConsulta.porSituacao(SituacaoConsulta.AGENDADA)));

            assertEquals(1, agendadasDaAna.size());
            assertEquals(maria, agendadasDaAna.get(0).getPaciente());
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
