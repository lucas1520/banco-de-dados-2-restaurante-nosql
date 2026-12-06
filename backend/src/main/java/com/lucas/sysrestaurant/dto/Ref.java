package com.lucas.sysrestaurant.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class Ref {

    private Ref() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Mesa(Long idMesa) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Cliente(Long idCliente) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Funcionario(Long matricula) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Prato(Long idPrato) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Ingrediente(Long idIngrediente) {
    }
}
