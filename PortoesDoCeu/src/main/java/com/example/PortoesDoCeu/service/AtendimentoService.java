package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.request.AtendimentoRequest;
import com.example.PortoesDoCeu.dto.response.AtendimentoResponse;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Atendimento;
import com.example.PortoesDoCeu.model.Clinico;
import com.example.PortoesDoCeu.model.Emergencia;
import com.example.PortoesDoCeu.model.Especialista;
import com.example.PortoesDoCeu.model.Especializada;
import com.example.PortoesDoCeu.model.OrdenacaoEmergenciaPorPrioridade;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Profissional;
import com.example.PortoesDoCeu.model.Rotina;
import com.example.PortoesDoCeu.model.enums.EstagioEmergencia;
import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;
import com.example.PortoesDoCeu.repository.EmergenciaRepository;
import com.example.PortoesDoCeu.repository.EspecializadaRepository;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;
import com.example.PortoesDoCeu.repository.RotinaRepository;
import com.example.PortoesDoCeu.util.CpfUtils;

@Service
public class AtendimentoService {

    private final AtendimentoRepository atendimentos;
    private final PacienteRepository pacientes;
    private final ProfissionalRepository profissionais;
    private final RotinaRepository rotinas;
    private final EspecializadaRepository especializadas;
    private final EmergenciaRepository emergencias;
    private final DisponibilidadeService disponibilidade;

    public AtendimentoService(
            AtendimentoRepository atendimentos,
            PacienteRepository pacientes,
            ProfissionalRepository profissionais,
            RotinaRepository rotinas,
            EspecializadaRepository especializadas,
            EmergenciaRepository emergencias,
            DisponibilidadeService disponibilidade) {

        this.atendimentos = atendimentos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.rotinas = rotinas;
        this.especializadas = especializadas;
        this.emergencias = emergencias;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public AtendimentoResponse criar(AtendimentoRequest r) {

        Paciente paciente = pacientes.findById(r.cpfPaciente())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Paciente não encontrado: " + r.cpfPaciente()));

        Profissional profissional = null;

        if (r.registroProfissional() != null && !r.registroProfissional().isBlank()) {
            profissional = profissionais.findById(r.registroProfissional())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Profissional não encontrado: " + r.registroProfissional()));
        }

        disponibilidade.validar(paciente, profissional, r.horario());

        String modalidade = r.modalidade().trim().toUpperCase();

        Atendimento salvo;

        switch (modalidade) {
            case "ROTINA" -> {
                if (!(profissional instanceof Clinico)) {
                    throw new ProfissionalIncompativelException(
                            "Atendimento de rotina exige médico clínico geral.");
                }

                Rotina c = new Rotina(
                        null, paciente, profissional,
                        r.observacoes(), r.horario(), r.motivo());

                c.agendarAtendimento();
                salvo = rotinas.save(c);
            }

            case "ESPECIALIZADA" -> {
                if (!(profissional instanceof Especialista e)) {
                    throw new ProfissionalIncompativelException(
                            "Atendimento especializado exige médico especialista.");
                }

                if (r.especialidade() == null
                        || e.getEspecialidade() == null
                        || !e.getEspecialidade().equalsIgnoreCase(r.especialidade())) {

                    throw new ProfissionalIncompativelException(
                            "A especialidade informada não corresponde ao profissional.");
                }

                Especializada c = new Especializada(
                        null, paciente, profissional,
                        r.observacoes(), r.horario(), r.especialidade());

                c.agendarAtendimento();
                salvo = especializadas.save(c);
            }

            case "EMERGENCIA" -> {
                if (r.prioridade() == null) {
                    throw new RegraNegocioException(
                            "Prioridade é obrigatória para emergência.");
                }

                salvo = emergencias.save(new Emergencia(
                        null, paciente, profissional,
                        r.observacoes(), r.horario(), r.prioridade()));
            }

            default -> throw new RegraNegocioException(
                    "Modalidade inválida. Use ROTINA, ESPECIALIZADA ou EMERGENCIA.");
        }

        return resposta(salvo);
    }

    @Transactional(readOnly = true)
    public List<AtendimentoResponse> listar(
            Situacao status,
            String modalidade,
            LocalDateTime de,
            LocalDateTime ate,
            String cpfPaciente,
            String registroProfissional) {
        return listar(status, modalidade, de, ate, cpfPaciente, registroProfissional, null, null);
    }

    @Transactional(readOnly = true)
    public List<AtendimentoResponse> listar(
            Situacao status,
            String modalidade,
            LocalDateTime de,
            LocalDateTime ate,
            String cpfPaciente,
            String registroProfissional,
            EstagioEmergencia estagio,
            String ordenarPor) {

        if (de != null && ate != null && de.isAfter(ate)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final.");
        }

        String modalidadeFiltro = modalidade == null || modalidade.isBlank()
                ? null : modalidade.trim().toUpperCase();

        if (modalidadeFiltro != null
                && !modalidadeFiltro.equals("ROTINA")
                && !modalidadeFiltro.equals("ESPECIALIZADA")
                && !modalidadeFiltro.equals("EMERGENCIA")) {

            throw new IllegalArgumentException(
                    "Modalidade inválida. Use ROTINA, ESPECIALIZADA ou EMERGENCIA.");
        }

        String cpf = CpfUtils.somenteDigitos(cpfPaciente);

        String registro = registroProfissional == null || registroProfissional.isBlank()
                ? null : registroProfissional.trim();

        Comparator<Atendimento> comparador;
        if ("prioridade".equalsIgnoreCase(ordenarPor)) {
            OrdenacaoEmergenciaPorPrioridade ord = new OrdenacaoEmergenciaPorPrioridade();
            Comparator<Atendimento> porHorario = Comparator.comparing(
                    Atendimento::getHorario,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            comparador = (a, b) -> {
                if (a instanceof Emergencia ea && b instanceof Emergencia eb) {
                    return ord.compare(ea, eb);
                }
                return porHorario.compare(a, b);
            };
        } else {
            comparador = Comparator.comparing(
                    Atendimento::getHorario,
                    Comparator.nullsLast(Comparator.naturalOrder()));
        }

        return atendimentos.findAll().stream()
                .filter(a -> a instanceof Rotina
                        || a instanceof Especializada
                        || a instanceof Emergencia)
                .filter(a -> de == null
                        || (a.getHorario() != null && !a.getHorario().isBefore(de)))
                .filter(a -> ate == null
                        || (a.getHorario() != null && !a.getHorario().isAfter(ate)))
                .filter(a -> cpf == null
                        || (a.getPaciente() != null
                        && cpf.equals(CpfUtils.somenteDigitos(a.getPaciente().getCpf()))))
                .filter(a -> registro == null
                        || (a.getProfissional() != null
                        && registro.equals(a.getProfissional().getRegistro())))
                .filter(a -> modalidadeFiltro == null
                        || modalidadeFiltro.equals(modalidadeDe(a)))
                .filter(a -> status == null || a.getSituacao() == status)
                .filter(a -> estagio == null
                        || (a instanceof Emergencia e && e.getEstagio() == estagio))
                .sorted(comparador)
                .map(this::resposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public AtendimentoResponse buscar(UUID id) {

        Atendimento a = atendimentos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Atendimento não encontrado: " + id));

        if (!(a instanceof Rotina)
                && !(a instanceof Especializada)
                && !(a instanceof Emergencia)) {

            throw new EntityNotFoundException("Atendimento não encontrado: " + id);
        }

        return resposta(a);
    }

    @Transactional
    public AtendimentoResponse transicionar(UUID id, String acao) {

        Atendimento a = atendimentos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Atendimento não encontrado: " + id));

        String operacao = acao.trim().toUpperCase();

        if (a instanceof Emergencia e) {
            switch (operacao) {
                case "INICIAR" -> e.iniciarAtendimento();
                case "CONCLUIR" -> e.concluirAtendimento();
                default -> throw new RegraNegocioException(
                        "Ação inválida para emergência: " + acao);
            }

        } else if (a instanceof Rotina || a instanceof Especializada) {
            switch (operacao) {
                case "CONFIRMAR" -> a.confirmarAtendimento();
                case "INICIAR" -> a.comecarAtendimento();
                case "CONCLUIR" -> a.concluirAtendimento();
                case "CANCELAR" -> a.cancelarAtendimento();
                case "NAO_COMPARECEU" -> a.desistiuAtendimento();
                default -> throw new RegraNegocioException(
                        "Ação inválida para atendimento: " + acao);
            }

        } else {
            throw new EntityNotFoundException("Atendimento não encontrado: " + id);
        }

        return resposta(a);
    }

    private String modalidadeDe(Atendimento a) {
        if (a instanceof Rotina) return "ROTINA";
        if (a instanceof Especializada) return "ESPECIALIZADA";
        if (a instanceof Emergencia) return "EMERGENCIA";
        return "ATENDIMENTO";
    }

    private AtendimentoResponse resposta(Atendimento a) {

        String modalidade = modalidadeDe(a);
        Situacao status = a.getSituacao();

        String motivo = null;
        String especialidade = null;
        com.example.PortoesDoCeu.model.enums.Prioridade prioridade = null;
        String estagio = null;

        if (a instanceof Rotina r) {
            motivo = r.getMotivo();

        } else if (a instanceof Especializada c) {
            especialidade = c.getEspecializacao();

        } else if (a instanceof Emergencia e) {
            prioridade = e.getPrioridade();
            estagio = e.getEstagio().name();
        }

        return new AtendimentoResponse(
                a.getId(),
                modalidade,
                a.getPaciente() == null ? null : a.getPaciente().getCpf(),
                a.getPaciente() == null ? null : a.getPaciente().getNome(),
                a.getProfissional() == null ? null : a.getProfissional().getRegistro(),
                a.getProfissional() == null ? null : a.getProfissional().getNome(),
                a.getHorario(),
                a.getObservacoes(),
                status,
                motivo,
                especialidade,
                prioridade,
                estagio);
    }
}
