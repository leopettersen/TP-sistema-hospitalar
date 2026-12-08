
package com.example.PortoesDoCeu.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.PortoesDoCeu.model.Internacao;

public interface InternacaoRepository extends JpaRepository<Internacao, UUID> {

    List<Internacao> findByDataAltaEfetivaIsNull();

    List<Internacao> findByPacienteCpfAndDataAltaEfetivaIsNull(String cpf);

    List<Internacao> findByQuartoNumeroAndDataAltaEfetivaIsNull(int numeroQuarto);

    long countByQuartoNumeroAndDataAltaEfetivaIsNull(int numeroQuarto);

    boolean existsByPacienteCpfAndDataAltaEfetivaIsNull(String cpf);

    boolean existsByQuartoNumero(int numeroQuarto);

    List<Internacao> findByPacienteCpfOrderByHorarioDesc(String cpf);

}
