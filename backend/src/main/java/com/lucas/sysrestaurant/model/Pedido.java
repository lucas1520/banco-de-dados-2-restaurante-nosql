package com.lucas.sysrestaurant.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document("pedidos")
public class Pedido {

    @Id
    private Long idPedido;

    private Boolean entregue;

    @Indexed
    private Long idCliente;

    @Indexed
    private Long matricula;

    private List<ItemPedido> itens = new ArrayList<>();

    public Pedido() {
    }

    public Pedido(Boolean entregue, Long idCliente, Long matricula) {
        this.entregue = entregue;
        this.idCliente = idCliente;
        this.matricula = matricula;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Long idPedido) {
        this.idPedido = idPedido;
    }

    public Boolean getEntregue() {
        return entregue;
    }

    public void setEntregue(Boolean entregue) {
        this.entregue = entregue;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Long idCliente) {
        this.idCliente = idCliente;
    }

    public Long getMatricula() {
        return matricula;
    }

    public void setMatricula(Long matricula) {
        this.matricula = matricula;
    }

    public List<ItemPedido> getItens() {
        return itens;
    }

    public void setItens(List<ItemPedido> itens) {
        this.itens = itens;
    }
}
