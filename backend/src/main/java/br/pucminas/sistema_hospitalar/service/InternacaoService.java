package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.AltaRequest;
import br.pucminas.sistema_hospitalar.dto.InternacaoRequest;
import br.pucminas.sistema_hospitalar.dto.InternacaoUpdateRequest;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Internacao;
import br.pucminas.sistema_hospitalar.model.Paciente;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.Quarto;
import br.pucminas.sistema_hospitalar.repository.InternacaoRepository;
import br.pucminas.sistema_hospitalar.repository.PacienteRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import br.pucminas.sistema_hospitalar.repository.QuartoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

@Service
public class InternacaoService {

    private final InternacaoRepository repository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalSaudeRepository profissionalRepository;
    private final QuartoService quartoService;
    private final QuartoRepository quartoRepository;

    public InternacaoService(InternacaoRepository repository, PacienteRepository pacienteRepository,
                             ProfissionalSaudeRepository profissionalRepository, QuartoService quartoService,
                             QuartoRepository quartoRepository) {
        this.repository = repository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.quartoService = quartoService;
        this.quartoRepository = quartoRepository;
    }

    // @Transactional: a ocupação do quarto e a internação são gravadas juntas.
    // Se algo der errado no meio, nada fica salvo pela metade no banco.
    @Transactional
    public Internacao criar(InternacaoRequest dados) {
        Paciente paciente = pacienteRepository.buscarPorId(dados.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado"));
        ProfissionalSaude profissional = profissionalRepository.buscarPorId(dados.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado"));
        Quarto quarto = quartoService.buscarPorId(dados.quartoId());

        validarPacienteSemInternacaoAtiva(paciente);

        Internacao internacao = new Internacao(paciente, profissional, quarto,
                dados.dataEntrada(), dados.dataPrevistaAlta(), dados.observacoes());
        // se o quarto estiver lotado, lança QuartoSemVagasException e nada é salvo
        internacao.registrarEntrada();
        quartoRepository.salvar(quarto); // guarda a nova ocupação do quarto
        return repository.salvar(internacao);
    }

    // o mesmo paciente não pode ter duas internações ao mesmo tempo
    private void validarPacienteSemInternacaoAtiva(Paciente paciente) {
        Predicate<Internacao> ativaDoPaciente = internacao -> internacao.isAtiva()
                && internacao.getPaciente().getId().equals(paciente.getId());

        if (repository.listarTodos().stream().anyMatch(ativaDoPaciente)) {
            throw new RegraNegocioException("O paciente " + paciente.getNome() + " já possui uma internação ativa");
        }
    }

    // Histórico de internações. Os filtros são opcionais e viram Predicates
    // combinados com and(); a ordenação usa um Comparator (mais recente primeiro).
    public List<Internacao> listar(Long pacienteId, Long quartoId, Boolean ativas) {
        Predicate<Internacao> filtro = internacao -> true;

        if (pacienteId != null) {
            filtro = filtro.and(internacao -> internacao.getPaciente().getId().equals(pacienteId));
        }
        if (quartoId != null) {
            filtro = filtro.and(internacao -> internacao.getQuarto().getId().equals(quartoId));
        }
        if (ativas != null) {
            Predicate<Internacao> estaAtiva = Internacao::isAtiva;
            filtro = filtro.and(ativas ? estaAtiva : estaAtiva.negate());
        }

        return repository.listarTodos().stream()
                .filter(filtro)
                .sorted(Comparator.comparing(Internacao::getDataEntrada).reversed()
                        .thenComparing(Internacao::getId, Comparator.reverseOrder()))
                .toList();
    }

    public List<Internacao> listarTodas() {
        return listar(null, null, null);
    }

    public Internacao buscarPorId(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Internação não encontrada"));
    }

    @Transactional
    public Internacao atualizar(Long id, InternacaoUpdateRequest dados) {
        Internacao internacao = buscarPorId(id);
        internacao.atualizar(dados.dataPrevistaAlta(), dados.observacoes());
        return repository.salvar(internacao);
    }

    @Transactional
    public Internacao registrarAlta(Long id, AltaRequest dados) {
        Internacao internacao = buscarPorId(id);
        internacao.registrarAlta(dados.data(), dados.observacoes());
        quartoRepository.salvar(internacao.getQuarto()); // a alta liberou um leito

        Paciente paciente = internacao.getPaciente();
        paciente.adicionarNoHistorico("Internação no quarto " + internacao.getQuarto().getNumeroIdentificacao()
                + " de " + internacao.getDataEntrada() + " a " + internacao.getDataEfetivaAlta());
        pacienteRepository.salvar(paciente); // com o banco, o histórico só fica guardado se salvar
        return repository.salvar(internacao);
    }

    @Transactional
    public void remover(Long id) {
        Internacao internacao = buscarPorId(id);
        // remover uma internação ativa também libera o leito
        if (internacao.isAtiva()) {
            internacao.getQuarto().removerPaciente();
            quartoRepository.salvar(internacao.getQuarto());
        }
        repository.remover(id);
    }
}
