package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.AtendimentoEmergencia;
import org.springframework.data.jpa.repository.JpaRepository;

interface EmergenciaJpaRepository extends JpaRepository<AtendimentoEmergencia, Long> { }
