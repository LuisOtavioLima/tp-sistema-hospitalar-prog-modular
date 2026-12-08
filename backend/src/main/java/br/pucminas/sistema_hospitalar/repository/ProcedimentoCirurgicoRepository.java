package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.ProcedimentoCirurgico;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ProcedimentoCirurgicoRepository {
    private final ProcedimentoJpaRepository jpa;
    public ProcedimentoCirurgicoRepository(ProcedimentoJpaRepository jpa) { this.jpa = jpa; }
    public ProcedimentoCirurgico salvar(ProcedimentoCirurgico item) { return jpa.save(item); }
    public List<ProcedimentoCirurgico> listarTodos() { return jpa.findAll(); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
    public List<ProcedimentoCirurgico> buscarPorCirurgiaoId(Long id) { return jpa.findByCirurgiaoId(id); }
}
