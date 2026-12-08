package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.ProfissionalSaude;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProfissionalJpaRepository extends JpaRepository<ProfissionalSaude, Long> { }
