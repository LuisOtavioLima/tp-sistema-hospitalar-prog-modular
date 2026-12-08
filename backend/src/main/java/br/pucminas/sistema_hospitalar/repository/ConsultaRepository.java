package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Consulta;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class ConsultaRepository {
    private final ConsultaJpaRepository jpa;
    public ConsultaRepository(ConsultaJpaRepository jpa) { this.jpa = jpa; }
    public Consulta salvar(Consulta consulta) { return jpa.save(consulta); }
    public List<Consulta> listarTodas() { return jpa.findAll(); }
    public Optional<Consulta> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
}
