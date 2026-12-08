package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import br.pucminas.sistema_hospitalar.model.MedicoEspecialista;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.Locale;

@Repository
public class ProfissionalSaudeRepository {
    private final ProfissionalJpaRepository jpa;
    public ProfissionalSaudeRepository(ProfissionalJpaRepository jpa) { this.jpa = jpa; }
    public ProfissionalSaude salvar(ProfissionalSaude item) { return jpa.save(item); }
    public List<ProfissionalSaude> listarTodos() { return jpa.findAll(); }
    public Optional<ProfissionalSaude> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
    public List<ProfissionalSaude> buscarPorEspecialidade(String especialidade) {
        return listarTodos().stream().filter(MedicoEspecialista.class::isInstance)
                .map(MedicoEspecialista.class::cast)
                .filter(p -> p.getEspecialidade() != null && p.getEspecialidade().toLowerCase(Locale.ROOT).equals(especialidade.toLowerCase(Locale.ROOT)))
                .map(ProfissionalSaude.class::cast).toList();
    }
}
