package com.example.PortoesDoCeu.controller.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.example.PortoesDoCeu.dto.request.PacienteRequest;
import com.example.PortoesDoCeu.dto.response.PacienteAtendimentosResponse;
import com.example.PortoesDoCeu.dto.response.PacienteResponse;
import com.example.PortoesDoCeu.service.AtendimentoService;
import com.example.PortoesDoCeu.service.InternacaoService;
import com.example.PortoesDoCeu.service.PacienteService;
import com.example.PortoesDoCeu.service.ProcedimentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pacientes")
public class PacienteController {
    private final PacienteService service;
    private final AtendimentoService atendimentoService;
    private final ProcedimentoService procedimentoService;
    private final InternacaoService internacaoService;

    public PacienteController(PacienteService service, AtendimentoService atendimentoService,
            ProcedimentoService procedimentoService, InternacaoService internacaoService) {
        this.service = service;
        this.atendimentoService = atendimentoService;
        this.procedimentoService = procedimentoService;
        this.internacaoService = internacaoService;
    }

    @PostMapping
    public ResponseEntity<PacienteResponse> criar(@Valid @RequestBody PacienteRequest r) {
        PacienteResponse p = service.criar(r);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{cpf}").buildAndExpand(p.cpf()).toUri();
        return ResponseEntity.created(uri).body(p);
    }

    @GetMapping
    public List<PacienteResponse> listar(@RequestParam(required = false) String nome, @RequestParam(required = false) String cpf) {
        return service.listar(nome, cpf);
    }

    @GetMapping("/{cpf}")
    public PacienteResponse buscar(@PathVariable String cpf) {
        return service.buscar(cpf);
    }

    @GetMapping("/{cpf}/atendimentos")
    public PacienteAtendimentosResponse atendimentos(@PathVariable String cpf) {
        return new PacienteAtendimentosResponse(
                atendimentoService.listar(null, null, null, null, cpf, null, null, null),
                procedimentoService.listarPorPaciente(cpf),
                internacaoService.listarHistoricoPorPaciente(cpf));
    }

    @PutMapping("/{cpf}")
    public PacienteResponse atualizar(@PathVariable String cpf, @Valid @RequestBody PacienteRequest r) {
        return service.atualizar(cpf, r);
    }

    @DeleteMapping("/{cpf}")
    public ResponseEntity<Void> excluir(@PathVariable String cpf) {
        service.excluir(cpf);
        return ResponseEntity.noContent().build();
    }
}
