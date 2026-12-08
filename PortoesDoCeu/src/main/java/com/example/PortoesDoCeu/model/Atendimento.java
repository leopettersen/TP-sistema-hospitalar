package com.example.PortoesDoCeu.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import com.example.PortoesDoCeu.model.enums.Situacao;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.ManyToOne;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class Atendimento {

    /** Duração assumida para atendimentos que não informam o próprio período. */
    public static final Duration DURACAO_PADRAO = Duration.ofMinutes(30);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    private Paciente paciente;

    @ManyToOne
    private Profissional profissional;

    private String observacoes;

    private LocalDateTime horario;

    @Enumerated(EnumType.STRING)
    private Situacao situacao;

    public Atendimento() {
    }

    public Atendimento(UUID id, Paciente paciente, Profissional profissional, String observacoes, LocalDateTime horario) {
        this.id = id;
        this.paciente = paciente;
        this.profissional = profissional;
        this.observacoes = observacoes;
        this.horario = horario;
    }

    private void transicionar(Situacao destino) {
        if (situacao == null || !situacao.podeMudarPara(destino)) {
            throw new IllegalStateException("Transicao invalida de " + situacao + " para " + destino);
        }
        this.situacao = destino;
    }

    public void agendarAtendimento() {
        if (getPaciente() == null || getProfissional() == null || getHorario() == null) {
            throw new IllegalStateException("Paciente, profissional e horario sao obrigatorios");
        }
        if (getHorario().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Horario invalido");
        }
        this.situacao = Situacao.AGENDADO;
    }

    public void confirmarAtendimento() {
        transicionar(Situacao.CONFIRMADO);
    }

    public void comecarAtendimento() {
        transicionar(Situacao.EM_ANDAMENTO);
    }

    public void concluirAtendimento() {
        transicionar(Situacao.CONCLUIDO);
    }

    public void cancelarAtendimento() {
        transicionar(Situacao.CANCELADO);
    }

    public void desistiuAtendimento() {
        transicionar(Situacao.NAO_COMPARECEU);
    }

    public boolean ocupaAgenda() {
        return situacao != null
                && situacao != Situacao.CANCELADO
                && situacao != Situacao.NAO_COMPARECEU
                && situacao != Situacao.CONCLUIDO;
    }

    public Duration duracao() {
        return DURACAO_PADRAO;
    }

    /**
     * Intervalo em que o atendimento ocupa profissional e paciente.
     * Começa em {@code horario} e dura {@link #duracao()}.
     */
    public Periodo periodoOcupado() {
        return horario == null ? null : new Periodo(horario, horario.plus(duracao()));
    }

    public UUID getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public Profissional getProfissional() {
        return profissional;
    }

    public void setProfissional(Profissional profissional) {
        this.profissional = profissional;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public LocalDateTime getHorario() {
        return horario;
    }

    public void setHorario(LocalDateTime horario) {
        this.horario = horario;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
        this.situacao = situacao;
    }
}