package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.PortoesDoCeu.model.enums.Situacao;

class AtendimentoTest {

    private Paciente paciente;
    private Clinico clinico;
    private LocalDateTime horario;

    @BeforeEach
    void configurar() {
        paciente = new Paciente("12345678900", "Paciente de teste",
                LocalDate.of(1990, 1, 1), null, null, null, null);
        clinico = new Clinico("CRM1", "Dra. Ana", null, null, null);
        horario = LocalDateTime.now().plusDays(1);
    }

    private Rotina novaConsulta() {
        return new Rotina(null, paciente, clinico, null, horario, "Check-up");
    }

    @Test
    void agendarDeveColocarConsultaNaSituacaoAgendado() {
        Rotina consulta = novaConsulta();

        consulta.agendarConsulta();

        assertEquals(Situacao.AGENDADO, consulta.getSituacao());
    }

    @Test
    void naoDeveAgendarConsultaNoPassado() {
        Rotina consulta = new Rotina(null, paciente, clinico, null, LocalDateTime.now().minusDays(1), "Check-up");

        assertThrows(IllegalStateException.class, consulta::agendarConsulta);
    }

    @Test
    void naoDeveAgendarConsultaSemProfissional() {
        Rotina consulta = new Rotina(null, paciente, null, null, horario, "Check-up");

        assertThrows(IllegalStateException.class, consulta::agendarConsulta);
    }

    @Test
    void deveSeguirOFluxoCompletoDaConsulta() {
        Rotina consulta = novaConsulta();

        consulta.agendarConsulta();
        consulta.confirmarConsulta();
        assertEquals(Situacao.CONFIRMADO, consulta.getSituacao());

        consulta.comecarConsulta();
        assertEquals(Situacao.EM_ANDAMENTO, consulta.getSituacao());

        consulta.concluirConsulta();
        assertEquals(Situacao.CONCLUIDO, consulta.getSituacao());
    }

    @Test
    void devePermitirCancelarConsultaAgendadaOuConfirmada() {
        Rotina agendada = novaConsulta();
        agendada.agendarConsulta();
        agendada.cancelarConsulta();
        assertEquals(Situacao.CANCELADO, agendada.getSituacao());

        Rotina confirmada = novaConsulta();
        confirmada.agendarConsulta();
        confirmada.confirmarConsulta();
        confirmada.cancelarConsulta();
        assertEquals(Situacao.CANCELADO, confirmada.getSituacao());
    }

    @Test
    void devePermitirRegistrarNaoComparecimentoSomenteDeConsultaConfirmada() {
        Rotina agendada = novaConsulta();
        agendada.agendarConsulta();
        assertThrows(IllegalStateException.class, agendada::desistiuConsulta);

        agendada.confirmarConsulta();
        agendada.desistiuConsulta();
        assertEquals(Situacao.NAO_COMPARECEU, agendada.getSituacao());
    }

    @Test
    void naoDevePularEtapasDoFluxo() {
        Rotina consulta = novaConsulta();
        consulta.agendarConsulta();

        assertThrows(IllegalStateException.class, consulta::comecarConsulta);
        assertThrows(IllegalStateException.class, consulta::concluirConsulta);
    }

    @Test
    void naoDeveAlterarConsultaEmSituacaoFinal() {
        Rotina consulta = novaConsulta();
        consulta.agendarConsulta();
        consulta.cancelarConsulta();

        assertThrows(IllegalStateException.class, consulta::confirmarConsulta);
        assertThrows(IllegalStateException.class, consulta::cancelarConsulta);
    }

    @Test
    void somenteSituacoesAtivasOcupamAAgenda() {
        Rotina semSituacao = novaConsulta();
        assertFalse(semSituacao.ocupaAgenda());

        Rotina consulta = novaConsulta();
        consulta.agendarConsulta();
        assertTrue(consulta.ocupaAgenda());

        consulta.confirmarConsulta();
        assertTrue(consulta.ocupaAgenda());

        consulta.comecarConsulta();
        assertTrue(consulta.ocupaAgenda());

        consulta.concluirConsulta();
        assertFalse(consulta.ocupaAgenda());
    }

    @Test
    void consultaCanceladaOuComFaltaNaoOcupaAAgenda() {
        Rotina cancelada = novaConsulta();
        cancelada.agendarConsulta();
        cancelada.cancelarConsulta();
        assertFalse(cancelada.ocupaAgenda());

        Rotina faltou = novaConsulta();
        faltou.agendarConsulta();
        faltou.confirmarConsulta();
        faltou.desistiuConsulta();
        assertFalse(faltou.ocupaAgenda());
    }

    @Test
    void periodoOcupadoUsaADuracaoPadrao() {
        Periodo periodo = novaConsulta().periodoOcupado();

        assertEquals(horario, periodo.inicio());
        assertEquals(horario.plus(Atendimento.DURACAO_PADRAO), periodo.fim());
        assertEquals(Duration.ofMinutes(30), Atendimento.DURACAO_PADRAO);
    }
}