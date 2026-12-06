package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.ClienteResponse;
import com.lucas.sysrestaurant.dto.ItemPedidoResponse;
import com.lucas.sysrestaurant.dto.PedidoContaResponse;
import com.lucas.sysrestaurant.dto.PedidoResponse;
import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.Funcionario;
import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Mesa;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.FuncionarioRepository;
import com.lucas.sysrestaurant.repository.MesaRepository;
import com.lucas.sysrestaurant.repository.PratoRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

@Component
public class Mapeador {

    private final MesaRepository mesaRepository;
    private final ClienteRepository clienteRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final PratoRepository pratoRepository;

    public Mapeador(MesaRepository mesaRepository, ClienteRepository clienteRepository,
                    FuncionarioRepository funcionarioRepository, PratoRepository pratoRepository) {
        this.mesaRepository = mesaRepository;
        this.clienteRepository = clienteRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.pratoRepository = pratoRepository;
    }

    public ClienteResponse cliente(Cliente cliente) {
        return clientes(List.of(cliente)).get(0);
    }

    public List<ClienteResponse> clientes(Collection<Cliente> clientes) {
        Map<Long, Mesa> mesas = porId(mesaRepository.findAllById(ids(clientes, Cliente::getIdMesa)), Mesa::getIdMesa);

        return clientes.stream()
                .map(c -> new ClienteResponse(c.getIdCliente(), c.getNome(), c.getPago(), c.getDataChegada(), c.getIdMesa() == null ? null : mesas.get(c.getIdMesa())))
                .toList();
    }

    public PedidoResponse pedido(Pedido pedido) {
        return pedidos(List.of(pedido)).get(0);
    }

    public List<PedidoResponse> pedidos(Collection<Pedido> pedidos) {
        Map<Long, ClienteResponse> clientes = clientesPorId(ids(pedidos, Pedido::getIdCliente));
        Map<Long, Funcionario> funcionarios = porId(funcionarioRepository.findAllById(ids(pedidos, Pedido::getMatricula)), Funcionario::getMatricula);

        return pedidos.stream()
                .map(p -> new PedidoResponse(p.getIdPedido(), p.getEntregue(), clientes.get(p.getIdCliente()), funcionarios.get(p.getMatricula())))
                .toList();
    }

    public ItemPedidoResponse item(Pedido pedido, ItemPedido item) {
        Prato prato = pratoRepository.findById(item.getIdPrato()).orElseThrow();
        return new ItemPedidoResponse(pedido(pedido), prato, item.getQuantidade(), item.getPrecoUnitario());
    }

    public List<PedidoContaResponse> contas(Collection<Pedido> pedidos) {
        List<PedidoResponse> respostas = pedidos(pedidos);
        Map<Long, Prato> pratos = pratosDosPedidos(pedidos);
        List<PedidoContaResponse> contas = new ArrayList<>();
        int i = 0;
        for (Pedido pedido : pedidos) {
            contas.add(PedidoContaResponse.de(respostas.get(i++), pedido.getItens(), pratos));
        }
        return contas;
    }

    public Map<Long, Prato> pratosDosPedidos(Collection<Pedido> pedidos) {
        Set<Long> ids = new LinkedHashSet<>();
        pedidos.forEach(p -> p.getItens().forEach(i -> ids.add(i.getIdPrato())));
        return porId(pratoRepository.findAllById(ids), Prato::getIdPrato);
    }

    public Map<Long, ClienteResponse> clientesPorId(Collection<Long> ids) {
        List<ClienteResponse> respostas = clientes(clienteRepository.findAllById(ids));
        Map<Long, ClienteResponse> mapa = new LinkedHashMap<>();
        respostas.forEach(c -> mapa.put(c.idCliente(), c));
        return mapa;
    }

    private static <T> Set<Long> ids(Collection<T> itens, Function<T, Long> id) {
        Set<Long> ids = new LinkedHashSet<>();
        itens.stream().map(id).filter(Objects::nonNull).forEach(ids::add);
        return ids;
    }

    public static <T> Map<Long, T> porId(Iterable<T> itens, Function<T, Long> id) {
        Map<Long, T> mapa = new LinkedHashMap<>();
        itens.forEach(i -> mapa.put(id.apply(i), i));
        return mapa;
    }
}
