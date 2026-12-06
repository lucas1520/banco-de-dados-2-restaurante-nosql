package com.lucas.sysrestaurant.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClienteRequest(String nome, Ref.Mesa mesa) {
}
