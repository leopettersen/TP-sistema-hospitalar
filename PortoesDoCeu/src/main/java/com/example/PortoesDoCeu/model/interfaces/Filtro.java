package com.example.PortoesDoCeu.model.interfaces;

import java.util.function.Predicate;

@FunctionalInterface
public interface Filtro<T> extends Predicate<T> {
}
