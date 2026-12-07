package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.AltaRequest;
import br.pucminas.sistema_hospitalar.dto.InternacaoRequest;
import br.pucminas.sistema_hospitalar.dto.QuartoRequest;
import br.pucminas.sistema_hospitalar.exception.QuartoSemVagasException;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Internacao;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.Quarto;
import br.pucminas.sistema_hospitalar.model.SituacaoQuarto;
import br.pucminas.sistema_hospitalar.model.TipoQuarto;
import br.pucminas.sistema_hospitalar.repository.InternacaoRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import br.pucminas.sistema_hospitalar.repository.QuartoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testa as regras de internação direto no service, sem subir o Spring:
// os repositórios em memória são criados na mão.
class InternacaoServiceTest {

    private static final LocalDate ENTRADA = LocalDate.of(2026, 11, 1);
    private static final LocalDate ALTA_PREVISTA = LocalDate.of(2026, 11, 5);

    private InternacaoRepository internacaoRepository;
    private QuartoService quartoService;
    private InternacaoService service;

    private Paciente maria;
    private Paciente joao;
    private ProfissionalSaude ana;

    @BeforeEach
    void preparar() {
        PacienteRepository pacienteRepository = new PacienteRepository();
        ProfissionalSaudeRepository profissionalRepository = new ProfissionalSaudeRepository();
        QuartoRepository quartoRepository = new QuartoRepository();
        internacaoRepository = new InternacaoRepository();
        quartoService = new QuartoService(quartoRepository);
        service = new InternacaoService(internacaoRepository, pacienteRepository, profissionalRepository,
                quartoService, quartoRepository);

        maria = pacienteRepository.salvar(new Paciente(null, "Maria", "52998224725", "maria@email.com", null, null));
        joao = pacienteRepository.salvar(new Paciente(null, "Joao", "11144477735", "joao@email.com", null, null));
        // ProfissionalSaude é abstrata, então usamos uma classe anônima só para o teste
        ana = profissionalRepository.salvar(new ProfissionalSaude(null, "Ana", "CRM-1", "3199999", "ana@email.com") {
        });
    }

    private Quarto novoQuarto(int numero, int capacidade) {
        return quartoService.criar(new QuartoRequest(numero, 1, capacidade, TipoQuarto.ENFERMARIA));
    }

    private InternacaoRequest pedido(Paciente paciente, Quarto quarto, LocalDate entrada) {
        return new InternacaoRequest(paciente.getId(), ana.getId(), quarto.getId(), entrada, entrada.plusDays(4), null);
    }

    @Test
    void internarOcupaUmLeitoDoQuarto() {
        Quarto quarto = novoQuarto(101, 2);

        Internacao internacao = service.criar(pedido(maria, quarto, ENTRADA));

        assertTrue(internacao.isAtiva());
        assertEquals(1, quartoService.buscarPorId(quarto.getId()).getOcupacaoAtual());
    }

    @Test
    void quartoLotadoLancaQuartoSemVagasENaoSalvaAInternacao() {
        Quarto quarto = novoQuarto(101, 1);
        service.criar(pedido(maria, quarto, ENTRADA));

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class,
                () -> service.criar(pedido(joao, quarto, ENTRADA)));

        assertTrue(erro.getMessage().contains("101"));
        assertEquals(1, internacaoRepository.listarTodos().size());
        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
    }

    @Test
    void pacienteNaoPodeTerDuasInternacoesSimultaneas() {
        Quarto quarto101 = novoQuarto(101, 2);
        Quarto quarto102 = novoQuarto(102, 2);
        service.criar(pedido(maria, quarto101, ENTRADA));

        // mesmo em outro quarto, a segunda internação ativa é bloqueada
        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.criar(pedido(maria, quarto102, ENTRADA.plusDays(1))));

        assertTrue(erro.getMessage().contains("internação ativa"));
        assertEquals(0, quarto102.getOcupacaoAtual());
    }

    @Test
    void depoisDaAltaOPacientePodeSerInternadoDeNovo() {
        Quarto quarto = novoQuarto(101, 1);
        Internacao primeira = service.criar(pedido(maria, quarto, ENTRADA));
        service.registrarAlta(primeira.getId(), new AltaRequest(ALTA_PREVISTA, null));

        Internacao segunda = service.criar(pedido(maria, quarto, ENTRADA.plusDays(10)));

        assertTrue(segunda.isAtiva());
        assertEquals(2, service.listar(maria.getId(), null, null).size());
    }

    @Test
    void altaLiberaAVagaEAtualizaASituacaoDoQuarto() {
        Quarto quarto = novoQuarto(101, 1);
        Internacao internacao = service.criar(pedido(maria, quarto, ENTRADA));
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());

        service.registrarAlta(internacao.getId(), new AltaRequest(ALTA_PREVISTA, "Recuperada"));

        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
        assertTrue(maria.getHistoricoMedico().get(0).contains("quarto 101"));
    }

    @Test
    void altaAnteriorAEntradaNaoLiberaAVaga() {
        Quarto quarto = novoQuarto(101, 1);
        Internacao internacao = service.criar(pedido(maria, quarto, ENTRADA));

        assertThrows(RegraNegocioException.class,
                () -> service.registrarAlta(internacao.getId(), new AltaRequest(ENTRADA.minusDays(1), null)));

        assertTrue(internacao.isAtiva());
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void historicoFiltraPorPacienteEOrdenaDoMaisRecente() {
        Quarto quarto = novoQuarto(101, 3);
        Internacao antiga = service.criar(pedido(maria, quarto, ENTRADA));
        service.registrarAlta(antiga.getId(), new AltaRequest(ALTA_PREVISTA, null));
        service.criar(pedido(maria, quarto, ENTRADA.plusDays(20)));
        service.criar(pedido(joao, quarto, ENTRADA.plusDays(5)));

        List<Internacao> historicoMaria = service.listar(maria.getId(), null, null);

        assertEquals(2, historicoMaria.size());
        assertEquals(ENTRADA.plusDays(20), historicoMaria.get(0).getDataEntrada());
        assertEquals(ENTRADA, historicoMaria.get(1).getDataEntrada());
        assertEquals(2, service.listar(null, quarto.getId(), true).size());
        assertEquals(1, service.listar(null, null, false).size());
    }

    @Test
    void internacaoComQuartoInexistenteLanca404() {
        InternacaoRequest dados = new InternacaoRequest(maria.getId(), ana.getId(), 99L, ENTRADA, ALTA_PREVISTA, null);

        assertThrows(RecursoNaoEncontradoException.class, () -> service.criar(dados));
    }
}
