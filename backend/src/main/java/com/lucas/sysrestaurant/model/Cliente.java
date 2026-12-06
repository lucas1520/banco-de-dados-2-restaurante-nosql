package com.lucas.sysrestaurant.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document("clientes")
public class Cliente {

    @Id
    private Long idCliente;

    private String nome;

    private Boolean pago = false;

    @Indexed
    private LocalDateTime dataChegada;

    @Indexed
    private Long idMesa;

    public Cliente() {
    }

    public Cliente(String nome, Long idMesa, LocalDateTime dataChegada) {
        this.nome = nome;
        this.idMesa = idMesa;
        this.pago = false;
        this.dataChegada = dataChegada;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Long idCliente) {
        this.idCliente = idCliente;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Boolean getPago() {
        return pago;
    }

    public void setPago(Boolean pago) {
        this.pago = pago;
    }

    public LocalDateTime getDataChegada() {
        return dataChegada;
    }

    public void setDataChegada(LocalDateTime dataChegada) {
        this.dataChegada = dataChegada;
    }

    public Long getIdMesa() {
        return idMesa;
    }

    public void setIdMesa(Long idMesa) {
        this.idMesa = idMesa;
    }
}
