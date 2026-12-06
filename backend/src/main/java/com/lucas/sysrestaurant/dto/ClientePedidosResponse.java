package com.lucas.sysrestaurant.dto;

import java.util.List;

public record ClientePedidosResponse(ClienteResponse cliente, List<PedidoContaResponse> pedidos) {
}
