package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.PortoesDoCeu.model.enums.EstagioEmergencia;
import com.example.PortoesDoCeu.model.enums.Prioridade;

class EmergenciaTest {

    private Paciente paciente;
    private Clinico clinico;

    @BeforeEach
    void configurar() {
        paciente = new Paciente("12345678900", "Paciente de teste",
                LocalDate.of(1990, 1, 1), null, null, null, null);
        clinico = new Clinico("CRM1", "Dra. Ana", null, null, null);
    }

    private Emergencia nova(Profissional profissional) {
        return new Emergencia(null, paciente, profissional, null, LocalDateTime.now(), Prioridade.ALTA);
    }

    @Test
    void deveComecarAguardandoAtendimento() {
        assertEquals(EstagioEmergencia.AGUARDANDO, nova(clinico).getEstagio());
    }

    @Test
    void deveSeguirOsEstagiosAteConcluir() {
        Emergencia emergencia = nova(clinico);

        emergencia.iniciarAtendimento();
        assertEquals(EstagioEmergencia.INICIADO, emergencia.getEstagio());

        emergencia.concluirAtendimento();
        assertEquals(EstagioEmergencia.CONCLUIDO, emergencia.getEstagio());
    }

    @Test
    void naoDeveIniciarSemProfissional() {
        assertThrows(IllegalStateException.class, nova(null)::iniciarAtendimento);
    }

    @Test
    void naoDeveConcluirSemIniciar() {
        assertThrows(IllegalStateException.class, nova(clinico)::concluirAtendimento);
    }

    @Test
    void naoDeveReabrirEmergenciaConcluida() {
        Emergencia emergencia = nova(clinico);
        emergencia.iniciarAtendimento();
        emergencia.concluirAtendimento();

        assertThrows(IllegalStateException.class, emergencia::iniciarAtendimento);
    }

    @Test
    void emergenciaConcluidaDeixaDeOcuparAAgenda() {
        Emergencia emergencia = nova(clinico);
        assertTrue(emergencia.ocupaAgenda());

        emergencia.iniciarAtendimento();
        assertTrue(emergencia.ocupaAgenda());

        emergencia.concluirAtendimento();
        assertFalse(emergencia.ocupaAgenda());
    }

    @Test
    void prioridadeEObrigatoria() {
        assertThrows(IllegalArgumentException.class, () -> new Emergencia(
                null, paciente, clinico, null, LocalDateTime.now(), null));
    }
}