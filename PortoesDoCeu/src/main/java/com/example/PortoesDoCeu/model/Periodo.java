package com.example.PortoesDoCeu.model;

import java.time.LocalDateTime;
import jakarta.persistence.Embeddable;

@Embeddable
public record Periodo(LocalDateTime inicio, LocalDateTime fim) {

    public Periodo {
        if (inicio == null || fim == null) {
            throw new IllegalArgumentException("Início e fim são obrigatórios.");
        }
        if (!fim.isAfter(inicio)) {
            throw new IllegalArgumentException("O fim deve ser depois do início.");
        }
    }

    public boolean sobrepoe(Periodo outro) {
        return inicio.isBefore(outro.fim) && fim.isAfter(outro.inicio);
    }
}