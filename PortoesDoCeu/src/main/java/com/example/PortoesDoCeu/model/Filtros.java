package com.example.PortoesDoCeu.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Function;

import com.example.PortoesDoCeu.model.enums.Situacao;
import com.example.PortoesDoCeu.model.interfaces.Filtro;
import com.example.PortoesDoCeu.util.CpfUtils;

public final class Filtros {

    private Filtros() {
    }

    public static Filtro<Atendimento> porPeriodo(LocalDateTime de, LocalDateTime ate) {
        return a -> {
            if (de == null && ate == null) {
                return true;
            }
            LocalDateTime horario = a.getHorario();
            return horario != null
                    && (de == null || !horario.isBefore(de))
                    && (ate == null || !horario.isAfter(ate));
        };
    }

    public static Filtro<Atendimento> porPaciente(String cpf) {
        String digitos = CpfUtils.somenteDigitos(cpf);
        return a -> digitos == null
                || (a.getPaciente() != null
                && digitos.equals(CpfUtils.somenteDigitos(a.getPaciente().getCpf())));
    }

    public static Filtro<Atendimento> porProfissional(String registro) {
        String r = registro == null || registro.isBlank() ? null : registro.trim();
        return a -> r == null
                || (a.getProfissional() != null && r.equals(a.getProfissional().getRegistro()));
    }

    public static Filtro<Atendimento> porSituacao(Situacao situacao) {
        return a -> situacao == null || a.getSituacao() == situacao;
    }

    /** Filtro genérico: compara o valor extraído do objeto com o esperado. */
    public static <T, V> Filtro<T> porValor(V esperado, Function<T, V> extrator) {
        return t -> esperado == null || Objects.equals(esperado, extrator.apply(t));
    }

    public static Filtro<Paciente> nomeContem(String nome) {
        String n = nome == null || nome.isBlank() ? null : nome.trim().toLowerCase();
        return p -> n == null
                || (p.getNome() != null && p.getNome().toLowerCase().contains(n));
    }

    public static Filtro<Paciente> cpfContem(String cpf) {
        String digitos = CpfUtils.somenteDigitos(cpf);
        return p -> {
            if (digitos == null) {
                return true;
            }
            String cpfPaciente = CpfUtils.somenteDigitos(p.getCpf());
            return cpfPaciente != null && cpfPaciente.contains(digitos);
        };
    }
}