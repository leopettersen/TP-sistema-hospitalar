package com.example.PortoesDoCeu.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.PortoesDoCeu.model.ReservaCirurgica;

public interface ReservaCirurgicaRepository extends JpaRepository<ReservaCirurgica, Long> {

    List<ReservaCirurgica> findBySalaNumero(int numero);
}