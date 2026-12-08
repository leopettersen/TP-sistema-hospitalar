package com.example.PortoesDoCeu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import com.example.PortoesDoCeu.model.SalaCirurgica;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface SalaCirurgicaRepository extends JpaRepository<SalaCirurgica, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Override
    Optional<SalaCirurgica> findById(Integer numero);
}