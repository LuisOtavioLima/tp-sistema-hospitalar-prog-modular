package br.pucminas.sistema_hospitalar.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@DiscriminatorValue("CONSULTA_ROTINA")
public class ConsultaRotina extends Consulta {

    // construtor vazio exigido pelo JPA
    protected ConsultaRotina() {
    }

    public ConsultaRotina(LocalDate data, LocalTime horario, Paciente paciente,
                          ProfissionalSaude profissional, String motivo) {
        super(data, horario, paciente, profissional, motivo);
    }

    @Override
    public void validarCondicoes() {
        validarDadosComuns();
    }

    @Override
    public TipoConsulta getTipo() {
        return TipoConsulta.ROTINA;
    }
}
