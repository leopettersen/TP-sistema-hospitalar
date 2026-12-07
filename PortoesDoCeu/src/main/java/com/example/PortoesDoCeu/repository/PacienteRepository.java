package com.example.PortoesDoCeu.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.PortoesDoCeu.model.Paciente;

import jakarta.persistence.LockModeType;

public interface PacienteRepository extends JpaRepository<Paciente, String> {

    /**
     * Serializa a criação de internações para um mesmo paciente, evitando que
     * duas requisições simultâneas reservem quartos diferentes para ele.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paciente p where p.cpf = :cpf")
    Optional<Paciente> buscarPorCpfComBloqueio(@Param("cpf") String cpf);
}
