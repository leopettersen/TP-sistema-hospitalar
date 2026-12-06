package com.example.PortoesDoCeu.controller.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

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

import com.example.PortoesDoCeu.dto.request.ProcedimentoRequest;
import com.example.PortoesDoCeu.dto.request.TransicaoProcedimentoRequest;
import com.example.PortoesDoCeu.dto.response.ProcedimentoResponse;
import com.example.PortoesDoCeu.model.enums.StatusProcedimento;
import com.example.PortoesDoCeu.service.ProcedimentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/procedimentos")
public class ProcedimentoController {

    private final ProcedimentoService service;

    public ProcedimentoController(ProcedimentoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProcedimentoResponse> criar(
            @Valid @RequestBody ProcedimentoRequest request) {

        ProcedimentoResponse response = service.criar(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public List<ProcedimentoResponse> listar(
            @RequestParam(required = false) StatusProcedimento status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    public ProcedimentoResponse buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @GetMapping("/paciente/{cpf}")
    public List<ProcedimentoResponse> listarPorPaciente(@PathVariable String cpf) {
        return service.listarPorPaciente(cpf);
    }

    @PatchMapping("/{id}/status")
    public ProcedimentoResponse transicionar(
            @PathVariable UUID id,
            @Valid @RequestBody TransicaoProcedimentoRequest request) {

        return service.transicionar(id, request.acao());
    }
}
