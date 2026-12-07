package com.example.PortoesDoCeu.controller.api;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.example.PortoesDoCeu.dto.request.AtendimentoRequest;
import com.example.PortoesDoCeu.dto.request.TransicaoAtendimentoRequest;
import com.example.PortoesDoCeu.dto.response.AtendimentoResponse;
import com.example.PortoesDoCeu.model.enums.EstagioEmergencia;
import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.service.AtendimentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/atendimentos")
public class AtendimentoController {
    private final AtendimentoService service;

    public AtendimentoController(AtendimentoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AtendimentoResponse> criar(@Valid @RequestBody AtendimentoRequest r) {
        AtendimentoResponse c = service.criar(r);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(c.id()).toUri();
        return ResponseEntity.created(uri).body(c);
    }

    @GetMapping
    public List<AtendimentoResponse> listar(
            @RequestParam(required = false) Situacao status,
            @RequestParam(required = false) String modalidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime ate,
            @RequestParam(required = false) String cpfPaciente,
            @RequestParam(required = false) String registroProfissional,
            @RequestParam(required = false) EstagioEmergencia estagio,
            @RequestParam(required = false) String ordenarPor) {
        return service.listar(status, modalidade, de, ate, cpfPaciente, registroProfissional, estagio, ordenarPor);
    }

    @GetMapping("/{id}")
    public AtendimentoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PatchMapping("/{id}/status")
    public AtendimentoResponse transicionar(@PathVariable UUID id, @Valid @RequestBody TransicaoAtendimentoRequest r) {
        return service.transicionar(id, r.acao());
    }
}
