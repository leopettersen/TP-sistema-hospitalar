
package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SalaCirurgicaTest {

    private SalaCirurgica sala;
    private Periodo periodo;

    @BeforeEach
    void configurar() {
        sala = new SalaCirurgica(1, 2);

        periodo = new Periodo(
                LocalDateTime.of(2026, 12, 10, 10, 0),
                LocalDateTime.of(2026, 12, 10, 12, 0)
        );
    }

    @Test
    void deveReservarSala() {
        sala.reservar(periodo);

        assertEquals(1, sala.getReservas().size());
    }

    @Test
    void naoDevePermitirReservasSobrepostas() {
        sala.reservar(periodo);

        assertThrows(
                IllegalStateException.class,
                () -> sala.reservar(periodo)
        );
    }

    @Test
    void devePermitirReservasEmHorariosDiferentes() {
        sala.reservar(periodo);

        Periodo novoPeriodo = new Periodo(
                LocalDateTime.of(2026, 12, 10, 12, 0),
                LocalDateTime.of(2026, 12, 10, 14, 0)
        );

        sala.reservar(novoPeriodo);

        assertEquals(2, sala.getReservas().size());
    }

    @Test
    void deveCancelarReserva() {
        sala.reservar(periodo);

        ReservaCirurgica reserva = sala.getReservas().get(0);

        sala.cancelarReserva(reserva);

        assertEquals(0, sala.getReservas().size());
    }
}
