package com.lucas.sysrestaurant.dto;

import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.Prato;
import java.math.BigDecimal;

public record ComposicaoPratoResponse(Prato prato, Ingrediente ingrediente, BigDecimal quantidade) {
}
