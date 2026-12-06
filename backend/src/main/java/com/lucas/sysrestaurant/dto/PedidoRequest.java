package com.lucas.sysrestaurant.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoRequest(Ref.Cliente cliente, Ref.Funcionario funcionario) {
}
