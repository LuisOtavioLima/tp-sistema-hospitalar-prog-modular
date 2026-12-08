package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.QuartoRequest;
import br.pucminas.sistema_hospitalar.exception.RecursoNaoEncontradoException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Quarto;
import br.pucminas.sistema_hospitalar.model.TipoQuarto;
import br.pucminas.sistema_hospitalar.repository.QuartoRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

@Service
public class QuartoService {

    // ordena primeiro pelo andar e, dentro do andar, pelo número do quarto
    private static final Comparator<Quarto> ORDEM_ANDAR_E_NUMERO =
            Comparator.comparingInt(Quarto::getAndar).thenComparingInt(Quarto::getNumeroIdentificacao);

    private final QuartoRepository repository;

    public QuartoService(QuartoRepository repository) {
        this.repository = repository;
    }

    public Quarto criar(QuartoRequest dados) {
        validarNumeroUnico(dados.numeroIdentificacao(), null);
        Quarto quarto = new Quarto(dados.numeroIdentificacao(), dados.andar(), dados.capacidadeMaxima(), dados.tipo());
        return repository.salvar(quarto);
    }

    // Um único método de listagem: cada parâmetro preenchido vira um Predicate
    // e eles são juntados com and(). Assim não precisa de um método por critério.
    public List<Quarto> listar(Boolean disponiveis, Integer andar, TipoQuarto tipo) {
        Predicate<Quarto> filtro = quarto -> true; // começa aceitando todos

        if (disponiveis != null) {
            Predicate<Quarto> temVaga = Quarto::verificarDisponibilidade;
            filtro = filtro.and(disponiveis ? temVaga : temVaga.negate());
        }
        if (andar != null) {
            filtro = filtro.and(quarto -> quarto.getAndar() == andar);
        }
        if (tipo != null) {
            filtro = filtro.and(quarto -> quarto.getTipo() == tipo);
        }

        return repository.listarTodos().stream()
                .filter(filtro)
                .sorted(ORDEM_ANDAR_E_NUMERO)
                .toList();
    }

    public List<Quarto> listarTodos() {
        return listar(null, null, null);
    }

    public List<Quarto> listarDisponiveis() {
        return listar(true, null, null);
    }

    public Quarto buscarPorId(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Quarto não encontrado"));
    }

    public Quarto atualizar(Long id, QuartoRequest dados) {
        Quarto quarto = buscarPorId(id);
        validarNumeroUnico(dados.numeroIdentificacao(), id);
        quarto.atualizarDados(dados.numeroIdentificacao(), dados.andar(), dados.capacidadeMaxima(), dados.tipo());
        return repository.salvar(quarto);
    }

    public void remover(Long id) {
        Quarto quarto = buscarPorId(id);
        if (quarto.getOcupacaoAtual() > 0) {
            throw new RegraNegocioException("Não é possível remover um quarto com pacientes internados");
        }
        repository.remover(id);
    }

    private void validarNumeroUnico(int numero, Long idAtual) {
        boolean repetido = repository.listarTodos().stream()
                .anyMatch(q -> q.getNumeroIdentificacao() == numero && !q.getId().equals(idAtual));
        if (repetido) {
            throw new RegraNegocioException("Já existe um quarto com o número " + numero);
        }
    }
}
