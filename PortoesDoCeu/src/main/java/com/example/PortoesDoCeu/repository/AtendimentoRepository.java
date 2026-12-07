package com.example.PortoesDoCeu.repository;

import com.example.PortoesDoCeu.model.Atendimento;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AtendimentoRepository extends JpaRepository<Atendimento, UUID> {

    boolean existsByProfissionalRegistroAndHorario(String registro, LocalDateTime horario);

    boolean existsByPacienteCpfAndHorario(String cpf, LocalDateTime horario);

    List<Atendimento> findByProfissionalRegistroAndHorario(String registro, LocalDateTime horario);

    List<Atendimento> findByProfissionalRegistroAndHorarioBetween(
            String registro, LocalDateTime inicio, LocalDateTime fim);

    List<Atendimento> findByPacienteCpfAndHorarioBetween(
            String cpf, LocalDateTime inicio, LocalDateTime fim);
}