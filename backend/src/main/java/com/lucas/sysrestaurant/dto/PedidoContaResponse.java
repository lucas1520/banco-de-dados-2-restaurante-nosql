package com.lucas.sysrestaurant.dto;

import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Prato;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public record PedidoContaResponse(PedidoResponse pedido, List<ItemPedidoResponse> itens, BigDecimal valorTotal,
                                  int tempoPrepMinutos) {

    public static PedidoContaResponse de(PedidoResponse pedido, List<ItemPedido> itens, Map<Long, Prato> pratos) {
        List<ItemPedido> ordenados = itens.stream()
                .sorted(Comparator.comparing(ItemPedido::getIdPrato))
                .toList();
        BigDecimal valorTotal = ordenados.stream()
                .map(i -> i.getPrecoUnitario().multiply(BigDecimal.valueOf(i.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int tempo = ordenados.stream()
                .mapToInt(i -> {
                    Integer tempoPrep = pratos.get(i.getIdPrato()).getTempoPrep();
                    return (tempoPrep == null ? 0 : tempoPrep) * i.getQuantidade();
                })
                .sum();
        List<ItemPedidoResponse> respostas = ordenados.stream()
                .map(i -> new ItemPedidoResponse(pedido, pratos.get(i.getIdPrato()), i.getQuantidade(),
                        i.getPrecoUnitario()))
                .toList();
        return new PedidoContaResponse(pedido, respostas, valorTotal, tempo);
    }
}
