package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.ClientePedidosResponse;
import com.lucas.sysrestaurant.dto.DiaDemandaResponse;
import com.lucas.sysrestaurant.dto.IngredienteUsoResponse;
import com.lucas.sysrestaurant.dto.LucroResponse;
import com.lucas.sysrestaurant.dto.PedidoContaResponse;
import com.lucas.sysrestaurant.dto.PedidosFuncionarioResponse;
import com.lucas.sysrestaurant.dto.PratoQuantidadeResponse;
import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.ComposicaoPrato;
import com.lucas.sysrestaurant.model.Funcionario;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.FuncionarioRepository;
import com.lucas.sysrestaurant.repository.IngredienteRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RelatorioService {

    private static final int TOP = 3;

    private final FuncionarioRepository funcionarioRepository;
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final IngredienteRepository ingredienteRepository;
    private final Mapeador mapeador;

    public RelatorioService(FuncionarioRepository funcionarioRepository, PedidoRepository pedidoRepository,
                            ClienteRepository clienteRepository, IngredienteRepository ingredienteRepository,
                            Mapeador mapeador) {
        this.funcionarioRepository = funcionarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.mapeador = mapeador;
    }

    public PedidosFuncionarioResponse pedidosDoFuncionario(Long matricula, LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        Funcionario funcionario = funcionarioRepository.findById(matricula)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Funcionario não encontrado: " + matricula));

        List<Long> idsClientes = clienteRepository
                .findByChegadaNoPeriodo(inicio.atStartOfDay(),
                        fim.plusDays(1).atStartOfDay())
                .stream().map(Cliente::getIdCliente).toList();
        List<Pedido> pedidos = pedidoRepository.findByMatriculaAndIdClienteInOrderByIdPedido(matricula, idsClientes);

        Map<Long, List<PedidoContaResponse>> pedidosPorCliente = mapeador.contas(pedidos).stream()
                .collect(Collectors.groupingBy(p -> p.pedido().cliente().idCliente(), LinkedHashMap::new,
                        Collectors.toList()));

        List<ClientePedidosResponse> clientes = pedidosPorCliente.values().stream()
                .map(contas -> new ClientePedidosResponse(contas.get(0).pedido().cliente(), contas))
                .sorted(Comparator.comparing((ClientePedidosResponse c) -> c.cliente().dataChegada())
                        .thenComparing(c -> c.cliente().idCliente()))
                .toList();
        return new PedidosFuncionarioResponse(funcionario, inicio, fim, clientes);
    }

    public LucroResponse lucro(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        List<Cliente> pagos = clienteRepository.findPagosByChegadaNoPeriodo(
                inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay());
        List<Pedido> pedidos = pedidosDosClientes(pagos);

        Map<Long, Prato> pratos = mapeador.pratosDosPedidos(pedidos);
        Map<Long, Ingrediente> ingredientes = ingredientesPorId();
        BigDecimal bruto = BigDecimal.ZERO;
        BigDecimal custo = BigDecimal.ZERO;
        for (Pedido pedido : pedidos) {
            for (ItemPedido item : pedido.getItens()) {
                BigDecimal quantidade = BigDecimal.valueOf(item.getQuantidade());
                bruto = bruto.add(item.getPrecoUnitario().multiply(quantidade));
                for (ComposicaoPrato c : pratos.get(item.getIdPrato()).getComposicao()) {
                    BigDecimal preco = ingredientes.get(c.getIdIngrediente()).getPreco();
                    custo = custo.add(c.getQuantidade().multiply(preco).multiply(quantidade));
                }
            }
        }
        bruto = bruto.setScale(2, RoundingMode.HALF_UP);
        custo = custo.setScale(2, RoundingMode.HALF_UP);
        return new LucroResponse(inicio, fim, pagos.size(), bruto, custo, bruto.subtract(custo));
    }

    public List<DiaDemandaResponse> demanda(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        List<Cliente> clientes = clienteRepository.findByChegadaNoPeriodo(
                inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay());
        Map<Long, LocalDate> diaDoCliente = clientes.stream()
                .collect(Collectors.toMap(Cliente::getIdCliente, c -> c.getDataChegada().toLocalDate()));
        Map<LocalDate, Long> clientesPorDia = clientes.stream()
                .collect(Collectors.groupingBy(c -> c.getDataChegada().toLocalDate(), Collectors.counting()));

        List<Pedido> pedidos = pedidosDosClientes(clientes);
        Map<LocalDate, List<ItemPedido>> itensPorDia = new LinkedHashMap<>();
        for (Pedido pedido : pedidos) {
            itensPorDia.computeIfAbsent(diaDoCliente.get(pedido.getIdCliente()), d -> new ArrayList<>())
                    .addAll(pedido.getItens());
        }
        Map<Long, Prato> pratos = mapeador.pratosDosPedidos(pedidos);
        Map<Long, Ingrediente> ingredientes = ingredientesPorId();

        return clientesPorDia.entrySet().stream()
                .map(e -> {
                    List<ItemPedido> itens = itensPorDia.getOrDefault(e.getKey(), List.of());
                    return new DiaDemandaResponse(e.getKey(), e.getValue().intValue(),
                            pratosMaisPedidos(itens, pratos), ingredientesMaisUsados(itens, pratos, ingredientes));
                })
                .sorted(Comparator.comparingInt(DiaDemandaResponse::clientes).reversed()
                        .thenComparing(DiaDemandaResponse::dia))
                .toList();
    }

    private List<Pedido> pedidosDosClientes(List<Cliente> clientes) {
        return pedidoRepository.findByIdClienteInOrderByIdPedido(clientes.stream().map(Cliente::getIdCliente).toList());
    }

    private List<PratoQuantidadeResponse> pratosMaisPedidos(List<ItemPedido> itens, Map<Long, Prato> pratos) {
        return PratoQuantidadeResponse.agrupar(itens, pratos).stream()
                .sorted(Comparator.comparingInt(PratoQuantidadeResponse::quantidade).reversed()
                        .thenComparing(PratoQuantidadeResponse::nome))
                .limit(TOP)
                .toList();
    }

    private List<IngredienteUsoResponse> ingredientesMaisUsados(List<ItemPedido> itens, Map<Long, Prato> pratos,
                                                                 Map<Long, Ingrediente> ingredientes) {
        Map<Long, IngredienteUsoResponse> uso = new LinkedHashMap<>();
        for (ItemPedido item : itens) {
            BigDecimal quantidade = BigDecimal.valueOf(item.getQuantidade());
            for (ComposicaoPrato c : pratos.get(item.getIdPrato()).getComposicao()) {
                Ingrediente ingrediente = ingredientes.get(c.getIdIngrediente());
                BigDecimal usado = c.getQuantidade().multiply(quantidade);
                uso.merge(ingrediente.getIdIngrediente(),
                        new IngredienteUsoResponse(ingrediente.getIdIngrediente(), ingrediente.getNome(), usado),
                        (a, b) -> new IngredienteUsoResponse(a.idIngrediente(), a.nome(), a.quantidade().add(b.quantidade())));
            }
        }
        return uso.values().stream()
                .sorted(Comparator.comparing(IngredienteUsoResponse::quantidade).reversed()
                        .thenComparing(IngredienteUsoResponse::nome))
                .limit(TOP)
                .toList();
    }

    private Map<Long, Ingrediente> ingredientesPorId() {
        return Mapeador.porId(ingredienteRepository.findAll(), Ingrediente::getIdIngrediente);
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Período inválido: a data final é anterior à data inicial");
        }
    }
}
