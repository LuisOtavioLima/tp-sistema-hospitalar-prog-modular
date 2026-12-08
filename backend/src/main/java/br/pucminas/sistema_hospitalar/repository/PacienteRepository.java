package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Paciente;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import br.pucminas.sistema_hospitalar.util.OperacoesFuncionais;

@Repository
public class PacienteRepository {
    private final PacienteJpaRepository jpa;
    public PacienteRepository(PacienteJpaRepository jpa) { this.jpa = jpa; }
    public Paciente salvar(Paciente paciente) { return jpa.save(paciente); }
    public List<Paciente> listarTodos() { return jpa.findAll(); }
    public List<Paciente> listar(Predicate<Paciente> criterio) { return OperacoesFuncionais.filtrar(jpa.findAll(), criterio); }
    public Optional<Paciente> buscarPorId(Long id) { return jpa.findById(id); }
    public boolean remover(Long id) {
        if (!jpa.existsById(id)) return false;
        jpa.deleteById(id);
        return true;
    }
}
