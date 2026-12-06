package com.example.PortoesDoCeu.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.request.ProcedimentoRequest;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Cirurgiao;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.Profissional;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.ProcedimentoCirurgicoRepository;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;

@Service
public class ProcedimentoService {

    private final ProcedimentoCirurgicoRepository procedimentos;
    private final PacienteRepository pacientes;
    private final ProfissionalRepository profissionais;

    public ProcedimentoService(ProcedimentoCirurgicoRepository procedimentos,
            PacienteRepository pacientes, ProfissionalRepository profissionais) {
        this.procedimentos = procedimentos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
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
            throw new RegraNegocioException("Procedimento cirúrgico exige um cirurgião.");
        }

        if (cirurgiao.getAreaCirurgica() != r.tipoCirurgia()) {
            throw new RegraNegocioException(
                    "O tipo de cirurgia informado não corresponde à área do cirurgião.");
        }

        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(
                paciente, cirurgiao, r.descricao(), r.tipoCirurgia(), r.dataHoraPrevista());
        procedimento.setObservacoes(r.observacoes());
        procedimento.setObservacoesPreOperatorias(r.observacoesPreOperatorias());
        procedimento.setObservacoesPosOperatorias(r.observacoesPosOperatorias());

        return resposta(procedimentos.save(procedimento));
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoResponse> listar(StatusProcedimento status) {
        List<ProcedimentoCirurgico> lista = status == null
                ? procedimentos.findAll()
                : procedimentos.findByStatus(status);
        return lista.stream().map(this::resposta).toList();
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
                p.getObservacoesPosOperatorias());
    }
}
