package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.PortoesDoCeu.dto.request.AtendimentoRequest;
import com.example.PortoesDoCeu.dto.response.AtendimentoResponse;
import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Clinico;
import com.example.PortoesDoCeu.model.Emergencia;
import com.example.PortoesDoCeu.model.Especialista;
import com.example.PortoesDoCeu.model.Especializada;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Rotina;
import com.example.PortoesDoCeu.model.enums.Prioridade;
import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;
import com.example.PortoesDoCeu.repository.EmergenciaRepository;
import com.example.PortoesDoCeu.repository.EspecializadaRepository;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;
import com.example.PortoesDoCeu.repository.RotinaRepository;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceTest {

    @Mock
    private AtendimentoRepository atendimentos;

    @Mock
    private PacienteRepository pacientes;

    @Mock
    private ProfissionalRepository profissionais;

    @Mock
    private RotinaRepository rotinas;

    @Mock
    private EspecializadaRepository especializadas;

    @Mock
    private EmergenciaRepository emergencias;

    private AtendimentoService service;
    private Paciente paciente;
    private Clinico clinico;
    private Especialista cardiologista;
    private LocalDateTime horario;

    @BeforeEach
    void configurar() {
        service = new AtendimentoService(
                atendimentos, pacientes, profissionais, rotinas, especializadas, emergencias,
                new DisponibilidadeService(atendimentos));

        paciente = new Paciente("12345678900", "Paciente de teste",
                LocalDate.of(1990, 1, 1), null, null, null, null);
        clinico = new Clinico("CRM1", "Dra. Ana", null, null, null);
        cardiologista = new Especialista("CRM2", "Dr. Bruno", "Cardiologia", null, null, null);
        horario = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
    }

    private void pacienteExiste() {
        when(pacientes.findById(paciente.getCpf())).thenReturn(Optional.of(paciente));
    }

    private AtendimentoRequest rotina(String registro) {
        return new AtendimentoRequest(paciente.getCpf(), registro, horario, null,
                "ROTINA", "Check-up", null, null);
    }

    private AtendimentoRequest especializada(String registro, String especialidade) {
        return new AtendimentoRequest(paciente.getCpf(), registro, horario, null,
                "ESPECIALIZADA", null, especialidade, null);
    }

    @Test
    void deveAgendarAtendimentoDeRotinaComClinico() {
        pacienteExiste();
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(clinico));
        when(rotinas.save(any(Rotina.class))).thenAnswer(i -> i.getArgument(0));

        AtendimentoResponse resposta = service.criar(rotina("CRM1"));

        assertEquals("ROTINA", resposta.modalidade());
        assertEquals(Situacao.AGENDADO, resposta.status());
        assertEquals("CRM1", resposta.registroProfissional());
    }

    @Test
    void deveAgendarAtendimentoEspecializadoComEspecialistaDaMesmaEspecialidade() {
        pacienteExiste();
        when(profissionais.findById("CRM2")).thenReturn(Optional.of(cardiologista));
        when(especializadas.save(any(Especializada.class))).thenAnswer(i -> i.getArgument(0));

        AtendimentoResponse resposta = service.criar(especializada("CRM2", "cardiologia"));

        assertEquals("ESPECIALIZADA", resposta.modalidade());
        assertEquals(Situacao.AGENDADO, resposta.status());
    }

    @Test
    void atendimentoDeRotinaExigeClinico() {
        pacienteExiste();
        when(profissionais.findById("CRM2")).thenReturn(Optional.of(cardiologista));

        assertThrows(ProfissionalIncompativelException.class, () -> service.criar(rotina("CRM2")));

        verify(rotinas, never()).save(any());
    }

    @Test
    void atendimentoEspecializadoExigeEspecialista() {
        pacienteExiste();
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(clinico));

        assertThrows(ProfissionalIncompativelException.class,
                () -> service.criar(especializada("CRM1", "Cardiologia")));

        verify(especializadas, never()).save(any());
    }

    @Test
    void atendimentoEspecializadoExigeMesmaEspecialidade() {
        pacienteExiste();
        when(profissionais.findById("CRM2")).thenReturn(Optional.of(cardiologista));

        assertThrows(ProfissionalIncompativelException.class,
                () -> service.criar(especializada("CRM2", "Neurologia")));

        verify(especializadas, never()).save(any());
    }

    @Test
    void naoDevePermitirDoisAtendimentosDoProfissionalNoMesmoHorario() {
        pacienteExiste();
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(clinico));

        Rotina existente = new Rotina(null, new Paciente("99999999999", "Outro", LocalDate.of(1980, 1, 1),
                null, null, null, null), clinico, null, horario, "Outro motivo");
        existente.agendarAtendimento();
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM1"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(existente));

        assertThrows(AtendimentoIndisponivelException.class, () -> service.criar(rotina("CRM1")));

        verify(rotinas, never()).save(any());
    }

    @Test
    void naoDevePermitirDoisAtendimentosSimultaneosDoPaciente() {
        pacienteExiste();
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(clinico));

        Rotina existente = new Rotina(null, paciente, cardiologista, null, horario, "Outro motivo");
        existente.agendarAtendimento();
        when(atendimentos.findByPacienteCpfAndHorarioBetween(
                eq(paciente.getCpf()), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(existente));

        assertThrows(AtendimentoIndisponivelException.class, () -> service.criar(rotina("CRM1")));

        verify(rotinas, never()).save(any());
    }

    @Test
    void atendimentoCanceladoLiberaHorarioDoProfissional() {
        pacienteExiste();
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(clinico));
        when(rotinas.save(any(Rotina.class))).thenAnswer(i -> i.getArgument(0));

        Rotina cancelada = new Rotina(null, paciente, clinico, null, horario, "Cancelada");
        cancelada.agendarAtendimento();
        cancelada.cancelarAtendimento();
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM1"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(cancelada));

        AtendimentoResponse resposta = service.criar(rotina("CRM1"));

        assertEquals(Situacao.AGENDADO, resposta.status());
    }

    @Test
    void emergenciaPodeSerCriadaSemProfissional() {
        pacienteExiste();
        when(emergencias.save(any(Emergencia.class))).thenAnswer(i -> i.getArgument(0));

        AtendimentoResponse resposta = service.criar(new AtendimentoRequest(
                paciente.getCpf(), null, horario, null, "EMERGENCIA", null, null, Prioridade.CRITICA));

        assertEquals("EMERGENCIA", resposta.modalidade());
        assertEquals(Prioridade.CRITICA, resposta.prioridade());
        assertNull(resposta.registroProfissional());
    }

    @Test
    void emergenciaExigePrioridade() {
        pacienteExiste();

        assertThrows(RegraNegocioException.class, () -> service.criar(new AtendimentoRequest(
                paciente.getCpf(), null, horario, null, "EMERGENCIA", null, null, null)));

        verify(emergencias, never()).save(any());
    }

    @Test
    void deveRejeitarModalidadeInvalida() {
        pacienteExiste();

        assertThrows(RegraNegocioException.class, () -> service.criar(new AtendimentoRequest(
                paciente.getCpf(), null, horario, null, "TELECONSULTA", null, null, null)));
    }
}
