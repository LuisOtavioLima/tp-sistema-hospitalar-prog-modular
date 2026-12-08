package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.ProfissionalRequest;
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
        boolean registroRepetido = profissionalRepository.listarTodos().stream()
                .anyMatch(p -> dados.registroProfissional().equalsIgnoreCase(p.getRegistroProfissional()));
        if (registroRepetido) {
            throw new RegraNegocioException("Já existe um profissional com o registro " + dados.registroProfissional());
        }

        // cria a classe filha certa de acordo com o tipo escolhido na tela
        ProfissionalSaude profissional = switch (dados.tipo()) {
            case CLINICO_GERAL -> new MedicoClinicoGeral();
            case CIRURGIAO -> new Cirurgiao();
            case ESPECIALISTA -> criarEspecialista(dados.especialidade());
        };
        profissional.setNome(dados.nome());
        profissional.setRegistroProfissional(dados.registroProfissional());
        profissional.setTelefone(dados.telefone());
        profissional.setEmail(dados.email());
        return profissionalRepository.salvar(profissional);
    }

    private MedicoEspecialista criarEspecialista(String especialidade) {
        if (especialidade == null || especialidade.isBlank()) {
            throw new RegraNegocioException("O médico especialista exige uma especialidade");
        }
        MedicoEspecialista especialista = new MedicoEspecialista();
        especialista.setEspecialidade(especialidade.trim());
        return especialista;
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