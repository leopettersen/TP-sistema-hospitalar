package com.example.PortoesDoCeu.model;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class ReservaCirurgica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sala_numero")
    private SalaCirurgica sala;

    @Embedded
    private Periodo periodo;

    protected ReservaCirurgica() {
    }

    public ReservaCirurgica(SalaCirurgica sala, Periodo periodo) {
        if (sala == null) {
            throw new IllegalArgumentException("A sala é obrigatória.");
        }

        if (periodo == null) {
            throw new IllegalArgumentException("O período é obrigatório.");
        }

        this.sala = sala;
        this.periodo = periodo;
    }

    public Long getId() {
        return id;
    }

    public SalaCirurgica getSala() {
        return sala;
    }

    public Periodo getPeriodo() {
        return periodo;
    }
}