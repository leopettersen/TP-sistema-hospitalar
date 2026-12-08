package com.example.PortoesDoCeu.dto.request;

import java.time.LocalDateTime;

import com.example.PortoesDoCeu.model.enums.TipoCirurgia;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProcedimentoRequest(
        @NotBlank String cpfPaciente,
        @NotBlank String registroCirurgiao,
        @NotBlank String descricao,
        @NotNull TipoCirurgia tipoCirurgia,
        @NotNull @FutureOrPresent LocalDateTime dataHoraPrevista,
        @NotNull @Positive Integer salaCirurgica,
        @Positive Integer duracaoMinutos,
        String observacoes,
        String observacoesPreOperatorias,
        String observacoesPosOperatorias) {
}