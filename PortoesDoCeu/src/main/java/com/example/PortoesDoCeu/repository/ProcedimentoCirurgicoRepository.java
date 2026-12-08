package com.example.PortoesDoCeu.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;

public interface ProcedimentoCirurgicoRepository
        extends JpaRepository<ProcedimentoCirurgico, UUID> {

    List<ProcedimentoCirurgico> findByPacienteCpf(String cpf);

    List<ProcedimentoCirurgico> findByStatus(StatusProcedimento status);

    List<ProcedimentoCirurgico> findByProfissionalRegistro(String registro);
}
