package com.lucas.sysrestaurant.dto;

import java.math.BigDecimal;
import java.util.List;

public record ContaClienteResponse(ClienteResponse cliente, List<PedidoContaResponse> pedidos, BigDecimal total) {
}
