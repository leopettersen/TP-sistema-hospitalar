package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class PeriodoTest {

    private final LocalDateTime base = LocalDateTime.of(2027, 1, 10, 8, 0);
    private final Periodo reservado = new Periodo(base, base.plusHours(2));

    @Test
    void detectaSobreposicao() {
        assertTrue(reservado.sobrepoe(new Periodo(base.plusHours(1), base.plusHours(3))));
    }

    @Test
    void permiteHorariosEmSequencia() {
        assertFalse(reservado.sobrepoe(new Periodo(base.plusHours(2), base.plusHours(3))));
    }

    @Test
    void rejeitaFimAntesDoInicio() {
        assertThrows(IllegalArgumentException.class,
                () -> new Periodo(base, base.minusHours(1)));
    }
}