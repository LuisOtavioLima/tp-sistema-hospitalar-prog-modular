package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;

interface PacienteJpaRepository extends JpaRepository<Paciente, Long> { }
