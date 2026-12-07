
package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;

class ProcedimentoCirurgicoTest {

    private Paciente paciente;
    private Cirurgiao cirurgiao;
    private SalaCirurgica sala;
    private Periodo periodo;

    @BeforeEach
    void configurar() {
        paciente = new Paciente(
                "12345678900",
                "João Silva",
                LocalDate.of(1990, 5, 10),
                "31999999999",
                "Belo Horizonte",
                "joao@email.com",
                UUID.randomUUID()
        );

        cirurgiao = new Cirurgiao(
                "CRM123",
                "Dr. Carlos",
                "31988888888",
                "carlos@email.com",
                UUID.randomUUID(),
                TipoCirurgia.CARDIACA
        );

        sala = new SalaCirurgica(1, 2);

        periodo = new Periodo(
                LocalDateTime.of(2026, 12, 10, 10, 0),
                LocalDateTime.of(2026, 12, 10, 12, 0)
        );
    }

    private ProcedimentoCirurgico criarProcedimento() {
        return new ProcedimentoCirurgico(
                UUID.randomUUID(),
                paciente,
                cirurgiao,
                "Procedimento de teste",
                sala,
                periodo,
                TipoCirurgia.CARDIACA
        );
    }

    @Test
    void deveAgendarProcedimento() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        procedimento.agendar();

        assertEquals(StatusProcedimento.AGENDADO, procedimento.getStatus());
        assertEquals(1, sala.getReservas().size());
    }

    @Test
    void naoDeveAgendarComCirurgiaoIncompativel() {
        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(
                UUID.randomUUID(),
                paciente,
                cirurgiao,
                "Teste",
                sala,
                periodo,
                TipoCirurgia.NEUROLOGICA
        );

        assertThrows(
                ProfissionalIncompativelException.class,
                procedimento::agendar
        );

        assertEquals(StatusProcedimento.PENDENTE, procedimento.getStatus());
    }

    @Test
    void naoDeveAgendarQuandoSalaEstiverReservada() {
        sala.reservar(periodo);

        ProcedimentoCirurgico procedimento = criarProcedimento();

        assertThrows(
                IllegalStateException.class,
                procedimento::agendar
        );

        assertEquals(StatusProcedimento.PENDENTE, procedimento.getStatus());
    }

    @Test
    void deveIniciarProcedimentoAgendado() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        procedimento.agendar();
        procedimento.iniciar();

        assertEquals(StatusProcedimento.EM_ANDAMENTO, procedimento.getStatus());
    }

    @Test
    void naoDeveIniciarProcedimentoPendente() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        assertThrows(
                IllegalStateException.class,
                procedimento::iniciar
        );
    }

    @Test
    void deveConcluirProcedimentoIniciado() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        procedimento.agendar();
        procedimento.iniciar();
        procedimento.concluir();

        assertEquals(StatusProcedimento.CONCLUIDO, procedimento.getStatus());
    }

    @Test
    void naoDeveConcluirProcedimentoNaoIniciado() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        assertThrows(
                IllegalStateException.class,
                procedimento::concluir
        );
    }

    @Test
    void deveCancelarProcedimentoELiberarSala() {
        ProcedimentoCirurgico procedimento = criarProcedimento();

        procedimento.agendar();
        procedimento.cancelar();

        assertEquals(StatusProcedimento.CANCELADO, procedimento.getStatus());
        assertEquals(0, sala.getReservas().size());
    }
}
