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

    // cadastros antigos (antes da especialidade valer para todos) ficam com o valor padrão
    @Override
    public String getEspecialidade() {
        String especialidade = super.getEspecialidade();
        return especialidade == null || especialidade.isBlank() ? "Clínica geral" : especialidade;
    }

    @Override
    public String getTipo() {
        return "CLINICO_GERAL";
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
