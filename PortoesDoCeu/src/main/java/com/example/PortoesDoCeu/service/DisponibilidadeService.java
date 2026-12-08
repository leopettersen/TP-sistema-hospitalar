package com.example.PortoesDoCeu.service;

import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.model.Atendimento;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Periodo;
import com.example.PortoesDoCeu.model.Profissional;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

@Service
public class DisponibilidadeService {
    private static final Duration MARGEM_BUSCA = Duration.ofHours(24);

    private final AtendimentoRepository atendimentos;

    public DisponibilidadeService(AtendimentoRepository atendimentos) {
        this.atendimentos = atendimentos;
    }

    public void validar(Paciente paciente, Profissional profissional, LocalDateTime horario) {
        if (horario == null) {
            return;
        }

        validar(paciente, profissional,
                new Periodo(horario, horario.plus(Atendimento.DURACAO_PADRAO)));
    }

    public void validar(Paciente paciente, Profissional profissional, Periodo periodo) {
        validarPaciente(paciente, periodo);
        validarProfissional(profissional, periodo);
    }

    public void validarPaciente(Paciente paciente, Periodo periodo) {
        if (paciente == null || periodo == null) {
            return;
        }

        boolean conflito = atendimentos
                .findByPacienteCpfAndHorarioBetween(
                        paciente.getCpf(), periodo.inicio().minus(MARGEM_BUSCA), periodo.fim())
                .stream()
                .anyMatch(a -> conflita(a, periodo));

        if (conflito) {
            throw new AtendimentoIndisponivelException(
                    "O paciente já possui um atendimento neste horário.");
        }
    }

    public void validarProfissional(Profissional profissional, Periodo periodo) {
        if (profissional == null || periodo == null) {
            return;
        }

        boolean conflito = atendimentos
                .findByProfissionalRegistroAndHorarioBetween(
                        profissional.getRegistro(), periodo.inicio().minus(MARGEM_BUSCA), periodo.fim())
                .stream()
                .anyMatch(a -> conflita(a, periodo));

        if (conflito) {
            throw new AtendimentoIndisponivelException(
                    "O profissional " + profissional.getNome()
                            + " já possui atendimento em " + periodo.inicio() + ".");
        }
    }

    private boolean conflita(Atendimento existente, Periodo novo) {
        Periodo ocupado = existente.periodoOcupado();

        return existente.ocupaAgenda() && ocupado != null && ocupado.sobrepoe(novo);
    }
}