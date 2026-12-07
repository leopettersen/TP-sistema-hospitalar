package com.example.PortoesDoCeu.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.PortoesDoCeu.model.Especializada;

public interface EspecializadaRepository extends JpaRepository<Especializada, UUID> {
}
