package com.example.PortoesDoCeu.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class SalaCirurgica {

    @Id
    private int numero;
    private int andar;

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

    public int getNumero() {
        return numero;
    }

    public int getAndar() {
        return andar;
    }
}