package com.example.PortoesDoCeu.controller.api;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.PortoesDoCeu.service.IndicadorService;

@RestController
@RequestMapping("/api/indicadores")
public class IndicadorController {

    private final IndicadorService indicadorService;

    public IndicadorController(IndicadorService indicadorService) {
        this.indicadorService = indicadorService;
    }

    @GetMapping("/atendimentos-por-modalidade")
    public Map<String, Long> contarAtendimentosPorModalidade() {
        return indicadorService.contarAtendimentosPorModalidade();
    }
}