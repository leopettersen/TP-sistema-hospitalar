
package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.response.ConsultaResponse;
import com.example.PortoesDoCeu.dto.response.IndicadoresResponse;
import com.example.PortoesDoCeu.dto.response.InternacaoResponse;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.dto.response.ProfissionalResponse;
import com.example.PortoesDoCeu.dto.response.QuartoResponse;
import com.example.PortoesDoCeu.model.Atendimento;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.StatusConsulta;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

@Service
public class IndicadorService {

    private static final int LIMITE_PROXIMAS = 5;

    private final PacienteService pacientes;
    private final ProfissionalService profissionais;
    private final ConsultaService consultas;
    private final InternacaoService internacoes;
    private final QuartoService quartos;
    private final ProcedimentoService procedimentos;
    private final AtendimentoRepository atendimentoRepository;

    public IndicadorService(
            PacienteService pacientes,
            ProfissionalService profissionais,
            ConsultaService consultas,
            InternacaoService internacoes,
            QuartoService quartos,
            ProcedimentoService procedimentos,
            AtendimentoRepository atendimentoRepository) {

        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.consultas = consultas;
        this.internacoes = internacoes;
        this.quartos = quartos;
        this.procedimentos = procedimentos;
        this.atendimentoRepository = atendimentoRepository;
    }

    @Transactional(readOnly = true)
    public IndicadoresResponse calcular(LocalDateTime de, LocalDateTime ate) {
        long totalPacientes = pacientes.listar(null, null).size();

        List<ProfissionalResponse> listaProfissionais =
                profissionais.listar(null, null, null, null);

        Map<String, Long> profissionaisPorCategoria = new LinkedHashMap<>();
        profissionaisPorCategoria.put("CLINICO", 0L);
        profissionaisPorCategoria.put("ESPECIALISTA", 0L);
        profissionaisPorCategoria.put("CIRURGIAO", 0L);

        for (ProfissionalResponse profissional : listaProfissionais) {
            if (profissional.categoria() != null) {
                profissionaisPorCategoria.merge(
                        profissional.categoria(), 1L, Long::sum
                );
            }
        }

        List<ConsultaResponse> listaConsultas =
                consultas.listar(null, null, de, ate, null, null);

        Map<String, Long> consultasPorStatus = new LinkedHashMap<>();
        Map<String, Long> emergenciasPorEstagio = new LinkedHashMap<>();
        long consultasAgendadas = 0;

        for (ConsultaResponse consulta : listaConsultas) {
            if ("EMERGENCIA".equals(consulta.modalidade())) {
                String estagio = consulta.estagioEmergencia() == null
                        ? "AGUARDANDO"
                        : consulta.estagioEmergencia();

                emergenciasPorEstagio.merge(estagio, 1L, Long::sum);
                continue;
            }

            String status = consulta.status() == null
                    ? "PENDENTE"
                    : consulta.status().name();

            consultasPorStatus.merge(status, 1L, Long::sum);

            if (status.equals("AGENDADA") || status.equals("CONFIRMADA")) {
                consultasAgendadas++;
            }
        }

        List<InternacaoResponse> listaInternacoes =
                internacoes.listar(null, de, ate, null, null);

        long internacoesAtivas = listaInternacoes.stream()
                .filter(InternacaoResponse::ativa)
                .count();

        List<QuartoResponse> listaQuartos =
                quartos.listar(null, null, null, null);

        Map<String, Long> quartosPorSituacao = new LinkedHashMap<>();
        long quartosDisponiveis = 0;
        long quartosOcupados = 0;
        long leitosDisponiveis = 0;

        for (QuartoResponse quarto : listaQuartos) {
            quartosPorSituacao.merge(
                    quarto.situacao().name(), 1L, Long::sum
            );

            if (quarto.situacao() == SituacaoQuarto.OCUPADO) {
                quartosOcupados++;
            }

            boolean disponivel =
                    (quarto.situacao() == SituacaoQuarto.LIVRE
                            || quarto.situacao() == SituacaoQuarto.OCUPADO)
                            && quarto.leitosDisponiveis() > 0;

            if (disponivel) {
                quartosDisponiveis++;
                leitosDisponiveis += quarto.leitosDisponiveis();
            }
        }

        List<ProcedimentoResponse> listaProcedimentos =
                procedimentos.listar(null, null, de, ate, null, null);

        Map<String, Long> procedimentosPorStatus = new LinkedHashMap<>();

        for (ProcedimentoResponse procedimento : listaProcedimentos) {
            procedimentosPorStatus.merge(
                    procedimento.status().name(), 1L, Long::sum
            );
        }

        LocalDateTime agora = LocalDateTime.now();

        List<ConsultaResponse> proximasConsultas =
                consultas.listar(null, null, agora, null, null, null).stream()
                        .filter(consulta ->
                                "ROTINA".equals(consulta.modalidade())
                                        || "ESPECIALIZADA".equals(consulta.modalidade()))
                        .filter(consulta ->
                                consulta.status() == StatusConsulta.AGENDADA
                                        || consulta.status() == StatusConsulta.CONFIRMADA)
                        .limit(LIMITE_PROXIMAS)
                        .toList();

        return new IndicadoresResponse(
                totalPacientes,
                listaProfissionais.size(),
                profissionaisPorCategoria,
                consultasAgendadas,
                consultasPorStatus,
                emergenciasPorEstagio,
                internacoesAtivas,
                quartosPorSituacao,
                quartosDisponiveis,
                quartosOcupados,
                leitosDisponiveis,
                procedimentosPorStatus,
                proximasConsultas
        );
    }

    public Map<String, Long> contarAtendimentosPorModalidade() {
        return atendimentoRepository.findAll()
                .stream()
                .collect(Collectors.groupingBy(
                        atendimento -> {
                            if (atendimento instanceof ProcedimentoCirurgico) {
                                return "Procedimento Cirúrgico";
                            }

                            return atendimento.getClass().getSimpleName();
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }
}
