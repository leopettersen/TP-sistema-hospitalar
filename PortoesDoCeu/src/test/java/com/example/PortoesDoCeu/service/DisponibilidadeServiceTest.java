package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.PortoesDoCeu.exception.AtendimentoIndisponivelException;
import com.example.PortoesDoCeu.model.Cirurgiao;
import com.example.PortoesDoCeu.model.Clinico;
import com.example.PortoesDoCeu.model.Emergencia;
import com.example.PortoesDoCeu.model.Internacao;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Periodo;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.model.Rotina;
import com.example.PortoesDoCeu.model.SalaCirurgica;
import com.example.PortoesDoCeu.model.enums.Prioridade;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

@ExtendWith(MockitoExtension.class)
class DisponibilidadeServiceTest {

    @Mock
    private AtendimentoRepository atendimentos;

    private DisponibilidadeService service;
    private Paciente paciente;
    private Clinico clinico;
    private LocalDateTime base;

    @BeforeEach
    void configurar() {
        service = new DisponibilidadeService(atendimentos);
        paciente = new Paciente("12345678900", "Paciente de teste",
                LocalDate.of(1990, 1, 1), null, null, null, null);
        clinico = new Clinico("CRM1", "Dra. Ana", null, null, null);
        base = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
    }

    private Rotina consultaAgendada(LocalDateTime horario) {
        Rotina rotina = new Rotina(null, paciente, clinico, null, horario, "Retorno");
        rotina.agendarAtendimento();
        return rotina;
    }

    private void profissionalTem(Rotina... existentes) {
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM1"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(existentes));
    }

    @Test
    void deveAceitarQuandoNaoHaConflito() {
        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void naoDevePermitirDoisAtendimentosDoProfissionalNoMesmoHorario() {
        profissionalTem(consultaAgendada(base));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.validar(paciente, clinico, base));
    }

    @Test
    void naoDevePermitirDoisAtendimentosDoPacienteNoMesmoHorario() {
        when(atendimentos.findByPacienteCpfAndHorarioBetween(
                eq(paciente.getCpf()), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(consultaAgendada(base)));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.validar(paciente, clinico, base));
    }

    @Test
    void deveBloquearQuandoHaSobreposicaoParcial() {
        profissionalTem(consultaAgendada(base));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.validar(paciente, clinico, base.plusMinutes(15)));
    }

    @Test
    void deveLiberarQuandoNovoAtendimentoComecaNoFimDoAnterior() {
        profissionalTem(consultaAgendada(base));

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base.plusMinutes(30)));
    }

    @Test
    void consultaCanceladaNaoBloqueiaHorario() {
        Rotina cancelada = consultaAgendada(base);
        cancelada.cancelarAtendimento();
        profissionalTem(cancelada);

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void consultaComNaoComparecimentoNaoBloqueiaHorario() {
        Rotina faltou = consultaAgendada(base);
        faltou.confirmarAtendimento();
        faltou.desistiuAtendimento();
        profissionalTem(faltou);

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void consultaConcluidaNaoBloqueiaHorario() {
        Rotina concluida = consultaAgendada(base);
        concluida.confirmarAtendimento();
        concluida.comecarAtendimento();
        concluida.concluirAtendimento();
        profissionalTem(concluida);

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void emergenciaConcluidaNaoBloqueiaHorario() {
        Emergencia emergencia = new Emergencia(null, paciente, clinico, null, base, Prioridade.ALTA);
        emergencia.iniciarAtendimento();
        emergencia.concluirAtendimento();
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM1"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(emergencia));

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void emergenciaAguardandoBloqueiaHorario() {
        Emergencia emergencia = new Emergencia(null, paciente, clinico, null, base, Prioridade.CRITICA);
        when(atendimentos.findByProfissionalRegistroAndHorarioBetween(
                eq("CRM1"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(emergencia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.validar(paciente, clinico, base));
    }

    @Test
    void emergenciaSemProfissionalNaoValidaAgendaDoProfissional() {
        assertDoesNotThrow(() -> service.validar(paciente, null, base));

        verify(atendimentos, never()).findByProfissionalRegistroAndHorarioBetween(
                any(), any(), any());
    }

    @Test
    void internacaoNaoBloqueiaHorarioDoPaciente() {
        Quarto quarto = new Quarto(201, 2, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);
        Internacao internacao = new Internacao(
                paciente, null, "InternaÃ§Ã£o", base.minusHours(2), quarto, base.toLocalDate().plusDays(2));
        when(atendimentos.findByPacienteCpfAndHorarioBetween(
                eq(paciente.getCpf()), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(internacao));

        assertDoesNotThrow(() -> service.validar(paciente, clinico, base));
    }

    @Test
    void procedimentoLongoBloqueiaPacienteDuranteTodaADuracao() {
        Cirurgiao cirurgiao = new Cirurgiao("CRM9", "Dr. Carlos", null, null, null, TipoCirurgia.CARDIACA);
        Periodo periodo = new Periodo(base, base.plusHours(3));
        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico(
                UUID.randomUUID(), paciente, cirurgiao, "Cirurgia", new SalaCirurgica(1, 2),
                periodo, TipoCirurgia.CARDIACA);
        cirurgia.agendar();
        when(atendimentos.findByPacienteCpfAndHorarioBetween(
                eq(paciente.getCpf()), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.validar(paciente, clinico, base.plusHours(2)));
    }
}