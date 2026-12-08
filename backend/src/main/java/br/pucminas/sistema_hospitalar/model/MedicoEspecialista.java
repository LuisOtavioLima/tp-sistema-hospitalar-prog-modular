package br.pucminas.sistema_hospitalar.model;

@jakarta.persistence.Entity
@jakarta.persistence.DiscriminatorValue("ESPECIALISTA")
public class MedicoEspecialista extends ProfissionalSaude implements PossuiEspecialidade {

    // a especialidade fica em ProfissionalSaude; só o especialista implementa
    // PossuiEspecialidade, então só ele atende consultas especializadas

    public MedicoEspecialista() {
        super();
    }

    @Override
    public String getEspecialidade() {
        return super.getEspecialidade();
    }

    @Override
    public String getTipo() {
        return "ESPECIALISTA";
    }
}
