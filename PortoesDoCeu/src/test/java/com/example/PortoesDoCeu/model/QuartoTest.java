package com.example.PortoesDoCeu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.example.PortoesDoCeu.exception.QuartoSemVagasException;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;

class QuartoTest {

    @Test
    void deveControlarOcupacaoSemUltrapassarCapacidade() {
        Quarto quarto = new Quarto(101, 2, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);

        quarto.registrarEntrada();
        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
        assertTrue(quarto.temVaga());

        quarto.registrarEntrada();
        assertEquals(2, quarto.getOcupacaoAtual());
        assertFalse(quarto.temVaga());

        assertThrows(QuartoSemVagasException.class, quarto::registrarEntrada);
        assertEquals(2, quarto.getOcupacaoAtual());
    }

    @Test
    void naoDevePermitirCapacidadeMenorQueOcupacaoAtual() {
        Quarto quarto = new Quarto(102, 3, SituacaoQuarto.LIVRE, TipoQuarto.UTI);
        quarto.registrarEntrada();
        quarto.registrarEntrada();

        assertThrows(IllegalArgumentException.class, () -> quarto.setCapacidadeMaxima(1));
        assertEquals(3, quarto.getCapacidadeMaxima());
        assertEquals(2, quarto.getOcupacaoAtual());
    }

    @Test
    void altaDeveLiberarLeitoERegistrarDataEfetiva() {
        Paciente paciente = new Paciente(
                "12345678900",
                "Paciente de teste",
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                null);
        Quarto quarto = new Quarto(103, 1, SituacaoQuarto.LIVRE, TipoQuarto.APARTAMENTO);
        LocalDateTime entrada = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime saida = LocalDateTime.of(2026, 12, 3, 14, 30);
        Internacao internacao = new Internacao(
                paciente,
                null,
                "Observação",
                entrada,
                quarto,
                saida.toLocalDate().plusDays(1));

        internacao.internar();
        assertEquals(1, quarto.getOcupacaoAtual());
        assertFalse(quarto.temVaga());

        internacao.registrarAlta(saida);

        assertEquals(saida, internacao.getDataAltaEfetiva());
        assertFalse(internacao.estaAtiva());
        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.EM_LIMPEZA, quarto.getSituacao());

        quarto.terminarLimpeza();
        assertEquals(SituacaoQuarto.LIVRE, quarto.getSituacao());
        assertTrue(quarto.temVaga());
    }
}
