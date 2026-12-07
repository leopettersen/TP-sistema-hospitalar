package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.PortoesDoCeu.dto.request.ConsultaRequest;
import com.example.PortoesDoCeu.dto.response.ConsultaResponse;
import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.*;
import com.example.PortoesDoCeu.model.enums.StatusConsulta;
import com.example.PortoesDoCeu.repository.*;
import com.example.PortoesDoCeu.util.CpfUtils;

@Service
public class ConsultaService {
    private final AtendimentoRepository atendimentos;
    private final PacienteRepository pacientes;
    private final ProfissionalRepository profissionais;
    private final RotinaRepository rotinas;
    private final ConsultaEspecializadaRepository especializadas;
    private final EmergenciaRepository emergencias;

    public ConsultaService(AtendimentoRepository atendimentos, PacienteRepository pacientes,
            ProfissionalRepository profissionais, RotinaRepository rotinas,
            ConsultaEspecializadaRepository especializadas, EmergenciaRepository emergencias) {
        this.atendimentos=atendimentos; this.pacientes=pacientes; this.profissionais=profissionais;
        this.rotinas=rotinas; this.especializadas=especializadas; this.emergencias=emergencias;
    }

    @Transactional public ConsultaResponse criar(ConsultaRequest r) {
        Paciente paciente=pacientes.findById(r.cpfPaciente()).orElseThrow(()->new EntityNotFoundException("Paciente não encontrado: "+r.cpfPaciente()));
        Profissional profissional=null;
        if (r.registroProfissional()!=null && !r.registroProfissional().isBlank()) profissional=profissionais.findById(r.registroProfissional()).orElseThrow(()->new EntityNotFoundException("Profissional não encontrado: "+r.registroProfissional()));
        String modalidade=r.modalidade().trim().toUpperCase();
        verificarProfissionalLivre(profissional, r.horario());
        Atendimento salvo;
        switch(modalidade) {
            case "ROTINA" -> {
                if (!(profissional instanceof Clinico)) throw new RegraNegocioException("Consulta de rotina exige médico clínico geral.");
                Rotina c=new Rotina(null,paciente,profissional,r.observacoes(),r.horario(),r.motivo());
                c.agendarConsulta(); salvo=rotinas.save(c);
            }
            case "ESPECIALIZADA" -> {
                if (!(profissional instanceof Especialista e)) throw new RegraNegocioException("Consulta especializada exige médico especialista.");
                if (r.especialidade()==null || e.getEspecialidade()==null || !e.getEspecialidade().equalsIgnoreCase(r.especialidade())) throw new RegraNegocioException("A especialidade informada não corresponde ao profissional.");
                ConsultaEspecializada c=new ConsultaEspecializada(null,paciente,profissional,r.observacoes(),r.horario(),r.especialidade());
                c.agendarConsulta(); salvo=especializadas.save(c);
            }
            case "EMERGENCIA" -> {
                if (r.prioridade()==null) throw new RegraNegocioException("Prioridade é obrigatória para emergência.");
                salvo=emergencias.save(new Emergencia(null,paciente,profissional,r.observacoes(),r.horario(),r.prioridade()));
            }
            default -> throw new RegraNegocioException("Modalidade inválida. Use ROTINA, ESPECIALIZADA ou EMERGENCIA.");
        }
        return resposta(salvo);
    }
    @Transactional(readOnly=true) public List<ConsultaResponse> listar(StatusConsulta status, String modalidade,
            LocalDateTime de, LocalDateTime ate, String cpfPaciente, String registroProfissional) {
        if (de != null && ate != null && de.isAfter(ate)) throw new IllegalArgumentException("A data inicial não pode ser posterior à data final.");
        String modalidadeFiltro = modalidade == null || modalidade.isBlank() ? null : modalidade.trim().toUpperCase();
        if (modalidadeFiltro != null && !modalidadeFiltro.equals("ROTINA") && !modalidadeFiltro.equals("ESPECIALIZADA") && !modalidadeFiltro.equals("EMERGENCIA"))
            throw new IllegalArgumentException("Modalidade inválida. Use ROTINA, ESPECIALIZADA ou EMERGENCIA.");
        String cpf = CpfUtils.somenteDigitos(cpfPaciente);
        String registro = registroProfissional == null || registroProfissional.isBlank() ? null : registroProfissional.trim();
        return atendimentos.findAll().stream()
                .filter(a -> a instanceof Consulta || a instanceof Emergencia)
                .filter(a -> de == null || (a.getHorario() != null && !a.getHorario().isBefore(de)))
                .filter(a -> ate == null || (a.getHorario() != null && !a.getHorario().isAfter(ate)))
                .filter(a -> cpf == null || (a.getPaciente() != null
                        && cpf.equals(CpfUtils.somenteDigitos(a.getPaciente().getCpf()))))
                .filter(a -> registro == null || (a.getProfissional() != null && registro.equals(a.getProfissional().getRegistro())))
                .filter(a -> modalidadeFiltro == null || modalidadeFiltro.equals(modalidadeDe(a)))
                .filter(a -> status == null || (a instanceof Consulta c && c.getStatusConsulta() == status))
                .sorted(Comparator.comparing(Atendimento::getHorario, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::resposta).toList();
    }
    @Transactional(readOnly=true) public ConsultaResponse buscar(UUID id) {
        Atendimento a=atendimentos.findById(id).orElseThrow(()->new EntityNotFoundException("Consulta não encontrada: "+id));
        if (!(a instanceof Consulta) && !(a instanceof Emergencia)) throw new EntityNotFoundException("Consulta não encontrada: "+id);
        return resposta(a);
    }
    @Transactional public ConsultaResponse transicionar(UUID id,String acao) {
        Atendimento a=atendimentos.findById(id).orElseThrow(()->new EntityNotFoundException("Consulta não encontrada: "+id));
        String operacao=acao.trim().toUpperCase();
        if (a instanceof Consulta c) {
            switch(operacao) {
                case "CONFIRMAR" -> c.confirmarConsulta(); case "INICIAR" -> c.comecarConsulta();
                case "CONCLUIR" -> c.concluirConsulta(); case "CANCELAR" -> c.cancelarConsulta();
                case "NAO_COMPARECEU" -> c.desistiuConsulta();
                default -> throw new RegraNegocioException("Ação inválida para consulta: "+acao);
            }
        } else if (a instanceof Emergencia e) {
            switch(operacao) { case "INICIAR" -> e.iniciarAtendimento(); case "CONCLUIR" -> e.concluirAtendimento();
                default -> throw new RegraNegocioException("Ação inválida para emergência: "+acao); }
        } else throw new EntityNotFoundException("Consulta não encontrada: "+id);
        return resposta(a);
    }
    private String modalidadeDe(Atendimento a) {
        if (a instanceof Rotina) return "ROTINA";
        if (a instanceof ConsultaEspecializada) return "ESPECIALIZADA";
        if (a instanceof Emergencia) return "EMERGENCIA";
        return "ATENDIMENTO";
    }
    private void verificarProfissionalLivre(Profissional profissional, LocalDateTime horario) {
        if (profissional == null || horario == null) {
            return;
        }
        boolean ocupado = atendimentos
                .findByProfissionalRegistroAndHorario(profissional.getRegistro(), horario)
                .stream()
                .anyMatch(Atendimento::ocupaAgenda);
        if (ocupado) {
            throw new AtendimentoIndisponivelException(
                    "O profissional " + profissional.getNome()
                            + " já possui atendimento em " + horario + ".");
        }
    }

    private ConsultaResponse resposta(Atendimento a) {
        String modalidade=modalidadeDe(a); StatusConsulta status=null; String motivo=null; String especialidade=null; com.example.PortoesDoCeu.model.enums.Prioridade prioridade=null; String estagio=null;
        if (a instanceof Rotina r) { status=r.getStatusConsulta(); motivo=r.getMotivo(); }
        else if (a instanceof ConsultaEspecializada c) { status=c.getStatusConsulta(); especialidade=c.getEspecializacao(); }
        else if (a instanceof Emergencia e) { prioridade=e.getPrioridade(); estagio=e.getEstagio().name(); }
        return new ConsultaResponse(a.getId(),modalidade,a.getPaciente()==null?null:a.getPaciente().getCpf(),a.getPaciente()==null?null:a.getPaciente().getNome(),a.getProfissional()==null?null:a.getProfissional().getRegistro(),a.getProfissional()==null?null:a.getProfissional().getNome(),a.getHorario(),a.getObservacoes(),status,motivo,especialidade,prioridade,estagio);
    }
}
