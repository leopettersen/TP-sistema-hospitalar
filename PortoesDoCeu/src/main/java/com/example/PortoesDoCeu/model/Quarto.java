package com.example.PortoesDoCeu.model;

import com.example.PortoesDoCeu.exception.QuartoSemVagasException;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

@Entity
public class Quarto {

    @Id
    private int numero;

    @Column(name = "capacidade_maxima", nullable = false)
    private int capacidadeMaxima;

    @Column(name = "ocupacao_atual", nullable = false)
    private int ocupacaoAtual;

    private Integer andar;

    /*
     * Este campo guarda apenas situações administrativas do quarto
     * (limpeza/manutenção). LIVRE e OCUPADO são calculados pela ocupação.
     * O nome da coluna é mantido para preservar o esquema já utilizado.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "situacao")
    private SituacaoQuarto situacaoOperacional;

    @Enumerated(EnumType.STRING)
    private TipoQuarto tipoQuarto;

    /*
     * Coluna legada "situacao_atual" (NOT NULL, sem valor padrão) presente no
     * esquema do banco. Mantida em sincronia com a situação efetiva do quarto
     * para que INSERT/UPDATE não falhem com erro 1364.
     */
    @Column(name = "situacao_atual", length = 20)
    private String situacaoAtual;

    @PrePersist
    @PreUpdate
    private void sincronizarSituacaoAtual() {
        this.situacaoAtual = getSituacao().name();
    }

    protected Quarto() {
        this.situacaoOperacional = SituacaoQuarto.LIVRE;
    }

    public Quarto(int numero, int capacidadeMaxima, SituacaoQuarto situacao, TipoQuarto tipoQuarto) {
        this(numero, capacidadeMaxima, situacao, tipoQuarto, null);
    }

    public Quarto(int numero, int capacidadeMaxima, SituacaoQuarto situacao, TipoQuarto tipoQuarto,
            Integer andar) {
        validarNumero(numero);
        validarCapacidade(capacidadeMaxima);

        if (situacao == null) {
            throw new IllegalArgumentException("A situação do quarto é obrigatória.");
        }
        if (situacao == SituacaoQuarto.OCUPADO) {
            throw new IllegalArgumentException(
                    "A situação OCUPADO é definida automaticamente pela ocupação atual.");
        }
        if (tipoQuarto == null) {
            throw new IllegalArgumentException("O tipo do quarto é obrigatório.");
        }
        validarAndar(andar);

        this.numero = numero;
        this.capacidadeMaxima = capacidadeMaxima;
        this.ocupacaoAtual = 0;
        this.situacaoOperacional = situacao;
        this.tipoQuarto = tipoQuarto;
        this.andar = andar;
    }

    public int getNumero() {
        return numero;
    }

    public int getCapacidadeMaxima() {
        return capacidadeMaxima;
    }

    public void setCapacidadeMaxima(int capacidadeMaxima) {
        validarCapacidade(capacidadeMaxima);
        if (capacidadeMaxima < ocupacaoAtual) {
            throw new IllegalArgumentException(
                    "A capacidade não pode ser menor que a ocupação atual do quarto.");
        }
        this.capacidadeMaxima = capacidadeMaxima;
    }

    public int getOcupacaoAtual() {
        return ocupacaoAtual;
    }

    public long getLeitosDisponiveis() {
        return capacidadeMaxima - ocupacaoAtual;
    }

    public Integer getAndar() {
        return andar;
    }

    public void setAndar(Integer andar) {
        validarAndar(andar);
        this.andar = andar;
    }

    /**
     * Retorna a situação efetiva do quarto. A ocupação determina se ele está
     * LIVRE ou OCUPADO; limpeza e manutenção são estados administrativos.
     */
    public SituacaoQuarto getSituacao() {
        if (situacaoOperacional == SituacaoQuarto.EM_LIMPEZA
                || situacaoOperacional == SituacaoQuarto.MANUTENCAO) {
            return situacaoOperacional;
        }
        return ocupacaoAtual > 0 ? SituacaoQuarto.OCUPADO : SituacaoQuarto.LIVRE;
    }

    /**
     * Altera somente a situação administrativa. A situação OCUPADO não pode
     * ser atribuída manualmente, pois é derivada de ocupacaoAtual.
     */
    public void setSituacao(SituacaoQuarto situacao) {
        if (situacao == null) {
            throw new IllegalArgumentException("A situação do quarto é obrigatória.");
        }

        switch (situacao) {
            case OCUPADO -> {
                if (ocupacaoAtual == 0) {
                    throw new IllegalArgumentException(
                            "Um quarto sem pacientes não pode ser marcado como OCUPADO.");
                }
                situacaoOperacional = SituacaoQuarto.LIVRE;
            }
            case LIVRE -> {
                if (ocupacaoAtual > 0) {
                    throw new IllegalArgumentException(
                            "Um quarto com pacientes internados não pode ser marcado como LIVRE.");
                }
                situacaoOperacional = SituacaoQuarto.LIVRE;
            }
            case EM_LIMPEZA, MANUTENCAO -> {
                if (ocupacaoAtual > 0) {
                    throw new IllegalStateException(
                            "Não é possível bloquear um quarto que possui pacientes internados.");
                }
                situacaoOperacional = situacao;
            }
        }
    }

    public TipoQuarto getTipoQuarto() {
        return tipoQuarto;
    }

    public void setTipoQuarto(TipoQuarto tipoQuarto) {
        if (tipoQuarto == null) {
            throw new IllegalArgumentException("O tipo do quarto é obrigatório.");
        }
        this.tipoQuarto = tipoQuarto;
    }

    /** Retorna true quando existe pelo menos um leito que pode ser ocupado. */
    public boolean temVaga() {
        return (situacaoOperacional == SituacaoQuarto.LIVRE
                || situacaoOperacional == SituacaoQuarto.OCUPADO)
                && ocupacaoAtual < capacidadeMaxima;
    }

    public boolean estaDisponivel() {
        return temVaga();
    }

    /** Registra a entrada de um paciente sem permitir ultrapassar a capacidade. */
    public void registrarEntrada() {
        if (!temVaga()) {
            throw new QuartoSemVagasException(
                    "O quarto " + numero + " não possui leitos disponíveis para internação.");
        }
        if (ocupacaoAtual >= capacidadeMaxima) {
            throw new QuartoSemVagasException(
                    "A capacidade máxima do quarto " + numero + " foi atingida.");
        }
        ocupacaoAtual++;
    }

    /** Alias mantido para compatibilidade com chamadas anteriores do projeto. */
    public void ocuparQuarto() {
        registrarEntrada();
    }

    /** Registra a saída de um paciente e inicia a limpeza quando o quarto esvazia. */
    public void registrarSaida() {
        if (ocupacaoAtual <= 0) {
            throw new IllegalStateException("Não há pacientes ocupando o quarto " + numero + ".");
        }

        ocupacaoAtual--;
        if (ocupacaoAtual == 0) {
            situacaoOperacional = SituacaoQuarto.EM_LIMPEZA;
        }
    }

    /** Alias mantido para compatibilidade com chamadas anteriores do projeto. */
    public void liberarQuarto() {
        registrarSaida();
    }

    public void terminarLimpeza() {
        if (situacaoOperacional != SituacaoQuarto.EM_LIMPEZA) {
            throw new IllegalStateException(
                    "Só é possível concluir a limpeza de um quarto em limpeza.");
        }
        if (ocupacaoAtual != 0) {
            throw new IllegalStateException(
                    "Não é possível concluir a limpeza enquanto houver pacientes no quarto.");
        }
        situacaoOperacional = SituacaoQuarto.LIVRE;
    }

    public void iniciarManutencao() {
        if (ocupacaoAtual > 0 || situacaoOperacional != SituacaoQuarto.LIVRE) {
            throw new IllegalStateException(
                    "Só é possível iniciar manutenção em um quarto livre e desocupado.");
        }
        situacaoOperacional = SituacaoQuarto.MANUTENCAO;
    }

    public void terminarManutencao() {
        if (situacaoOperacional != SituacaoQuarto.MANUTENCAO) {
            throw new IllegalStateException(
                    "Só é possível concluir a manutenção de um quarto em manutenção.");
        }
        situacaoOperacional = SituacaoQuarto.LIVRE;
    }

    private static void validarNumero(int numero) {
        if (numero <= 0) {
            throw new IllegalArgumentException("O número do quarto deve ser positivo.");
        }
    }

    private static void validarCapacidade(int capacidadeMaxima) {
        if (capacidadeMaxima <= 0) {
            throw new IllegalArgumentException("A capacidade máxima deve ser positiva.");
        }
    }

    private static void validarAndar(Integer andar) {
        if (andar != null && andar < 0) {
            throw new IllegalArgumentException("O andar não pode ser negativo.");
        }
    }
}
