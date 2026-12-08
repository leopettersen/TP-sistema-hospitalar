
package com.example.PortoesDoCeu.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.request.InternacaoRequest;
import com.example.PortoesDoCeu.dto.response.InternacaoResponse;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.QuartoSemVagasException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Historico;
import com.example.PortoesDoCeu.model.Internacao;
import com.example.PortoesDoCeu.model.Paciente;
import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.repository.HistoricoRepository;
import com.example.PortoesDoCeu.repository.InternacaoRepository;
import com.example.PortoesDoCeu.repository.PacienteRepository;
import com.example.PortoesDoCeu.repository.QuartoRepository;
import com.example.PortoesDoCeu.model.Filtros;
import com.example.PortoesDoCeu.model.interfaces.Filtro;
import com.example.PortoesDoCeu.model.Profissional;
import com.example.PortoesDoCeu.repository.ProfissionalRepository;


@Service
public class InternacaoService {

    private final InternacaoRepository internacaoRepository;
    private final PacienteRepository pacienteRepository;
    private final QuartoRepository quartoRepository;
    private final HistoricoRepository historicoRepository;
    private final ProfissionalRepository profissionalRepository;

    public InternacaoService(
            InternacaoRepository internacaoRepository,
            PacienteRepository pacienteRepository,
            QuartoRepository quartoRepository,
            HistoricoRepository historicoRepository,
            ProfissionalRepository profissionalRepository) {

        this.internacaoRepository = internacaoRepository;
        this.pacienteRepository = pacienteRepository;
        this.quartoRepository = quartoRepository;
        this.historicoRepository = historicoRepository;
        this.profissionalRepository = profissionalRepository;
    }

    @Transactional
    public InternacaoResponse internar(InternacaoRequest request) {

        Paciente paciente = pacienteRepository
                .buscarPorCpfComBloqueio(request.cpfPaciente())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Paciente não encontrado: " + request.cpfPaciente()));

        if (internacaoRepository.existsByPacienteCpfAndDataAltaEfetivaIsNull(
                paciente.getCpf())) {
            throw new RegraNegocioException(
                    "Paciente já possui internação ativa.");
        }

        Profissional profissional = profissionalRepository
        .findById(request.registroProfissional())
        .orElseThrow(() -> new EntityNotFoundException(
                "Profissional não encontrado: " + request.registroProfissional()));

        Quarto quarto = quartoRepository
                .buscarPorNumeroComBloqueio(request.numeroQuarto())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + request.numeroQuarto()));

        if (!quarto.temVaga()) {
            throw new QuartoSemVagasException(
                    "O quarto " + quarto.getNumero()
                            + " não possui vagas disponíveis.");
        }

        Internacao internacao = new Internacao(
                paciente,
                profissional,
                request.observacoes(),
                LocalDateTime.now(),
                quarto,
                request.altaPrevista());

        internacao.internar();

        Internacao internacaoSalva = internacaoRepository.save(internacao);
        registrarNoHistorico(paciente, internacaoSalva);

        return toResponse(internacaoSalva);
    }

    @Transactional(readOnly = true)
    public InternacaoResponse buscar(UUID id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<InternacaoResponse> listarAtivas() {
        return listar(true, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public List<InternacaoResponse> listar(
            Boolean ativa,
            LocalDateTime de,
            LocalDateTime ate,
            Integer numeroQuarto,
            String cpfPaciente) {

        if (de != null && ate != null && de.isAfter(ate)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final.");
        }

        boolean somenteAtivas = ativa == null || ativa;
        Filtro<Internacao> daSituacao = i -> somenteAtivas ? i.estaAtiva() : !i.estaAtiva();
        Filtro<Internacao> doQuarto = i -> numeroQuarto == null
                || (i.getQuarto() != null && i.getQuarto().getNumero() == numeroQuarto);

        return internacaoRepository.findAll().stream()
                .filter(daSituacao)
                .filter(Filtros.porPeriodo(de, ate))
                .filter(doQuarto)
                .filter(Filtros.porPaciente(cpfPaciente))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InternacaoResponse> listarPorPaciente(String cpf) {
        return internacaoRepository
                .findByPacienteCpfAndDataAltaEfetivaIsNull(cpf)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Retorna o histórico completo do paciente, incluindo internações
     * ativas e encerradas.
     */
    @Transactional(readOnly = true)
    public List<InternacaoResponse> listarHistoricoPorPaciente(String cpf) {

        Paciente paciente = pacienteRepository.findById(cpf)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Paciente não encontrado: " + cpf));

        if (paciente.getHistoricoiD() != null) {
            Historico historico = historicoRepository
                    .findById(paciente.getHistoricoiD())
                    .orElse(null);

            if (historico != null) {
                List<InternacaoResponse> registros =
                        historico.getAtendimentos().stream()
                                .filter(Internacao.class::isInstance)
                                .map(Internacao.class::cast)
                                .sorted((a, b) -> b.getDataEntrada()
                                        .compareTo(a.getDataEntrada()))
                                .map(this::toResponse)
                                .toList();

                if (!registros.isEmpty()) {
                    return registros;
                }
            }
        }

        return internacaoRepository
                .findByPacienteCpfOrderByHorarioDesc(cpf)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public InternacaoResponse registrarAlta(
            UUID id,
            LocalDateTime dataAltaEfetiva) {

        Internacao internacao = buscarEntidade(id);
        int numeroQuarto = internacao.getQuarto().getNumero();

        quartoRepository.buscarPorNumeroComBloqueio(numeroQuarto)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + numeroQuarto));

        internacao.registrarAlta(dataAltaEfetiva);

        return toResponse(internacao);
    }

    @Transactional
    public InternacaoResponse transferirQuarto(
            UUID id,
            int novoNumeroQuarto) {

        Internacao internacao = buscarEntidade(id);
        int numeroQuartoAtual = internacao.getQuarto().getNumero();

        if (numeroQuartoAtual == novoNumeroQuarto) {
            throw new IllegalArgumentException(
                    "O paciente já está neste quarto.");
        }

        // Bloqueia os dois quartos na mesma ordem para evitar disputa circular.
        int primeiroNumero = Math.min(numeroQuartoAtual, novoNumeroQuarto);
        int segundoNumero = Math.max(numeroQuartoAtual, novoNumeroQuarto);

        Quarto primeiroQuarto = quartoRepository
                .buscarPorNumeroComBloqueio(primeiroNumero)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + primeiroNumero));

        Quarto segundoQuarto = quartoRepository
                .buscarPorNumeroComBloqueio(segundoNumero)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + segundoNumero));

        Quarto novoQuarto = novoNumeroQuarto == primeiroNumero
                ? primeiroQuarto
                : segundoQuarto;

        if (!novoQuarto.temVaga()) {
            throw new QuartoSemVagasException(
                    "O quarto " + novoQuarto.getNumero()
                            + " não possui vagas disponíveis.");
        }

        internacao.transferirQuarto(novoQuarto);

        return toResponse(internacao);
    }

    private void registrarNoHistorico(
            Paciente paciente,
            Internacao internacao) {

        Historico historico = null;

        if (paciente.getHistoricoiD() != null) {
            historico = historicoRepository
                    .findById(paciente.getHistoricoiD())
                    .orElse(null);
        }

        if (historico == null) {
            historico = historicoRepository.save(new Historico(null));
            paciente.setHistoricoiD(historico.getId());
            pacienteRepository.save(paciente);
        }

        historico.adicionarAtendimento(internacao);
        historicoRepository.save(historico);
    }

    private Internacao buscarEntidade(UUID id) {
        return internacaoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Internação não encontrada: " + id));
    }

    private InternacaoResponse toResponse(Internacao internacao) {

        Paciente paciente = internacao.getPaciente();
        Quarto quarto = internacao.getQuarto();

        return new InternacaoResponse(
                internacao.getId(),
                paciente != null ? paciente.getCpf() : null,
                paciente != null ? paciente.getNome() : null,
                internacao.getProfissional() != null
                        ? internacao.getProfissional().getRegistro()
                        : null,
                quarto.getNumero(),
                quarto.getTipoQuarto(),
                quarto.getSituacao(),
                internacao.getDataEntrada(),
                internacao.getAltaPrevista(),
                internacao.getDataAltaEfetiva(),
                internacao.getObservacoes(),
                internacao.estaAtiva());
    }
}
