package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.AtendimentoEmergencia;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class AtendimentoEmergenciaRepository {
    private final EmergenciaJpaRepository jpa;
    public AtendimentoEmergenciaRepository(EmergenciaJpaRepository jpa) { this.jpa = jpa; }
    public AtendimentoEmergencia salvar(AtendimentoEmergencia item) { return jpa.save(item); }
    public List<AtendimentoEmergencia> listarTodos() { return jpa.findAll(); }
    public Optional<AtendimentoEmergencia> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
}
