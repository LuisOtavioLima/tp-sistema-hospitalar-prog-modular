package br.pucminas.sistema_hospitalar.model;

import java.util.ArrayList;
import java.util.List;

@jakarta.persistence.Entity
@jakarta.persistence.DiscriminatorValue("CLINICO_GERAL")
public class MedicoClinicoGeral extends ProfissionalSaude {
    @jakarta.persistence.Transient
    private List<String> consultasRealizadas = new ArrayList<>();

    public MedicoClinicoGeral() {
        super();
    }

    public void registrarConsulta(String consulta) {
        this.consultasRealizadas.add(consulta);
    }

    public void encaminharParaEspecialista(Object paciente, String especialidade) {
        // Lógica de encaminhamento para atendimento especializado
    }

    public List<String> getConsultasRealizadas() {
        return consultasRealizadas;
    }
}
