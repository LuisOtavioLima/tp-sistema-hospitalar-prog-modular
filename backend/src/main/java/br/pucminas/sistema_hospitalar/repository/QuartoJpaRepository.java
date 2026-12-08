package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Quarto;
import org.springframework.data.jpa.repository.JpaRepository;

interface QuartoJpaRepository extends JpaRepository<Quarto, Long> { }
