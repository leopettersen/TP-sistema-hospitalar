package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.response.AtendimentoResponse;
import com.example.PortoesDoCeu.dto.response.IndicadoresResponse;
import com.example.PortoesDoCeu.dto.response.InternacaoResponse;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.dto.response.ProfissionalResponse;
import com.example.PortoesDoCeu.dto.response.QuartoResponse;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.interfaces.Indicador;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

@Service
public class IndicadorService {

    private static final int LIMITE_PROXIMAS = 5;

    private final PacienteService pacientes;
    private final ProfissionalService profissionais;
    private final AtendimentoService atendimentos;
    private final InternacaoService internacoes;
    private final QuartoService quartos;
    private final ProcedimentoService procedimentos;
    private final AtendimentoRepository atendimentoRepository;

    public IndicadorService(
            PacienteService pacientes,
            ProfissionalService profissionais,
            AtendimentoService atendimentos,
            InternacaoService internacoes,
            QuartoService quartos,
            ProcedimentoService procedimentos,
            AtendimentoRepository atendimentoRepository) {

        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.atendimentos = atendimentos;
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
                        profissional.categoria(), 1L, Long::sum);
            }
        }

        List<AtendimentoResponse> listaAtendimentos =
                atendimentos.listar(null, null, de, ate, null, null);

        Map<String, Long> atendimentosPorStatus = new LinkedHashMap<>();
        Map<String, Long> emergenciasPorEstagio = new LinkedHashMap<>();
        long atendimentosAgendados = 0;
        long atendimentosRealizados = 0;

        for (AtendimentoResponse atendimento : listaAtendimentos) {
            if ("EMERGENCIA".equals(atendimento.modalidade())) {
                String estagio = atendimento.estagioEmergencia() == null
                        ? "AGUARDANDO"
                        : atendimento.estagioEmergencia();
                emergenciasPorEstagio.merge(estagio, 1L, Long::sum);
                continue;
            }

            String status = atendimento.status() == null
                    ? "AGENDADO"
                    : atendimento.status().name();
            atendimentosPorStatus.merge(status, 1L, Long::sum);

            if (status.equals("AGENDADO") || status.equals("CONFIRMADO")) {
                atendimentosAgendados++;
            }
            if (status.equals("CONCLUIDO")) {
                atendimentosRealizados++;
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
                    quarto.situacao().name(), 1L, Long::sum);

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
                    procedimento.status().name(), 1L, Long::sum);
        }

        Indicador<List<AtendimentoResponse>, Map<String, Long>> porModalidadeAtendimento =
                lista -> lista.stream()
                        .collect(Collectors.groupingBy(
                                AtendimentoResponse::modalidade,
                                LinkedHashMap::new,
                                Collectors.counting()));
        Map<String, Long> atendimentosPorModalidade =
                new LinkedHashMap<>(porModalidadeAtendimento.calcular(listaAtendimentos));
        atendimentosPorModalidade.put("PROCEDIMENTO", (long) listaProcedimentos.size());
        atendimentosPorModalidade.put("INTERNACAO", (long) listaInternacoes.size());

        Indicador<List<AtendimentoResponse>, Map<String, Long>> porProfissionalAtendimento =
                lista -> lista.stream()
                        .filter(a -> a.nomeProfissional() != null && !a.nomeProfissional().isBlank())
                        .collect(Collectors.groupingBy(
                                AtendimentoResponse::nomeProfissional,
                                LinkedHashMap::new,
                                Collectors.counting()));
        Indicador<List<ProcedimentoResponse>, Map<String, Long>> porProfissionalProcedimento =
                lista -> lista.stream()
                        .filter(p -> p.nomeCirurgiao() != null && !p.nomeCirurgiao().isBlank())
                        .collect(Collectors.groupingBy(
                                ProcedimentoResponse::nomeCirurgiao,
                                LinkedHashMap::new,
                                Collectors.counting()));
        Map<String, Long> atendimentosPorProfissional =
                new LinkedHashMap<>(porProfissionalAtendimento.calcular(listaAtendimentos));
        porProfissionalProcedimento.calcular(listaProcedimentos)
                .forEach((k, v) -> atendimentosPorProfissional.merge(k, v, Long::sum));

        LocalDateTime agora = LocalDateTime.now();
        List<AtendimentoResponse> proximosAtendimentos =
                atendimentos.listar(null, null, agora, null, null, null).stream()
                        .filter(atendimento -> "ROTINA".equals(atendimento.modalidade())
                                || "ESPECIALIZADA".equals(atendimento.modalidade()))
                        .filter(atendimento -> atendimento.status() == Situacao.AGENDADO
                                || atendimento.status() == Situacao.CONFIRMADO)
                        .limit(LIMITE_PROXIMAS)
                        .toList();

        return new IndicadoresResponse(
                totalPacientes,
                listaProfissionais.size(),
                profissionaisPorCategoria,
                atendimentosAgendados,
                atendimentosRealizados,
                atendimentosPorStatus,
                atendimentosPorModalidade,
                atendimentosPorProfissional,
                emergenciasPorEstagio,
                internacoesAtivas,
                quartosPorSituacao,
                quartosDisponiveis,
                quartosOcupados,
                leitosDisponiveis,
                procedimentosPorStatus,
                proximosAtendimentos
        );
    }

    public Map<String, Long> contarAtendimentosPorModalidade() {
        return atendimentoRepository.findAll()
                .stream()
                .collect(Collectors.groupingBy(
                        atendimento -> {
                            if (atendimento instanceof ProcedimentoCirurgico) {
                                return "Procedimento Cirurgico";
                            }

                            return atendimento.getClass().getSimpleName();
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }
}
