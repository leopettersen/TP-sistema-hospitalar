package com.example.PortoesDoCeu.model;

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

    @ManyToOne(optional = false)
    @JoinColumn(name = "sala_cirurgica_numero")
    private SalaCirurgica sala;

    @Embedded
    private Periodo periodo;

    @Enumerated(EnumType.STRING)
    private TipoCirurgia tipoCirurgia;

    @Enumerated(EnumType.STRING)
    private StatusProcedimento status = StatusProcedimento.PENDENTE;

    protected ProcedimentoCirurgico() {
    }

    public ProcedimentoCirurgico(
            UUID id,
            Paciente paciente,
            Cirurgiao cirurgiao,
            String observacoes,
            SalaCirurgica sala,
            Periodo periodo,
            TipoCirurgia tipoCirurgia) {

        super(
                id,
                paciente,
                cirurgiao,
                observacoes,
                periodo != null ? periodo.inicio() : null
        );

        if (sala == null) {
            throw new IllegalArgumentException("A sala cirúrgica é obrigatória.");
        }

        if (periodo == null) {
            throw new IllegalArgumentException("O período é obrigatório.");
        }

        if (tipoCirurgia == null) {
            throw new IllegalArgumentException("O tipo de cirurgia é obrigatório.");
        }

        this.sala = sala;
        this.periodo = periodo;
        this.tipoCirurgia = tipoCirurgia;
    }

    public void agendar() {
        if (status != StatusProcedimento.PENDENTE) {
            throw new IllegalStateException(
                    "Somente procedimentos pendentes podem ser agendados."
            );
        }

        if (getPaciente() == null || getProfissional() == null) {
            throw new IllegalStateException(
                    "Paciente e cirurgião são obrigatórios."
            );
        }

        if (!(getProfissional() instanceof Cirurgiao cirurgiao)) {
            throw new IllegalStateException(
                    "O profissional informado não é um cirurgião."
            );
        }

        cirurgiao.verificarHabilitacao(tipoCirurgia);

        sala.reservar(periodo);

        status = StatusProcedimento.AGENDADO;
    }

    public void iniciar() {
        if (status != StatusProcedimento.AGENDADO) {
            throw new IllegalStateException(
                    "Somente procedimentos agendados podem ser iniciados."
            );
        }

        status = StatusProcedimento.EM_ANDAMENTO;
    }

    public void concluir() {
        if (status != StatusProcedimento.EM_ANDAMENTO) {
            throw new IllegalStateException(
                    "Não é possível concluir um procedimento que não foi iniciado."
            );
        }

        status = StatusProcedimento.CONCLUIDO;
    }

    public void cancelar() {
        if (status != StatusProcedimento.AGENDADO) {
            throw new IllegalStateException(
                    "Somente procedimentos agendados podem ser cancelados."
            );
        }

        ReservaCirurgica reserva = sala.getReservas()
                .stream()
                .filter(r -> r.getPeriodo().equals(periodo))
                .findFirst()
                .orElse(null);

        if (reserva != null) {
            sala.cancelarReserva(reserva);
        }

        status = StatusProcedimento.CANCELADO;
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

    public StatusProcedimento getStatus() {
        return status;
    }
}