
package com.example.PortoesDoCeu.controller.api;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.PortoesDoCeu.dto.response.IndicadoresResponse;
import com.example.PortoesDoCeu.service.IndicadorService;

@RestController
@RequestMapping("/api/indicadores")
public class IndicadorController {

    private final IndicadorService indicadorService;

    public IndicadorController(IndicadorService indicadorService) {
        this.indicadorService = indicadorService;
    }

    @GetMapping
    public IndicadoresResponse calcular(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime de,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime ate) {

        return indicadorService.calcular(de, ate);
    }

    @GetMapping("/atendimentos-por-modalidade")
    public Map<String, Long> contarAtendimentosPorModalidade() {
        return indicadorService.contarAtendimentosPorModalidade();
    }
}
