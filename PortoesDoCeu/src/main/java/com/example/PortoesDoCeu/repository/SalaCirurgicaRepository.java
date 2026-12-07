package com.example.PortoesDoCeu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.PortoesDoCeu.model.SalaCirurgica;

public interface SalaCirurgicaRepository extends JpaRepository<SalaCirurgica, Integer> {
}