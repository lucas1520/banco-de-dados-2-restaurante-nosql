package com.lucas.sysrestaurant.dto;

import java.math.BigDecimal;

public record PagarClienteResponse(ClienteResponse cliente, BigDecimal total, boolean mesaLiberada,
                                   int clientesPendentesNaMesa) {
}
