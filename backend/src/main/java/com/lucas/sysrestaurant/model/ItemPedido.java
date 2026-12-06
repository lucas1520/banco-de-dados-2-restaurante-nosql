package com.lucas.sysrestaurant.model;

import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;

public class ItemPedido {

    @Indexed
    private Long idPrato;

    private Integer quantidade;

    private BigDecimal precoUnitario;

    public ItemPedido() {
    }

    public ItemPedido(Long idPrato, Integer quantidade, BigDecimal precoUnitario) {
        this.idPrato = idPrato;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
    }

    public Long getIdPrato() {
        return idPrato;
    }

    public void setIdPrato(Long idPrato) {
        this.idPrato = idPrato;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }

    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    public void setPrecoUnitario(BigDecimal precoUnitario) {
        this.precoUnitario = precoUnitario;
    }
}
