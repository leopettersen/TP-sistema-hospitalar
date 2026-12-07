package com.example.PortoesDoCeu.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;

import jakarta.persistence.LockModeType;

public interface QuartoRepository extends JpaRepository<Quarto, Integer> {

    List<Quarto> findByTipoQuarto(TipoQuarto tipoQuarto);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quarto q where q.numero = :numero")
    Optional<Quarto> buscarPorNumeroComBloqueio(@Param("numero") int numero);
}
