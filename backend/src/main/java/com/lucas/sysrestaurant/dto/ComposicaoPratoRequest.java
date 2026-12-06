package com.lucas.sysrestaurant.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ComposicaoPratoRequest(Ref.Prato prato, Ref.Ingrediente ingrediente, BigDecimal quantidade) {
}
