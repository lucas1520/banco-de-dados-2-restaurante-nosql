package com.lucas.sysrestaurant.model;

import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;

public class ComposicaoPrato {

    @Indexed
    private Long idIngrediente;

    private BigDecimal quantidade;

    public ComposicaoPrato() {
    }

    public ComposicaoPrato(Long idIngrediente, BigDecimal quantidade) {
        this.idIngrediente = idIngrediente;
        this.quantidade = quantidade;
    }

    public Long getIdIngrediente() {
        return idIngrediente;
    }

    public void setIdIngrediente(Long idIngrediente) {
        this.idIngrediente = idIngrediente;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }
}
