package com.example.PortoesDoCeu.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.PortoesDoCeu.model.Internacao;

public interface InternacaoRepository extends JpaRepository<Internacao, UUID> {

    List<Internacao> findByDataAltaEfetivaIsNull();

    List<Internacao> findByPacienteCpfAndDataAltaEfetivaIsNull(String cpf);

    List<Internacao> findByQuartoNumeroAndDataAltaEfetivaIsNull(int numeroQuarto);

    long countByQuartoNumeroAndDataAltaEfetivaIsNull(int numeroQuarto);

    boolean existsByPacienteCpfAndDataAltaEfetivaIsNull(String cpf);

    boolean existsByQuartoNumero(int numeroQuarto);

    /** Retorna todas as internações do paciente, ativas ou encerradas. */
    List<Internacao> findByPacienteCpfOrderByHorarioDesc(String cpf);

    /**
     * Compatibilidade com PacienteService, que ainda utiliza o nome antigo do
     * método. A consulta considera a propriedade dataAltaEfetiva da entidade.
     */
    @Query("select case when count(i) > 0 then true else false end "
            + "from Internacao i where i.paciente.cpf = :cpf and i.dataAltaEfetiva is null")
    boolean existsByPacienteCpfAndDataAltaIsNull(@Param("cpf") String cpf);
}
