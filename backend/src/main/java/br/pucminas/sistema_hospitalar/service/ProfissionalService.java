package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.ProfissionalRequest;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Cirurgiao;
import br.pucminas.sistema_hospitalar.model.MedicoClinicoGeral;
import br.pucminas.sistema_hospitalar.model.MedicoEspecialista;
import br.pucminas.sistema_hospitalar.model.ProcedimentoCirurgico;
import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.repository.ProcedimentoCirurgicoRepository;
import br.pucminas.sistema_hospitalar.repository.ProfissionalSaudeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProfissionalService {

    private final ProfissionalSaudeRepository profissionalRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;

    public ProfissionalService(ProfissionalSaudeRepository profissionalRepository,
                               ProcedimentoCirurgicoRepository procedimentoRepository) {
        this.profissionalRepository = profissionalRepository;
        this.procedimentoRepository = procedimentoRepository;
    }

    // Adicionado pelo Arthur (Sprint 3): sem cadastro não havia como criar profissionais
    // pela tela, e a internação precisa de um profissional responsável.
    public ProfissionalSaude cadastrar(ProfissionalRequest dados) {
        validarRegistroUnico(dados.registroProfissional(), null);
        // cria a classe filha certa de acordo com o tipo escolhido na tela
        ProfissionalSaude profissional = switch (dados.tipo()) {
            case CLINICO_GERAL -> new MedicoClinicoGeral();
            case CIRURGIAO -> new Cirurgiao();
            case ESPECIALISTA -> new MedicoEspecialista();
        };
        preencher(profissional, dados);
        return profissionalRepository.salvar(profissional);
    }

    // Revisão final: o enunciado pede "gerenciamento de profissionais", então
    // além de listar e cadastrar também dá para buscar, editar e remover.
    public ProfissionalSaude buscarPorId(Long id) {
        return profissionalRepository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado"));
    }

    public ProfissionalSaude atualizar(Long id, ProfissionalRequest dados) {
        ProfissionalSaude profissional = buscarPorId(id);
        // o tipo define a classe do objeto (clínico, especialista ou cirurgião), então não muda
        if (!profissional.getTipo().equals(dados.tipo().name())) {
            throw new RegraNegocioException("Não é possível mudar o tipo de um profissional já cadastrado");
        }
        validarRegistroUnico(dados.registroProfissional(), id);
        preencher(profissional, dados);
        return profissionalRepository.salvar(profissional);
    }

    // se o profissional já tiver consultas ou internações, o banco recusa e a API devolve 409
    public void remover(Long id) {
        buscarPorId(id);
        profissionalRepository.remover(id);
    }

    private void validarRegistroUnico(String registro, Long idIgnorado) {
        boolean registroRepetido = profissionalRepository.listarTodos().stream()
                .filter(p -> !p.getId().equals(idIgnorado))
                .anyMatch(p -> registro.equalsIgnoreCase(p.getRegistroProfissional()));
        if (registroRepetido) {
            throw new RegraNegocioException("Já existe um profissional com o registro " + registro);
        }
    }

    private void preencher(ProfissionalSaude profissional, ProfissionalRequest dados) {
        profissional.setNome(dados.nome());
        profissional.setRegistroProfissional(dados.registroProfissional());
        profissional.setTelefone(dados.telefone());
        profissional.setEmail(dados.email());
        profissional.setEspecialidade(definirEspecialidade(dados));
    }

    // o especialista precisa informar a especialidade; clínico e cirurgião podem informar
    // (ex.: "Cirurgia cardíaca") ou ficam com um valor padrão
    private String definirEspecialidade(ProfissionalRequest dados) {
        String informada = dados.especialidade() == null ? "" : dados.especialidade().trim();
        if (!informada.isEmpty()) {
            return informada;
        }
        return switch (dados.tipo()) {
            case ESPECIALISTA -> throw new RegraNegocioException("O médico especialista exige uma especialidade");
            case CLINICO_GERAL -> "Clínica geral";
            case CIRURGIAO -> "Cirurgia geral";
        };
    }

    public List<ProfissionalSaude> buscarPorEspecialidade(String especialidade) {
        return profissionalRepository.buscarPorEspecialidade(especialidade);
    }

    public List<ProfissionalSaude> listarTodos() {
        return profissionalRepository.listarTodos();
    }

    public List<ProcedimentoCirurgico> buscarProcedimentosPorCirurgiaoId(Long id) {
        return procedimentoRepository.buscarPorCirurgiaoId(id);
    }
}