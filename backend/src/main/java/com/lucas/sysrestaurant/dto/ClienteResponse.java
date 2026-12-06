package com.lucas.sysrestaurant.dto;

import com.lucas.sysrestaurant.model.Mesa;
import java.time.LocalDateTime;

public record ClienteResponse(Long idCliente, String nome, Boolean pago, LocalDateTime dataChegada, Mesa mesa) {
}
