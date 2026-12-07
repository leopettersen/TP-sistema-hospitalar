package com.example.PortoesDoCeu.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;

public record ProcedimentoResponse(
        UUID id,
        String cpfPaciente,
        String nomePaciente,
        String registroCirurgiao,
        String nomeCirurgiao,
        String descricao,
        TipoCirurgia tipoCirurgia,
        LocalDateTime dataHoraPrevista,
        LocalDateTime dataHoraEfetivaInicio,
        LocalDateTime dataHoraEfetivaFim,
        StatusProcedimento status,
        String observacoes,
        String observacoesPreOperatorias,
        String observacoesPosOperatorias,
        Integer salaCirurgica,
        LocalDateTime dataHoraFimPrevista) {
}