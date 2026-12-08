package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.AltaRequest;
import br.pucminas.sistema_hospitalar.dto.InternacaoRequest;
import br.pucminas.sistema_hospitalar.dto.QuartoRequest;
import br.pucminas.sistema_hospitalar.exception.QuartoSemVagasException;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Internacao;
import br.pucminas.sistema_hospitalar.model.MedicoClinicoGeral;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.Quarto;
import br.pucminas.sistema_hospitalar.model.SituacaoQuarto;
import br.pucminas.sistema_hospitalar.model.TipoQuarto;
import br.pucminas.sistema_hospitalar.repository.InternacaoRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testa as regras de internação direto no service, com o banco H2 em memória dos testes
// (src/test/resources/application.properties). O @DirtiesContext recria o banco a cada teste.
// Como os objetos vêm do banco, depois de cada operação buscamos o quarto de novo para
// conferir a ocupação gravada, em vez de olhar o objeto antigo.
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class InternacaoServiceTest {

    private static final LocalDate ENTRADA = LocalDate.of(2026, 11, 1);
    private static final LocalDate ALTA_PREVISTA = LocalDate.of(2026, 11, 5);

    @Autowired
    private InternacaoService service;
    @Autowired
    private QuartoService quartoService;
    @Autowired
    private InternacaoRepository internacaoRepository;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private ProfissionalSaudeRepository profissionalRepository;

    private Paciente maria;
    private Paciente joao;
    private ProfissionalSaude ana;

    @BeforeEach
    void preparar() {
        maria = pacienteRepository.salvar(novoPaciente("Maria", "52998224725"));
        joao = pacienteRepository.salvar(novoPaciente("Joao", "11144477735"));

        MedicoClinicoGeral medica = new MedicoClinicoGeral();
        medica.setNome("Ana");
        medica.setRegistroProfissional("CRM-1");
        ana = profissionalRepository.salvar(medica);
    }

    private Paciente novoPaciente(String nome, String cpf) {
        Paciente paciente = new Paciente(null, nome, cpf, "p@email.com", "31988887777", LocalDate.of(1990, 5, 10));
        paciente.setEndereco("Rua A, 10");
        return paciente;
    }

    private Quarto novoQuarto(int numero, int capacidade) {
        return quartoService.criar(new QuartoRequest(numero, 1, capacidade, TipoQuarto.ENFERMARIA));
    }

    // busca o quarto de novo no banco, para ver a ocupação que ficou gravada
    private Quarto recarregar(Quarto quarto) {
        return quartoService.buscarPorId(quarto.getId());
    }

    private InternacaoRequest pedido(Paciente paciente, Quarto quarto, LocalDate entrada) {
        return new InternacaoRequest(paciente.getId(), ana.getId(), quarto.getId(), entrada, entrada.plusDays(4), null);
    }

    @Test
    void internarOcupaUmLeitoDoQuarto() {
        Quarto quarto = novoQuarto(101, 2);

        Internacao internacao = service.criar(pedido(maria, quarto, ENTRADA));

        assertTrue(internacao.isAtiva());
        assertEquals(1, recarregar(quarto).getOcupacaoAtual());
    }

    @Test
    void quartoLotadoLancaQuartoSemVagasENaoSalvaAInternacao() {
        Quarto quarto = novoQuarto(101, 1);
        service.criar(pedido(maria, quarto, ENTRADA));

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class,
                () -> service.criar(pedido(joao, quarto, ENTRADA)));

        assertTrue(erro.getMessage().contains("101"));
        assertEquals(1, internacaoRepository.listarTodos().size());
        assertEquals(1, recarregar(quarto).getOcupacaoAtual());
        assertEquals(SituacaoQuarto.OCUPADO, recarregar(quarto).getSituacao());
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
        assertEquals(0, recarregar(quarto102).getOcupacaoAtual());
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
        assertEquals(SituacaoQuarto.OCUPADO, recarregar(quarto).getSituacao());

        service.registrarAlta(internacao.getId(), new AltaRequest(ALTA_PREVISTA, "Recuperada"));

        assertEquals(0, recarregar(quarto).getOcupacaoAtual());
        assertEquals(SituacaoQuarto.DISPONIVEL, recarregar(quarto).getSituacao());
        // a alta também fica registrada no histórico do paciente, no banco
        Paciente mariaNoBanco = pacienteRepository.buscarPorId(maria.getId()).orElseThrow();
        assertTrue(mariaNoBanco.getHistoricoMedico().get(0).contains("quarto 101"));
    }

    @Test
    void altaAnteriorAEntradaNaoLiberaAVaga() {
        Quarto quarto = novoQuarto(101, 1);
        Internacao internacao = service.criar(pedido(maria, quarto, ENTRADA));

        assertThrows(RegraNegocioException.class,
                () -> service.registrarAlta(internacao.getId(), new AltaRequest(ENTRADA.minusDays(1), null)));

        assertTrue(service.buscarPorId(internacao.getId()).isAtiva());
        assertEquals(1, recarregar(quarto).getOcupacaoAtual());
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
