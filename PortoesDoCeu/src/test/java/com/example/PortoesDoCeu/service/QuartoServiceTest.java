package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.PortoesDoCeu.dto.response.QuartoResponse;
import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;
import com.example.PortoesDoCeu.repository.InternacaoRepository;
import com.example.PortoesDoCeu.repository.QuartoRepository;

@ExtendWith(MockitoExtension.class)
class QuartoServiceTest {

    @Mock
    private QuartoRepository quartos;

    @Mock
    private InternacaoRepository internacoes;

    @Test
    void deveConsultarQuartosComAoMenosUmaVagaDisponivel() {
        Quarto livre = new Quarto(301, 2, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);

        Quarto parcialmenteOcupado = new Quarto(
                302, 2, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);
        parcialmenteOcupado.registrarEntrada();

        Quarto lotado = new Quarto(303, 1, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);
        lotado.registrarEntrada();

        Quarto emLimpeza = new Quarto(304, 2, SituacaoQuarto.EM_LIMPEZA, TipoQuarto.ENFERMARIA);

        when(quartos.findAll()).thenReturn(List.of(livre, parcialmenteOcupado, lotado, emLimpeza));

        QuartoService service = new QuartoService(quartos, internacoes);
        List<QuartoResponse> disponiveis = service.listarDisponiveis(null);

        assertEquals(2, disponiveis.size());
        assertEquals(List.of(301, 302), disponiveis.stream()
                .map(QuartoResponse::numero)
                .sorted()
                .toList());
    }
}
