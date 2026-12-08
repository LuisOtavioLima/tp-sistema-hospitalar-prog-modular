package br.pucminas.sistema_hospitalar.model;

import br.pucminas.sistema_hospitalar.exception.ProfissionalIncompativelException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@DiscriminatorValue("CONSULTA_ESPECIALIZADA")
public class ConsultaEspecializada extends Consulta {

    // sem NOT NULL por causa da tabela única; a obrigatoriedade é checada em validarCondicoes()
    @Column(length = 100)
    private String especialidade;

    // construtor vazio exigido pelo JPA
    protected ConsultaEspecializada() {
    }

    public ConsultaEspecializada(LocalDate data, LocalTime horario, Paciente paciente,
                                 ProfissionalSaude profissional, String motivo, String especialidade) {
        super(data, horario, paciente, profissional, motivo);
        this.especialidade = especialidade;
    }

    @Override
    public void validarCondicoes() {
        if (especialidade == null || especialidade.isBlank()) {
            throw new RegraNegocioException("A consulta especializada exige uma especialidade");
        }
        validarDadosComuns();
    }

    @Override
    protected void validarProfissional(ProfissionalSaude profissional) {
        super.validarProfissional(profissional);
        if (!profissional.atendeEspecialidade(especialidade)) {
            throw new ProfissionalIncompativelException("O profissional " + profissional.getNome()
                    + " não atende a especialidade " + especialidade);
        }
    }

    @Override
    protected String descricao() {
        return super.descricao() + " (" + especialidade + ")";
    }

    @Override
    public TipoConsulta getTipo() {
        return TipoConsulta.ESPECIALIZADA;
    }

    public String getEspecialidade() { return especialidade; }
}
