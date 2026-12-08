package br.pucminas.sistema_hospitalar.model;

import br.pucminas.sistema_hospitalar.exception.QuartoSemVagasException;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Mapeamento para o banco: cada quarto vira uma linha da tabela "quartos"
@Entity
@Table(name = "quartos")
public class Quarto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true) // o número não pode repetir no hospital
    private int numeroIdentificacao;

    @Column(nullable = false)
    private int andar;

    @Column(nullable = false)
    private int capacidadeMaxima;

    @Column(nullable = false)
    private int ocupacaoAtual;

    // EnumType.STRING grava o nome ("UTI") em vez da posição no enum
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoQuarto tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoQuarto situacao;

    // o JPA precisa de um construtor sem parâmetros para montar o objeto vindo do banco
    protected Quarto() {
    }

    public Quarto(int numeroIdentificacao, int andar, int capacidadeMaxima, TipoQuarto tipo) {
        atualizarDados(numeroIdentificacao, andar, capacidadeMaxima, tipo);
    }

    public void atualizarDados(int numeroIdentificacao, int andar, int capacidadeMaxima, TipoQuarto tipo) {
        if (capacidadeMaxima < 1) {
            throw new RegraNegocioException("A capacidade máxima deve ser de pelo menos 1 paciente");
        }
        if (capacidadeMaxima < ocupacaoAtual) {
            throw new RegraNegocioException("A capacidade máxima não pode ser menor que a ocupação atual do quarto");
        }
        this.numeroIdentificacao = numeroIdentificacao;
        this.andar = andar;
        this.capacidadeMaxima = capacidadeMaxima;
        this.tipo = tipo;
        atualizarSituacao();
    }

    public boolean verificarDisponibilidade() {
        return ocupacaoAtual < capacidadeMaxima;
    }

    public void adicionarPaciente() {
        // a ocupação nunca pode passar da capacidade máxima
        if (!verificarDisponibilidade()) {
            throw new QuartoSemVagasException(numeroIdentificacao, capacidadeMaxima);
        }
        ocupacaoAtual++;
        atualizarSituacao();
    }

    public void removerPaciente() {
        if (ocupacaoAtual == 0) {
            throw new RegraNegocioException("O quarto " + numeroIdentificacao + " não possui pacientes");
        }
        ocupacaoAtual--;
        atualizarSituacao();
    }

    private void atualizarSituacao() {
        situacao = verificarDisponibilidade() ? SituacaoQuarto.DISPONIVEL : SituacaoQuarto.OCUPADO;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getNumeroIdentificacao() { return numeroIdentificacao; }

    public int getAndar() { return andar; }

    public int getCapacidadeMaxima() { return capacidadeMaxima; }

    public int getOcupacaoAtual() { return ocupacaoAtual; }

    public TipoQuarto getTipo() { return tipo; }

    public SituacaoQuarto getSituacao() { return situacao; }
}
