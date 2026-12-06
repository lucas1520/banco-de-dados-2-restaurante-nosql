package com.lucas.sysrestaurant.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("mesa")
public class Mesa {

    @Id
    private Long idMesa;

    @JsonIgnore
    private Long versao;

    private Boolean disponivel;

    private Integer cadeiras;

    public Mesa() {
    }

    public Mesa(Boolean disponivel, Integer cadeiras) {
        this.disponivel = disponivel;
        this.cadeiras = cadeiras;
    }

    public Long getIdMesa() {
        return idMesa;
    }

    public void setIdMesa(Long idMesa) {
        this.idMesa = idMesa;
    }

    public Boolean getDisponivel() {
        return disponivel;
    }

    public void setDisponivel(Boolean disponivel) {
        this.disponivel = disponivel;
    }

    public Integer getCadeiras() {
        return cadeiras;
    }

    public void setCadeiras(Integer cadeiras) {
        this.cadeiras = cadeiras;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }
}
