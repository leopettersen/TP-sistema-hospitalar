package com.example.PortoesDoCeu.service;

import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.PortoesDoCeu.dto.request.QuartoRequest;
import com.example.PortoesDoCeu.dto.response.QuartoResponse;
import com.example.PortoesDoCeu.exception.EntityNotFoundException;
import com.example.PortoesDoCeu.exception.RegraNegocioException;
import com.example.PortoesDoCeu.model.Quarto;
import com.example.PortoesDoCeu.model.enums.SituacaoQuarto;
import com.example.PortoesDoCeu.model.enums.TipoQuarto;
import com.example.PortoesDoCeu.repository.InternacaoRepository;
import com.example.PortoesDoCeu.repository.QuartoRepository;

@Service
public class QuartoService {

    private final QuartoRepository quartos;
    private final InternacaoRepository internacoes;

    public QuartoService(QuartoRepository quartos, InternacaoRepository internacoes) {
        this.quartos = quartos;
        this.internacoes = internacoes;
    }

    @Transactional
    public QuartoResponse criar(QuartoRequest request) {
        if (quartos.existsById(request.numero())) {
            throw new RegraNegocioException(
                    "Já existe um quarto com o número " + request.numero() + ".");
        }

        Quarto quarto = new Quarto(
                request.numero(),
                request.capacidadeMaxima(),
                request.situacao(),
                request.tipoQuarto(),
                request.andar());

        return resposta(quartos.save(quarto));
    }

    @Transactional(readOnly = true)
    public List<QuartoResponse> listar(
            SituacaoQuarto situacao,
            TipoQuarto tipo,
            Integer andar,
            Boolean disponivel) {

        Predicate<Quarto> criterios = quarto ->
                (situacao == null || quarto.getSituacao() == situacao)
                && (tipo == null || quarto.getTipoQuarto() == tipo)
                && (andar == null || andar.equals(quarto.getAndar()))
                && (disponivel == null || quarto.temVaga() == disponivel);

        return quartos.findAll().stream()
                .filter(criterios)
                .map(this::resposta)
                .toList();
    }

    /**
     * Consulta quartos aptos a receber pacientes usando Predicate, uma
     * interface funcional que permite trocar o critério de seleção.
     */
    @Transactional(readOnly = true)
    public List<QuartoResponse> listarDisponiveis(TipoQuarto tipo) {
        List<Quarto> candidatos = tipo == null
                ? quartos.findAll()
                : quartos.findByTipoQuarto(tipo);

        Predicate<Quarto> possuiVagaParaInternacao = Quarto::temVaga;

        return candidatos.stream()
                .filter(possuiVagaParaInternacao)
                .map(this::resposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuartoResponse buscar(int numero) {
        return resposta(entidade(numero));
    }

    @Transactional
    public QuartoResponse atualizar(int numero, QuartoRequest request) {
        if (numero != request.numero()) {
            throw new RegraNegocioException(
                    "O número informado na URL deve ser igual ao número do quarto.");
        }

        Quarto quarto = quartos.buscarPorNumeroComBloqueio(numero)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + numero));

        quarto.setCapacidadeMaxima(request.capacidadeMaxima());
        quarto.setTipoQuarto(request.tipoQuarto());
        quarto.setAndar(request.andar());
        quarto.setSituacao(request.situacao());

        return resposta(quarto);
    }

    @Transactional
    public void excluir(int numero) {
        Quarto quarto = entidadeComBloqueio(numero);

        if (quarto.getOcupacaoAtual() > 0) {
            throw new RegraNegocioException(
                    "Não é possível excluir um quarto com internações ativas.");
        }
        if (internacoes.existsByQuartoNumero(numero)) {
            throw new RegraNegocioException(
                    "Não é possível excluir quarto que possui histórico de internações.");
        }

        quartos.delete(quarto);
    }

    @Transactional
    public QuartoResponse concluirLimpeza(int numero) {
        Quarto quarto = entidadeComBloqueio(numero);
        quarto.terminarLimpeza();
        return resposta(quarto);
    }

    @Transactional
    public QuartoResponse iniciarManutencao(int numero) {
        Quarto quarto = entidadeComBloqueio(numero);
        quarto.iniciarManutencao();
        return resposta(quarto);
    }

    @Transactional
    public QuartoResponse concluirManutencao(int numero) {
        Quarto quarto = entidadeComBloqueio(numero);
        quarto.terminarManutencao();
        return resposta(quarto);
    }

    private Quarto entidade(int numero) {
        return quartos.findById(numero)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + numero));
    }

    private Quarto entidadeComBloqueio(int numero) {
        return quartos.buscarPorNumeroComBloqueio(numero)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quarto não encontrado: " + numero));
    }

    private QuartoResponse resposta(Quarto quarto) {
        return new QuartoResponse(
                quarto.getNumero(),
                quarto.getCapacidadeMaxima(),
                quarto.getOcupacaoAtual(),
                quarto.getLeitosDisponiveis(),
                quarto.getAndar(),
                quarto.getTipoQuarto(),
                quarto.getSituacao());
    }
}
