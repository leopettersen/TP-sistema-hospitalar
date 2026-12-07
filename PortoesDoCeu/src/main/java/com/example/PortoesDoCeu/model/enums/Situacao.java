package com.example.PortoesDoCeu.model.enums;

public enum Situacao {
    AGENDADO,
    EM_ANDAMENTO,
    CONCLUIDO,
    CANCELADO,
    NAO_COMPARECEU,
    CONFIRMADO;

    public boolean podeMudarPara(Situacao destino) {
        if (this == AGENDADO) {
            return destino == CONFIRMADO || destino == CANCELADO;
        }
        if (this == CONFIRMADO) {
            return destino == EM_ANDAMENTO || destino == CANCELADO || destino == NAO_COMPARECEU;
        }
        if (this == EM_ANDAMENTO) {
            return destino == CONCLUIDO;
        }
        return false;
    }
}
