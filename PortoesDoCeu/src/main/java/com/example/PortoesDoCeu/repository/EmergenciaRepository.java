package com.example.PortoesDoCeu.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.PortoesDoCeu.model.Emergencia;
import com.example.PortoesDoCeu.model.enums.EstagioEmergencia;
import com.example.PortoesDoCeu.model.enums.Prioridade;

public interface EmergenciaRepository extends JpaRepository<Emergencia, UUID> {

    List<Emergencia> findByEstagio(EstagioEmergencia estagio);

    List<Emergencia> findByPrioridade(Prioridade prioridade);
}