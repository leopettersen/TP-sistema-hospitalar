package com.example.PortoesDoCeu.model;

import java.util.Comparator;

import com.example.PortoesDoCeu.model.interfaces.Ordenacao;

public class OrdenacaoEmergenciaPorPrioridade implements Ordenacao<Emergencia> {
    @Override
    public int compare(Emergencia a, Emergencia b) {
        int p = Integer.compare(b.getPrioridade().ordinal(), a.getPrioridade().ordinal());
        if (p != 0) return p;
        return Comparator.comparing(Atendimento::getHorario, Comparator.nullsLast(Comparator.naturalOrder())).compare(a, b);
    }
}
