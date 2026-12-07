package com.example.PortoesDoCeu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

@Entity
public class SalaCirurgica {

    @Id
    private int numero;

    private int andar;

    @OneToMany(mappedBy = "sala", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReservaCirurgica> reservas = new ArrayList<>();

    protected SalaCirurgica() {
    }

    public SalaCirurgica(int numero, int andar) {
        if (numero <= 0) {
            throw new IllegalArgumentException("O número da sala deve ser positivo.");
        }

        if (andar < 0) {
            throw new IllegalArgumentException("O andar não pode ser negativo.");
        }

        this.numero = numero;
        this.andar = andar;
    }

    public void reservar(Periodo periodo) {
        if (periodo == null) {
            throw new IllegalArgumentException("O período é obrigatório.");
        }

        if (!estaLivre(periodo)) {
            throw new IllegalStateException("A sala já está reservada nesse período.");
        }

        reservas.add(new ReservaCirurgica(this, periodo));
    }

    public boolean estaLivre(Periodo periodo) {
        if (periodo == null) {
            throw new IllegalArgumentException("O período é obrigatório.");
        }

        return reservas.stream()
                .noneMatch(reserva -> reserva.getPeriodo().sobrepoe(periodo));
    }

    public void cancelarReserva(ReservaCirurgica reserva) {
        reservas.remove(reserva);
    }

    public int getNumero() {
        return numero;
    }

    public int getAndar() {
        return andar;
    }

    public List<ReservaCirurgica> getReservas() {
        return Collections.unmodifiableList(reservas);
    }
}