package com.example.PortoesDoCeu.model.interfaces;

@FunctionalInterface
public interface Indicador<T, R> {
    R calcular(T fonte);
}
