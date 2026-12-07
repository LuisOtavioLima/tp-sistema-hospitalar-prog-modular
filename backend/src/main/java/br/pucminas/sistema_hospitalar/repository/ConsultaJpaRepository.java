package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Consulta;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConsultaJpaRepository extends JpaRepository<Consulta, Long> { }
