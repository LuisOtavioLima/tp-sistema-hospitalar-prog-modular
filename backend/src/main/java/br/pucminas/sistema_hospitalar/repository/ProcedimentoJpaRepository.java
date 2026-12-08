package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.ProcedimentoCirurgico;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

interface ProcedimentoJpaRepository extends JpaRepository<ProcedimentoCirurgico, Long> {
    List<ProcedimentoCirurgico> findByCirurgiaoId(Long id);
}
