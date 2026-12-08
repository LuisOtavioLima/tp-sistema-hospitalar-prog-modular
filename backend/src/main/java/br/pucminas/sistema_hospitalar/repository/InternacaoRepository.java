package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Internacao;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class InternacaoRepository {
    private final InternacaoJpaRepository jpa;
    public InternacaoRepository(InternacaoJpaRepository jpa) { this.jpa = jpa; }
    public Internacao salvar(Internacao item) { return jpa.save(item); }
    public List<Internacao> listarTodos() { return jpa.findAll(); }
    public Optional<Internacao> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
}
