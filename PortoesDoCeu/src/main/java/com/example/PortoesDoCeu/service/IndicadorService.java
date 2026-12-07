
package com.example.PortoesDoCeu.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.PortoesDoCeu.model.Atendimento;
import com.example.PortoesDoCeu.model.ProcedimentoCirurgico;
import com.example.PortoesDoCeu.repository.AtendimentoRepository;

@Service
public class IndicadorService {

    private final AtendimentoRepository atendimentoRepository;

    public IndicadorService(AtendimentoRepository atendimentoRepository) {
        this.atendimentoRepository = atendimentoRepository;
    }

    public Map<String, Long> contarAtendimentosPorModalidade() {
        return atendimentoRepository.findAll()
                .stream()
                .collect(Collectors.groupingBy(
                        atendimento -> {
                            if (atendimento instanceof ProcedimentoCirurgico) {
                                return "Procedimento Cirúrgico";
                            }

                            return atendimento.getClass().getSimpleName();
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }
}
