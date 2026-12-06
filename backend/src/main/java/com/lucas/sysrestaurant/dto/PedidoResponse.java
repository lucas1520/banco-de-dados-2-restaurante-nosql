package com.lucas.sysrestaurant.dto;

import com.lucas.sysrestaurant.model.Funcionario;

public record PedidoResponse(Long idPedido, Boolean entregue, ClienteResponse cliente, Funcionario funcionario) {
}
