package com.example.PortoesDoCeu.dto.request;

import java.time.LocalDateTime;

import com.example.PortoesDoCeu.model.enums.TipoCirurgia;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProcedimentoRequest(
        @NotBlank String cpfPaciente,
        @NotBlank String registroCirurgiao,
        @NotBlank String descricao,
        @NotNull TipoCirurgia tipoCirurgia,
        @NotNull @FutureOrPresent LocalDateTime dataHoraPrevista,
        String observacoes,
        String observacoesPreOperatorias,
        String observacoesPosOperatorias) {
}
