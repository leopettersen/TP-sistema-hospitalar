package com.example.PortoesDoCeu.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

@Entity
public class Historico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToMany
    @JoinTable(
            name = "historico_atendimentos",
            joinColumns = @JoinColumn(name = "historico_id"),
            inverseJoinColumns = @JoinColumn(name = "atendimento_id"))
    @OrderColumn(name = "posicao")
    private List<Atendimento> atendimentos = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "historico_informacoes_relevantes",
            joinColumns = @JoinColumn(name = "historico_id"))
    @Column(name = "informacao", nullable = false)
    @OrderColumn(name = "posicao")
    private List<String> informacoes_relevantes = new ArrayList<>();

    protected Historico() {
    }

    public Historico(UUID id) {
        this.id = id;
        this.atendimentos = new ArrayList<>();
        this.informacoes_relevantes = new ArrayList<>();
    }

    public UUID getId() {
        return id;
    }

    public List<Atendimento> getAtendimentos() {
        return atendimentos;
    }

    public void setAtendimentos(List<Atendimento> atendimentos) {
        this.atendimentos = atendimentos == null ? new ArrayList<>() : new ArrayList<>(atendimentos);
    }

    public void adicionarAtendimento(Atendimento atendimento) {
        if (atendimento == null) {
            throw new IllegalArgumentException("O atendimento não pode ser nulo.");
        }
        if (!atendimentos.contains(atendimento)) {
            atendimentos.add(atendimento);
        }
    }

    public List<String> getInformacoes_relevantes() {
        return informacoes_relevantes;
    }

    public void setInformacoes_relevantes(List<String> informacoes_relevantes) {
        this.informacoes_relevantes = informacoes_relevantes == null
                ? new ArrayList<>()
                : new ArrayList<>(informacoes_relevantes);
    }

    public void adicionarInformacaoRelevante(String informacao) {
        if (informacao == null || informacao.isBlank()) {
            throw new IllegalArgumentException("A informação relevante não pode ser vazia.");
        }
        informacoes_relevantes.add(informacao.trim());
    }
}
