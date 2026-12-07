package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Quarto;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class QuartoRepository {
    private final QuartoJpaRepository jpa;
    public QuartoRepository(QuartoJpaRepository jpa) { this.jpa = jpa; }
    public Quarto salvar(Quarto item) { return jpa.save(item); }
    public List<Quarto> listarTodos() { return jpa.findAll(); }
    public Optional<Quarto> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
}
