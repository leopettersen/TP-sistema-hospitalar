package com.example.PortoesDoCeu.dto.response;

import java.util.List;
import java.util.Map;

public record IndicadoresResponse(
        long pacientes,
        long profissionais,
        Map<String, Long> profissionaisPorCategoria,
        long atendimentosAgendados,
        Map<String, Long> atendimentosPorStatus,
        Map<String, Long> emergenciasPorEstagio,
        long internacoesAtivas,
        Map<String, Long> quartosPorSituacao,
        long quartosDisponiveis,
        long quartosOcupados,
        long leitosDisponiveis,
        Map<String, Long> procedimentosPorStatus,
        List<AtendimentoResponse> proximosAtendimentos) {
}
