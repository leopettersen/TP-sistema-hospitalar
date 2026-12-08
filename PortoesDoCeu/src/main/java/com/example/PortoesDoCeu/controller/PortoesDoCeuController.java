package com.example.PortoesDoCeu.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortoesDoCeuController {

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/pacientes")
    public String pacientes() {
        return "pacientes";
    }

    @GetMapping("/profissionais")
    public String profissionais() {
        return "profissionais";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/agenda")
    public String agenda() {
        return "agenda";
    }

    @GetMapping("/internacoes")
    public String internacoes() {
        return "internacoes";
    }

    @GetMapping("/quartos")
    public String quartos() {
        return "quartos";
    }

    @GetMapping("/procedimentos")
    public String procedimentos() {
        return "procedimentos";
    }

    @GetMapping("/atendimentos")
    public String atendimentos() {
        return "atendimentos";
    }

    @GetMapping("/sobre-nos")
    public String sobreNos() {
        return "sobre-nos";
    }
}