package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.example.PortoesDoCeu.model.Atendimento;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

class IndicadorServiceTest {

    private IndicadorService criarService(AtendimentoRepository repository) {
        return new IndicadorService(
                mock(PacienteService.class),
                mock(ProfissionalService.class),
                mock(AtendimentoService.class),
                mock(InternacaoService.class),
                mock(QuartoService.class),
                mock(ProcedimentoService.class),
                repository
        );
    }

    @Test
    void deveContarAtendimentosPorModalidade() {
        AtendimentoRepository repository = mock(AtendimentoRepository.class);

        Atendimento atendimento1 = mock(Atendimento.class);
        Atendimento atendimento2 = mock(Atendimento.class);
        ProcedimentoCirurgico procedimento = mock(ProcedimentoCirurgico.class);

        when(repository.findAll()).thenReturn(
                List.of(atendimento1, atendimento2, procedimento)
        );

        IndicadorService service = criarService(repository);

        Map<String, Long> resultado =
                service.contarAtendimentosPorModalidade();

        assertEquals(1L, resultado.get("Procedimento Cirurgico"));

        long total = resultado.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        assertEquals(3L, total);
    }

    @Test
    void deveRetornarMapaVazioQuandoNaoExistiremAtendimentos() {
        AtendimentoRepository repository = mock(AtendimentoRepository.class);

        when(repository.findAll()).thenReturn(List.of());

        IndicadorService service = criarService(repository);

        Map<String, Long> resultado =
                service.contarAtendimentosPorModalidade();

        assertTrue(resultado.isEmpty());
    }
}
