package com.example.PortoesDoCeu.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class ProcedimentoCirurgico extends Atendimento {

    public static final Duration DURACAO_PADRAO_CIRURGIA = Duration.ofHours(2);

    private String descricao;

    @ManyToOne
    @JoinColumn(name = "sala_cirurgica_numero")
    private SalaCirurgica sala;

    @Embedded
    private Periodo periodo;

    @Enumerated(EnumType.STRING)
    private TipoCirurgia tipoCirurgia;

    private String observacoesPreOperatorias;
    private String observacoesPosOperatorias;
    private LocalDateTime dataHoraEfetivaInicio;
    private LocalDateTime dataHoraEfetivaFim;

    @Enumerated(EnumType.STRING)
    private StatusProcedimento status = StatusProcedimento.PENDENTE;

    protected ProcedimentoCirurgico() {
        super();
    }

    public ProcedimentoCirurgico(
            Paciente paciente,
            Cirurgiao cirurgiao,
            String descricao,
            TipoCirurgia tipoCirurgia,
            LocalDateTime dataHoraPrevista) {

        super(null, paciente, cirurgiao, descricao, dataHoraPrevista);

        if (paciente == null || cirurgiao == null
                || tipoCirurgia == null || dataHoraPrevista == null) {
            throw new IllegalArgumentException(
                    "Paciente, cirurgião, tipo e data prevista são obrigatórios.");
        }
        this.descricao = descricao;
        this.tipoCirurgia = tipoCirurgia;
    }

    public ProcedimentoCirurgico(
            UUID id,
            Paciente paciente,
            Cirurgiao cirurgiao,
            String observacoes,
            SalaCirurgica sala,
            Periodo periodo,
            TipoCirurgia tipoCirurgia) {

        super(id, paciente, cirurgiao, observacoes,
                periodo != null ? periodo.inicio() : null);

        if (paciente == null || cirurgiao == null
                || sala == null || periodo == null || tipoCirurgia == null) {
            throw new IllegalArgumentException(
                    "Paciente, cirurgião, sala, período e tipo são obrigatórios.");
        }
        this.sala = sala;
        this.periodo = periodo;
        this.tipoCirurgia = tipoCirurgia;
        this.descricao = observacoes;
    }

    public void agendar() {
        if (status != StatusProcedimento.PENDENTE) {
            throw new IllegalStateException(
                    "Somente procedimentos pendentes podem ser agendados.");
        }

        if (sala == null || periodo == null) {
            throw new IllegalStateException(
                    "Sala e período são obrigatórios para agendar.");
        }

        getCirurgiao().verificarHabilitacao(tipoCirurgia);
        sala.reservar(periodo);
        status = StatusProcedimento.AGENDADO;
    }

    public void iniciar() {
        if (status != StatusProcedimento.AGENDADO) {
            throw new IllegalStateException(
                    "Somente procedimentos agendados podem ser iniciados.");
        }

        dataHoraEfetivaInicio = LocalDateTime.now();
        status = StatusProcedimento.EM_ANDAMENTO;
    }

    public void concluir() {
        if (status != StatusProcedimento.EM_ANDAMENTO) {
            throw new IllegalStateException(
                    "Não é possível concluir um procedimento que não foi iniciado.");
        }

        dataHoraEfetivaFim = LocalDateTime.now();
        status = StatusProcedimento.CONCLUIDO;
    }

    public void cancelar() {
        if (status != StatusProcedimento.AGENDADO) {
            throw new IllegalStateException(
                    "Somente procedimentos agendados podem ser cancelados.");
        }

        if (sala != null && periodo != null) {
            sala.getReservas().stream()
                    .filter(r -> r.getPeriodo().equals(periodo))
                    .findFirst()
                    .ifPresent(sala::cancelarReserva);
        }

        status = StatusProcedimento.CANCELADO;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public SalaCirurgica getSala() {
        return sala;
    }

    public Periodo getPeriodo() {
        return periodo;
    }

    public TipoCirurgia getTipoCirurgia() {
        return tipoCirurgia;
    }

    public void setTipoCirurgia(TipoCirurgia tipoCirurgia) {
        if (tipoCirurgia == null) {
            throw new IllegalArgumentException("O tipo de cirurgia é obrigatório.");
        }
        this.tipoCirurgia = tipoCirurgia;
    }

    public String getObservacoesPreOperatorias() {
        return observacoesPreOperatorias;
    }

    public void setObservacoesPreOperatorias(String observacoes) {
        this.observacoesPreOperatorias = observacoes;
    }

    public String getObservacoesPosOperatorias() {
        return observacoesPosOperatorias;
    }

    public void setObservacoesPosOperatorias(String observacoes) {
        this.observacoesPosOperatorias = observacoes;
    }

    public Cirurgiao getCirurgiao() {
        return (Cirurgiao) getProfissional();
    }

    public LocalDateTime getDataHoraPrevista() {
        return getHorario();
    }

    public LocalDateTime getDataHoraEfetivaInicio() {
        return dataHoraEfetivaInicio;
    }

    public LocalDateTime getDataHoraEfetivaFim() {
        return dataHoraEfetivaFim;
    }

    public StatusProcedimento getStatus() {
        return status;
    }

    @Override
    public boolean ocupaAgenda() {
        return status == StatusProcedimento.AGENDADO
                || status == StatusProcedimento.EM_ANDAMENTO;
    }

    @Override
    public Duration duracao() {
        return periodo != null
                ? Duration.between(periodo.inicio(), periodo.fim())
                : DURACAO_PADRAO_CIRURGIA;
    }
}