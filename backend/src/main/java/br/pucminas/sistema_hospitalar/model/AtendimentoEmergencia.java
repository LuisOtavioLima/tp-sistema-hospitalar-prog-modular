package br.pucminas.sistema_hospitalar.model;

import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.LocalDate;
import java.time.LocalTime;

// Mapeamento para o banco. Os campos herdados (id, data, horário, paciente...) e a
// estratégia de herança ficam no mapeamento de Atendimento, feito pelo Luís.
@Entity
public class AtendimentoEmergencia extends Atendimento {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrioridadeAtendimento prioridade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoEmergencia situacao = SituacaoEmergencia.AGUARDANDO;

    // construtor vazio exigido pelo JPA
    protected AtendimentoEmergencia() {
    }

    public AtendimentoEmergencia(LocalDate data, LocalTime horario, Paciente paciente, String motivo,
                                 PrioridadeAtendimento prioridade) {
        super(null, data, horario, paciente, null, motivo);
        this.prioridade = prioridade;
    }

    @Override
    public void validarCondicoes() {
        if (getPaciente() == null) {
            throw new RegraNegocioException("O atendimento de emergência exige um paciente");
        }
        if (prioridade == null) {
            throw new RegraNegocioException("O atendimento de emergência exige uma classificação de prioridade");
        }
        if (getProfissional() == null) {
            throw new RegraNegocioException("O atendimento de emergência exige um profissional responsável");
        }
    }

    public void iniciar(ProfissionalSaude profissional) {
        if (situacao != SituacaoEmergencia.AGUARDANDO) {
            throw new RegraNegocioException("Somente um atendimento aguardando avaliação pode ser iniciado");
        }
        setProfissional(profissional);
        validarCondicoes();
        situacao = SituacaoEmergencia.INICIADO;
    }

    public void concluir() {
        if (situacao != SituacaoEmergencia.INICIADO) {
            throw new RegraNegocioException("Somente um atendimento iniciado pode ser concluído");
        }
        situacao = SituacaoEmergencia.CONCLUIDO;
    }

    public PrioridadeAtendimento getPrioridade() { return prioridade; }

    public SituacaoEmergencia getSituacao() { return situacao; }
}
