package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.request.ProcedimentoRequest;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Cirurgiao;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Periodo;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.Profissional;
import com.example.PortoesDoCeu.model.SalaCirurgica;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.ProcedimentoCirurgicoRepository;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;
import com.example.PortoesDoCeu.repository.SalaCirurgicaRepository;
import com.example.PortoesDoCeu.util.CpfUtils;

@Service
public class ProcedimentoService {

    private final ProcedimentoCirurgicoRepository procedimentos;
    private final PacienteRepository pacientes;
    private final ProfissionalRepository profissionais;
    private final SalaCirurgicaRepository salas;
    private final DisponibilidadeService disponibilidade;

    public ProcedimentoService(ProcedimentoCirurgicoRepository procedimentos,
            PacienteRepository pacientes, ProfissionalRepository profissionais,
            SalaCirurgicaRepository salas, DisponibilidadeService disponibilidade) {
        this.procedimentos = procedimentos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.salas = salas;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public ProcedimentoResponse criar(ProcedimentoRequest r) {
        Paciente paciente = pacientes.findById(r.cpfPaciente())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Paciente não encontrado: " + r.cpfPaciente()));

        Profissional profissional = profissionais.findById(r.registroCirurgiao())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Profissional não encontrado: " + r.registroCirurgiao()));

        if (!(profissional instanceof Cirurgiao cirurgiao)) {
            throw new ProfissionalIncompativelException("Procedimento cirúrgico exige um cirurgião.");
        }

        if (cirurgiao.getAreaCirurgica() != r.tipoCirurgia()) {
            throw new ProfissionalIncompativelException(
                    "O tipo de cirurgia informado não corresponde à área do cirurgião.");
        }

        Periodo periodo = periodoDe(r);

        disponibilidade.validar(paciente, cirurgiao, periodo);

        SalaCirurgica sala = salas.findById(r.salaCirurgica())
                .orElseGet(() -> salas.save(new SalaCirurgica(r.salaCirurgica(), 0)));

        if (!sala.estaLivre(periodo)) {
            throw new AtendimentoIndisponivelException(
                    "A sala cirúrgica " + sala.getNumero() + " já está reservada nesse período.");
        }

        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(
                null, paciente, cirurgiao, r.descricao(), sala, periodo, r.tipoCirurgia());
        procedimento.setObservacoes(r.observacoes());
        procedimento.setObservacoesPreOperatorias(r.observacoesPreOperatorias());
        procedimento.setObservacoesPosOperatorias(r.observacoesPosOperatorias());

        procedimento.agendar();

        return resposta(procedimentos.save(procedimento));
    }

    private Periodo periodoDe(ProcedimentoRequest r) {
        long minutos = r.duracaoMinutos() != null
                ? r.duracaoMinutos()
                : ProcedimentoCirurgico.DURACAO_PADRAO_CIRURGIA.toMinutes();

        return new Periodo(r.dataHoraPrevista(), r.dataHoraPrevista().plusMinutes(minutos));
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listar(StatusProcedimento status, TipoCirurgia tipo,
            LocalDateTime de, LocalDateTime ate, String cpfPaciente, String registroCirurgiao) {
        if (de != null && ate != null && de.isAfter(ate)) {
            throw new IllegalArgumentException("A data inicial não pode ser posterior à data final.");
        }
        String cpf = CpfUtils.somenteDigitos(cpfPaciente);
        String registro = registroCirurgiao == null || registroCirurgiao.isBlank() ? null : registroCirurgiao.trim();
        return procedimentos.findAll().stream()
                .filter(p -> status == null || p.getStatus() == status)
                .filter(p -> tipo == null || p.getTipoCirurgia() == tipo)
                .filter(p -> de == null || (p.getHorario() != null && !p.getHorario().isBefore(de)))
                .filter(p -> ate == null || (p.getHorario() != null && !p.getHorario().isAfter(ate)))
                .filter(p -> cpf == null || (p.getPaciente() != null
                        && cpf.equals(CpfUtils.somenteDigitos(p.getPaciente().getCpf()))))
                .filter(p -> registro == null || (p.getCirurgiao() != null && registro.equals(p.getCirurgiao().getRegistro())))
                .sorted(Comparator.comparing(ProcedimentoCirurgico::getHorario, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::resposta).toList();
    }

    @Transactional(readOnly = true)
    public ProcedimentoResponse buscar(UUID id) {
        return resposta(entidade(id));
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listarPorPaciente(String cpf) {
        return procedimentos.findByPacienteCpf(cpf).stream().map(this::resposta).toList();
    }

    @Transactional
    public ProcedimentoResponse transicionar(UUID id, String acao) {
        ProcedimentoCirurgico procedimento = entidade(id);
        String operacao = acao.trim().toUpperCase();

        switch (operacao) {
            case "INICIAR" -> procedimento.iniciar();
            case "CONCLUIR" -> procedimento.concluir();
            case "CANCELAR" -> procedimento.cancelar();
            default -> throw new RegraNegocioException(
                    "Ação inválida para procedimento: " + acao);
        }

        return resposta(procedimento);
    }

    private ProcedimentoCirurgico entidade(UUID id) {
        return procedimentos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Procedimento não encontrado: " + id));
    }

    private ProcedimentoResponse resposta(ProcedimentoCirurgico p) {
        Paciente paciente = p.getPaciente();
        Cirurgiao cirurgiao = p.getCirurgiao();

        return new ProcedimentoResponse(
                p.getId(),
                paciente != null ? paciente.getCpf() : null,
                paciente != null ? paciente.getNome() : null,
                cirurgiao != null ? cirurgiao.getRegistro() : null,
                cirurgiao != null ? cirurgiao.getNome() : null,
                p.getDescricao(),
                p.getTipoCirurgia(),
                p.getDataHoraPrevista(),
                p.getDataHoraEfetivaInicio(),
                p.getDataHoraEfetivaFim(),
                p.getStatus(),
                p.getObservacoes(),
                p.getObservacoesPreOperatorias(),
                p.getObservacoesPosOperatorias(),
                p.getSala() != null ? p.getSala().getNumero() : null,
                p.getPeriodo() != null ? p.getPeriodo().fim() : null);
    }
}