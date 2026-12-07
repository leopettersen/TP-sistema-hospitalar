package com.example.PortoesDoCeu.dto.response;

import java.util.List;

public record PacienteAtendimentosResponse(
        List<AtendimentoResponse> atendimentos,
        List<ProcedimentoResponse> procedimentos,
        List<InternacaoResponse> internacoes) {
}
