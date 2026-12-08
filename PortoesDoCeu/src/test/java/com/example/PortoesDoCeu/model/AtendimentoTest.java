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

        consulta.agendarAtendimento();

        assertEquals(Situacao.AGENDADO, consulta.getSituacao());
    }

    @Test
    void naoDeveagendarAtendimentoNoPassado() {
        Rotina consulta = new Rotina(null, paciente, clinico, null, LocalDateTime.now().minusDays(1), "Check-up");

        assertThrows(IllegalStateException.class, consulta::agendarAtendimento);
    }

    @Test
    void naoDeveagendarAtendimentoSemProfissional() {
        Rotina consulta = new Rotina(null, paciente, null, null, horario, "Check-up");

        assertThrows(IllegalStateException.class, consulta::agendarAtendimento);
    }

    @Test
    void deveSeguirOFluxoCompletoDaConsulta() {
        Rotina consulta = novaConsulta();

        consulta.agendarAtendimento();
        consulta.confirmarAtendimento();
        assertEquals(Situacao.CONFIRMADO, consulta.getSituacao());

        consulta.comecarAtendimento();
        assertEquals(Situacao.EM_ANDAMENTO, consulta.getSituacao());

        consulta.concluirAtendimento();
        assertEquals(Situacao.CONCLUIDO, consulta.getSituacao());
    }

    @Test
    void devePermitircancelarAtendimentoAgendadaOuConfirmada() {
        Rotina agendada = novaConsulta();
        agendada.agendarAtendimento();
        agendada.cancelarAtendimento();
        assertEquals(Situacao.CANCELADO, agendada.getSituacao());

        Rotina confirmada = novaConsulta();
        confirmada.agendarAtendimento();
        confirmada.confirmarAtendimento();
        confirmada.cancelarAtendimento();
        assertEquals(Situacao.CANCELADO, confirmada.getSituacao());
    }

    @Test
    void devePermitirRegistrarNaoComparecimentoSomenteDeConsultaConfirmada() {
        Rotina agendada = novaConsulta();
        agendada.agendarAtendimento();
        assertThrows(IllegalStateException.class, agendada::desistiuAtendimento);

        agendada.confirmarAtendimento();
        agendada.desistiuAtendimento();
        assertEquals(Situacao.NAO_COMPARECEU, agendada.getSituacao());
    }

    @Test
    void naoDevePularEtapasDoFluxo() {
        Rotina consulta = novaConsulta();
        consulta.agendarAtendimento();

        assertThrows(IllegalStateException.class, consulta::comecarAtendimento);
        assertThrows(IllegalStateException.class, consulta::concluirAtendimento);
    }

    @Test
    void naoDeveAlterarConsultaEmSituacaoFinal() {
        Rotina consulta = novaConsulta();
        consulta.agendarAtendimento();
        consulta.cancelarAtendimento();

        assertThrows(IllegalStateException.class, consulta::confirmarAtendimento);
        assertThrows(IllegalStateException.class, consulta::cancelarAtendimento);
    }

    @Test
    void somenteSituacoesAtivasOcupamAAgenda() {
        Rotina semSituacao = novaConsulta();
        assertFalse(semSituacao.ocupaAgenda());

        Rotina consulta = novaConsulta();
        consulta.agendarAtendimento();
        assertTrue(consulta.ocupaAgenda());

        consulta.confirmarAtendimento();
        assertTrue(consulta.ocupaAgenda());

        consulta.comecarAtendimento();
        assertTrue(consulta.ocupaAgenda());

        consulta.concluirAtendimento();
        assertFalse(consulta.ocupaAgenda());
    }

    @Test
    void consultaCanceladaOuComFaltaNaoOcupaAAgenda() {
        Rotina cancelada = novaConsulta();
        cancelada.agendarAtendimento();
        cancelada.cancelarAtendimento();
        assertFalse(cancelada.ocupaAgenda());

        Rotina faltou = novaConsulta();
        faltou.agendarAtendimento();
        faltou.confirmarAtendimento();
        faltou.desistiuAtendimento();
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