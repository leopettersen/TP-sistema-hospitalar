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

import com.example.PortoesDoCeu.dto.request.ConsultaRequest;
import com.example.PortoesDoCeu.dto.request.TransicaoConsultaRequest;
import com.example.PortoesDoCeu.dto.response.ConsultaResponse;
import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.service.ConsultaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/consultas")
public class ConsultaController {
    private final ConsultaService service;

    public ConsultaController(ConsultaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ConsultaResponse> criar(@Valid @RequestBody ConsultaRequest r) {
        ConsultaResponse c = service.criar(r);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(c.id()).toUri();
        return ResponseEntity.created(uri).body(c);
    }

    @GetMapping
    public List<ConsultaResponse> listar(
            @RequestParam(required = false) Situacao status,
            @RequestParam(required = false) String modalidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime ate,
            @RequestParam(required = false) String cpfPaciente,
            @RequestParam(required = false) String registroProfissional) {
        return service.listar(status, modalidade, de, ate, cpfPaciente, registroProfissional);
    }

    @GetMapping("/{id}")
    public ConsultaResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @PatchMapping("/{id}/status")
    public ConsultaResponse transicionar(@PathVariable UUID id, @Valid @RequestBody TransicaoConsultaRequest r) {
        return service.transicionar(id, r.acao());
    }
}
