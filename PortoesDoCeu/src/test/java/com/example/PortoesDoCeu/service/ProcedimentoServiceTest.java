package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.PortoesDoCeu.dto.request.ProcedimentoRequest;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Cirurgiao;
import com.example.PortoesDoCeu.model.Clinico;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Periodo;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.SalaCirurgica;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.ProcedimentoCirurgicoRepository;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;
import com.example.PortoesDoCeu.repository.SalaCirurgicaRepository;

@ExtendWith(MockitoExtension.class)
class ProcedimentoServiceTest {

    @Mock
    private ProcedimentoCirurgicoRepository procedimentos;

    @Mock
    private PacienteRepository pacientes;

    @Mock
    private ProfissionalRepository profissionais;

    @Mock
    private SalaCirurgicaRepository salas;

    @Mock
    private AtendimentoRepository atendimentos;

    private ProcedimentoService service;
    private Paciente paciente;
    private Cirurgiao cirurgiao;
    private SalaCirurgica sala;
    private LocalDateTime inicio;

    @BeforeEach
    void configurar() {
        service = new ProcedimentoService(
                procedimentos, pacientes, profissionais, salas,
                new DisponibilidadeService(atendimentos));

        paciente = new Paciente("12345678900", "Paciente de teste",
                LocalDate.of(1990, 1, 1), null, null, null, null);
        cirurgiao = new Cirurgiao("CRM9", "Dr. Carlos", null, null, null, TipoCirurgia.CARDIACA);
        sala = new SalaCirurgica(1, 2);
        inicio = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);
    }

    private ProcedimentoRequest pedido(TipoCirurgia tipo, int numeroSala, LocalDateTime horario) {
        return new ProcedimentoRequest(
                paciente.getCpf(), "CRM9", "Cirurgia de teste", tipo, horario,
                numeroSala, 120, null, null, null);
    }

    private void entidadesExistem() {
        when(pacientes.findById(paciente.getCpf())).thenReturn(Optional.of(paciente));
        when(profissionais.findById("CRM9")).thenReturn(Optional.of(cirurgiao));
    }

    private ProcedimentoCirurgico procedimentoAgendado() {
        ProcedimentoCirurgico p = new ProcedimentoCirurgico(
                UUID.randomUUID(), paciente, cirurgiao, "Cirurgia",
                sala, new Periodo(inicio, inicio.plusHours(2)), TipoCirurgia.CARDIACA);
        p.agendar();
        return p;
    }

    // ---------- criação ----------

    @Test
    void deveAgendarProcedimentoReservandoASala() {
        entidadesExistem();
        when(salas.findById(1)).thenReturn(Optional.of(sala));
        when(procedimentos.save(any(ProcedimentoCirurgico.class))).thenAnswer(i -> i.getArgument(0));

        ProcedimentoResponse resposta = service.criar(pedido(TipoCirurgia.CARDIACA, 1, inicio));

        assertEquals(StatusProcedimento.AGENDADO, resposta.status());
        assertEquals(1, resposta.salaCirurgica());
        assertEquals(inicio.plusHours(2), resposta.dataHoraFimPrevista());
        assertEquals(1, sala.getReservas().size());
    }

    @Test
    void deveCriarASalaQuandoElaAindaNaoExiste() {
        entidadesExistem();
        when(salas.findById(5)).thenReturn(Optional.empty());
        when(salas.save(any(SalaCirurgica.class))).thenAnswer(i -> i.getArgument(0));
        when(procedimentos.save(any(ProcedimentoCirurgico.class))).thenAnswer(i -> i.getArgument(0));

        ProcedimentoResponse resposta = service.criar(pedido(TipoCirurgia.CARDIACA, 5, inicio));

        assertEquals(5, resposta.salaCirurgica());
        verify(salas).save(any(SalaCirurgica.class));
    }

    @Test
    void procedimentoExigeCirurgiao() {
        when(pacientes.findById(paciente.getCpf())).thenReturn(Optional.of(paciente));
        when(profissionais.findById("CRM9"))
                .thenReturn(Optional.of(new Clinico("CRM9", "Dra. Ana", null, null, null)));

        assertThrows(ProfissionalIncompativelException.class,
                () -> service.criar(pedido(TipoCirurgia.CARDIACA, 1, inicio)));

        verify(procedimentos, never()).save(any());
    }

    @Test
    void tipoDeCirurgiaDeveCorresponderAAreaDoCirurgiao() {
        entidadesExistem();

        assertThrows(ProfissionalIncompativelException.class,
                () -> service.criar(pedido(TipoCirurgia.NEUROLOGICA, 1, inicio)));

        verify(procedimentos, never()).save(any());
    }

    @Test
    void naoDeveAgendarQuandoASalaJaEstaReservadaNoPeriodo() {
        entidadesExistem();
        sala.reservar(new Periodo(inicio.plusHours(1), inicio.plusHours(3)));
        when(salas.findById(1)).thenReturn(Optional.of(sala));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criar(pedido(TipoCirurgia.CARDIACA, 1, inicio)));

        verify(procedimentos, never()).save(any());
    }

    @Test
    void salaReservadaEmOutroHorarioNaoBloqueia() {
        entidadesExistem();
        sala.reservar(new Periodo(inicio.plusHours(2), inicio.plusHours(4)));
        when(salas.findById(1)).thenReturn(Optional.of(sala));
        when(procedimentos.save(any(ProcedimentoCirurgico.class))).thenAnswer(i -> i.getArgument(0));

        ProcedimentoResponse resposta = service.criar(pedido(TipoCirurgia.CARDIACA, 1, inicio));

        assertEquals(StatusProcedimento.AGENDADO, resposta.status());
        assertEquals(2, sala.getReservas().size());
    }

    @Test
    void naoDeveAgendarQuandoOCirurgiaoJaTemAtendimentoNoPeriodo() {
        entidadesExistem();
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM9"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(procedimentoAgendado()));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criar(pedido(TipoCirurgia.CARDIACA, 2, inicio.plusHours(1))));

        verify(procedimentos, never()).save(any());
    }

    @Test
    void naoDeveAgendarQuandoOPacienteJaTemAtendimentoNoPeriodo() {
        when(pacientes.findById(paciente.getCpf())).thenReturn(Optional.of(paciente));
        when(profissionais.findById("CRM9")).thenReturn(Optional.of(cirurgiao));
        when(atendimentos.findByPacienteCpfAndHorarioBetween(
                eq(paciente.getCpf()), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(procedimentoAgendado()));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criar(pedido(TipoCirurgia.CARDIACA, 2, inicio.plusHours(1))));

        verify(procedimentos, never()).save(any());
    }

    @Test
    void deveIniciarEConcluirProcedimento() {
        ProcedimentoCirurgico p = procedimentoAgendado();
        when(procedimentos.findById(p.getId())).thenReturn(Optional.of(p));

        assertEquals(StatusProcedimento.EM_ANDAMENTO, service.transicionar(p.getId(), "INICIAR").status());
        assertEquals(StatusProcedimento.CONCLUIDO, service.transicionar(p.getId(), "concluir").status());
    }

    @Test
    void cancelarProcedimentoLiberaASala() {
        ProcedimentoCirurgico p = procedimentoAgendado();
        when(procedimentos.findById(p.getId())).thenReturn(Optional.of(p));

        ProcedimentoResponse resposta = service.transicionar(p.getId(), "CANCELAR");

        assertEquals(StatusProcedimento.CANCELADO, resposta.status());
        assertEquals(0, sala.getReservas().size());
    }

    @Test
    void naoDeveConcluirProcedimentoQueNaoFoiIniciado() {
        ProcedimentoCirurgico p = procedimentoAgendado();
        when(procedimentos.findById(p.getId())).thenReturn(Optional.of(p));

        assertThrows(IllegalStateException.class, () -> service.transicionar(p.getId(), "CONCLUIR"));
    }

    @Test
    void naoDeveCancelarProcedimentoEmAndamento() {
        ProcedimentoCirurgico p = procedimentoAgendado();
        p.iniciar();
        when(procedimentos.findById(p.getId())).thenReturn(Optional.of(p));

        assertThrows(IllegalStateException.class, () -> service.transicionar(p.getId(), "CANCELAR"));
    }

    @Test
    void deveRejeitarAcaoInvalida() {
        ProcedimentoCirurgico p = procedimentoAgendado();
        when(procedimentos.findById(p.getId())).thenReturn(Optional.of(p));

        assertThrows(RegraNegocioException.class, () -> service.transicionar(p.getId(), "PAUSAR"));
    }
}