package br.pucminas.sistema_hospitalar.model;

import java.util.ArrayList;
import java.util.List;

@jakarta.persistence.Entity
@jakarta.persistence.DiscriminatorValue("CIRURGIAO")
public class Cirurgiao extends ProfissionalSaude {
    @jakarta.persistence.Transient
    private List<ProcedimentoCirurgico> procedimentosRealizados = new ArrayList<>();
    private String informacoesAtuacao;

    public Cirurgiao() {
        super();
    }

    // cadastros antigos (antes da especialidade valer para todos) ficam com o valor padrão
    @Override
    public String getEspecialidade() {
        String especialidade = super.getEspecialidade();
        return especialidade == null || especialidade.isBlank() ? "Cirurgia geral" : especialidade;
    }

    @Override
    public String getTipo() {
        return "CIRURGIAO";
    }

    public List<ProcedimentoCirurgico> getProcedimentosRealizados() {
        return procedimentosRealizados;
    }

    public void registrarProcedimento(ProcedimentoCirurgico procedimento) {
        this.procedimentosRealizados.add(procedimento);
    }

    public String getInformacoesAtuacao() {
        return informacoesAtuacao;
    }

    public void setInformacoesAtuacao(String informacoesAtuacao) {
        this.informacoesAtuacao = informacoesAtuacao;
    }
}
