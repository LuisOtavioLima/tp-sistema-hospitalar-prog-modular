package br.pucminas.sistema_hospitalar.repository;

import br.pucminas.sistema_hospitalar.model.Internacao;
import org.springframework.data.jpa.repository.JpaRepository;

interface InternacaoJpaRepository extends JpaRepository<Internacao, Long> { }
