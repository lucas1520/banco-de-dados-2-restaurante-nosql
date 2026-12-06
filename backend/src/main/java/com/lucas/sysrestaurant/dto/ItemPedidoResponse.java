package com.lucas.sysrestaurant.dto;

import com.lucas.sysrestaurant.model.Prato;
import java.math.BigDecimal;

public record ItemPedidoResponse(PedidoResponse pedido, Prato prato, Integer quantidade, BigDecimal precoUnitario) {
}
