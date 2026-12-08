package com.example.PortoesDoCeu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import com.example.PortoesDoCeu.dto.request.InternacaoRequest;
import com.example.PortoesDoCeu.dto.response.InternacaoResponse;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Historico;
import com.example.PortoesDoCeu.model.Internacao;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;
import com.example.PortoesDoCeu.repository.HistoricoRepository;
import com.example.PortoesDoCeu.repository.InternacaoRepository;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.QuartoRepository;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.model.Clinico;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;

@ExtendWith(MockitoExtension.class)
class InternacaoServiceTest {

    @Mock
    private InternacaoRepository internacoes;

    @Mock
    private ProfissionalRepository profissionais;

    @Mock
    private PacienteRepository pacientes;

    @Mock
    private QuartoRepository quartos;

    @Mock
    private HistoricoRepository historicos;

    private InternacaoService service;
    private Paciente paciente;
    private Quarto quarto;
    private Clinico profissional;

    @BeforeEach
    void configurar() {
        service = new InternacaoService(internacoes, pacientes, quartos, historicos, profissionais);
        paciente = new Paciente(
                "12345678900",
                "Paciente de teste",
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                null);
        quarto = new Quarto(201, 2, SituacaoQuarto.LIVRE, TipoQuarto.ENFERMARIA);
        profissional = new Clinico("CRM1", "Dra. Ana", null, null, null);
    }

    @Test
    void naoDevePermitirInternacoesSimultaneasDoMesmoPaciente() {
        when(pacientes.buscarPorCpfComBloqueio(paciente.getCpf()))
                .thenReturn(Optional.of(paciente));
        when(internacoes.existsByPacienteCpfAndDataAltaEfetivaIsNull(paciente.getCpf()))
                .thenReturn(false, true);
        when(quartos.buscarPorNumeroComBloqueio(201)).thenReturn(Optional.of(quarto));
        when(internacoes.save(any(Internacao.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
        when(historicos.save(any(Historico.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
        when(profissionais.findById("CRM1")).thenReturn(Optional.of(profissional));

        InternacaoResponse primeira = service.internar(
                new InternacaoRequest(
                        paciente.getCpf(),
                        "CRM1",
                        201,
                        "Primeira internação",
                        LocalDate.now().plusDays(2)));

        assertTrue(primeira.ativa());
        assertEquals("CRM1", primeira.registroProfissional());
        assertEquals(1, quarto.getOcupacaoAtual());

        assertThrows(RegraNegocioException.class, () -> service.internar(
                new InternacaoRequest(
                        paciente.getCpf(),
                        "CRM1",
                        201,
                        "Primeira internação",
                        LocalDate.now().plusDays(2))));

        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void altaDeveLiberarOLeitoEManterInternacaoNoHistorico() {
        LocalDateTime entrada = LocalDateTime.now().minusDays(2);
        LocalDateTime saida = LocalDateTime.now();
        UUID id = UUID.randomUUID();
        Internacao internacao = new Internacao(
                id,
                paciente,
                null,
                "Internação para teste",
                entrada,
                quarto,
                saida.toLocalDate().plusDays(1));
        internacao.internar();

        when(internacoes.findById(id)).thenReturn(Optional.of(internacao));
        when(quartos.buscarPorNumeroComBloqueio(201)).thenReturn(Optional.of(quarto));

        InternacaoResponse resposta = service.registrarAlta(id, saida);

        assertFalse(resposta.ativa());
        assertEquals(saida, resposta.dataAlta());
        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.EM_LIMPEZA, quarto.getSituacao());
        assertEquals(entrada, resposta.horario());
        assertEquals(201, resposta.numeroQuarto());
    }

    @Test
    void historicoDeveRegistrarEntradaSaidaEQuartoDaInternacao() {
        LocalDateTime entrada = LocalDateTime.now().minusDays(3);
        LocalDateTime saida = LocalDateTime.now().minusDays(1);
        UUID id = UUID.randomUUID();
        Internacao internacao = new Internacao(
                id,
                paciente,
                null,
                "Internação histórica",
                entrada,
                quarto,
                saida.toLocalDate());
        internacao.internar();

        Historico historico = new Historico(UUID.randomUUID());
        historico.adicionarAtendimento(internacao);
        paciente.setHistoricoiD(historico.getId());

        when(internacoes.findById(id)).thenReturn(Optional.of(internacao));
        when(quartos.buscarPorNumeroComBloqueio(201)).thenReturn(Optional.of(quarto));
        when(pacientes.findById(paciente.getCpf())).thenReturn(Optional.of(paciente));
        when(historicos.findById(historico.getId())).thenReturn(Optional.of(historico));

        service.registrarAlta(id, saida);
        List<InternacaoResponse> registros = service.listarHistoricoPorPaciente(paciente.getCpf());

        assertEquals(1, registros.size());
        assertEquals(entrada, registros.get(0).horario());
        assertEquals(saida, registros.get(0).dataAlta());
        assertEquals(201, registros.get(0).numeroQuarto());
        assertFalse(registros.get(0).ativa());
    }

    @Test
    void naoDeveInternarComProfissionalInexistente() {
        when(pacientes.buscarPorCpfComBloqueio(paciente.getCpf()))
                .thenReturn(Optional.of(paciente));
        when(internacoes.existsByPacienteCpfAndDataAltaEfetivaIsNull(paciente.getCpf()))
                .thenReturn(false);
        when(profissionais.findById("CRM-X")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.internar(
                new InternacaoRequest(
                        paciente.getCpf(),
                        "CRM-X",
                        201,
                        "Sem profissional",
                        LocalDate.now().plusDays(2))));

        assertEquals(0, quarto.getOcupacaoAtual());
        }
}
