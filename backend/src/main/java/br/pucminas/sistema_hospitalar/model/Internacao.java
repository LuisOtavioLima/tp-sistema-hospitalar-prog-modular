package br.pucminas.sistema_hospitalar.model;

import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

// Mapeamento para o banco: tabela "internacoes", ligada ao paciente, ao profissional e ao quarto
@Entity
@Table(name = "internacoes")
public class Internacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate dataEntrada;

    @Column(nullable = false)
    private LocalDate dataPrevistaAlta;

    private LocalDate dataEfetivaAlta; // fica vazia (null) enquanto o paciente não tem alta

    @Column(length = 1000)
    private String observacoes;

    @Column(length = 1000)
    private String observacoesAlta;

    // vários registros de internação podem apontar para o mesmo paciente, profissional ou quarto
    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "profissional_id")
    private ProfissionalSaude profissional;

    @ManyToOne(optional = false)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;

    @Column(nullable = false)
    private boolean entradaRegistrada;

    // construtor vazio exigido pelo JPA
    protected Internacao() {
    }

    public Internacao(Paciente paciente, ProfissionalSaude profissional, Quarto quarto,
                      LocalDate dataEntrada, LocalDate dataPrevistaAlta, String observacoes) {
        // toda internação precisa de paciente, profissional, quarto e data de entrada
        if (paciente == null || profissional == null || quarto == null) {
            throw new RegraNegocioException("A internação exige paciente, profissional responsável e quarto");
        }
        if (dataEntrada == null) {
            throw new RegraNegocioException("A internação exige a data de entrada");
        }
        this.paciente = paciente;
        this.profissional = profissional;
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
        atualizar(dataPrevistaAlta, observacoes);
    }

    public void atualizar(LocalDate dataPrevistaAlta, String observacoes) {
        if (dataPrevistaAlta == null) {
            throw new RegraNegocioException("A internação exige a data prevista de alta");
        }
        if (dataPrevistaAlta.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A data prevista de alta não pode ser anterior à data de entrada");
        }
        this.dataPrevistaAlta = dataPrevistaAlta;
        this.observacoes = observacoes;
    }

    public void registrarEntrada() {
        if (entradaRegistrada) {
            throw new RegraNegocioException("A entrada desta internação já foi registrada");
        }
        quarto.adicionarPaciente();
        entradaRegistrada = true;
    }

    public void registrarAlta(LocalDate data, String observacoesAlta) {
        if (!entradaRegistrada) {
            throw new RegraNegocioException("A alta exige que a entrada tenha sido registrada");
        }
        if (dataEfetivaAlta != null) {
            throw new RegraNegocioException("A alta desta internação já foi registrada");
        }
        if (data == null) {
            throw new RegraNegocioException("A alta exige a data efetiva de alta");
        }
        if (data.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A data de alta não pode ser anterior à data de entrada");
        }
        quarto.removerPaciente(); // libera o leito e o quarto recalcula a situação
        this.dataEfetivaAlta = data;
        this.observacoesAlta = observacoesAlta;
    }

    public boolean isAtiva() {
        return entradaRegistrada && dataEfetivaAlta == null;
    }

    // não é gravada no banco: sai das datas, então nunca fica desatualizada
    public SituacaoInternacao getSituacao() {
        if (dataEfetivaAlta != null) {
            return SituacaoInternacao.ENCERRADA;
        }
        return entradaRegistrada ? SituacaoInternacao.ATIVA : SituacaoInternacao.AGUARDANDO_ENTRADA;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getDataEntrada() { return dataEntrada; }

    public LocalDate getDataPrevistaAlta() { return dataPrevistaAlta; }

    public LocalDate getDataEfetivaAlta() { return dataEfetivaAlta; }

    public String getObservacoes() { return observacoes; }

    public String getObservacoesAlta() { return observacoesAlta; }

    public Paciente getPaciente() { return paciente; }

    public ProfissionalSaude getProfissional() { return profissional; }

    public Quarto getQuarto() { return quarto; }
}
