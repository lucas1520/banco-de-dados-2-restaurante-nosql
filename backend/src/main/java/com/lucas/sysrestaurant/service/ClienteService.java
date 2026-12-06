package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.ClienteRequest;
import com.lucas.sysrestaurant.dto.ClienteResponse;
import com.lucas.sysrestaurant.dto.ContaClienteResponse;
import com.lucas.sysrestaurant.dto.PagarClienteResponse;
import com.lucas.sysrestaurant.dto.PedidoContaResponse;
import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Mesa;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.MesaRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository repository;
    private final PedidoRepository pedidoRepository;
    private final MesaRepository mesaRepository;
    private final MesaService mesaService;
    private final Mapeador mapeador;

    public ClienteService(ClienteRepository repository, PedidoRepository pedidoRepository,
                          MesaRepository mesaRepository, MesaService mesaService, Mapeador mapeador) {
        this.repository = repository;
        this.pedidoRepository = pedidoRepository;
        this.mesaRepository = mesaRepository;
        this.mesaService = mesaService;
        this.mapeador = mapeador;
    }

    public List<ClienteResponse> findAll() {
        return mapeador.clientes(repository.findAll(Sort.by("idCliente")));
    }

    public ClienteResponse findById(Long id) {
        return mapeador.cliente(buscar(id));
    }

    public ClienteResponse create(ClienteRequest request) {
        Cliente cliente = new Cliente(request.nome(), validarMesa(request), LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        return mapeador.cliente(repository.save(cliente));
    }

    public ClienteResponse update(Long id, ClienteRequest request) {
        Cliente existente = buscar(id);
        existente.setNome(request.nome());
        existente.setIdMesa(validarMesa(request));
        return mapeador.cliente(repository.save(existente));
    }

    public void delete(Long id) {
        buscar(id);
        if (pedidoRepository.existsByIdCliente(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cliente possui pedidos e não pode ser excluído: " + id);
        }
        repository.deleteById(id);
    }

    public ContaClienteResponse conta(Long id) {
        Cliente cliente = buscar(id);
        List<PedidoContaResponse> pedidos = mapeador.contas(pedidoRepository.findByIdClienteOrderByIdPedido(id));
        BigDecimal total = pedidos.stream()
                .map(PedidoContaResponse::valorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ContaClienteResponse(mapeador.cliente(cliente), pedidos, total);
    }

    @Transactional
    public PagarClienteResponse pagar(Long id) {
        Cliente cliente = buscar(id);
        Mesa mesa = cliente.getIdMesa() == null ? null : mesaService.bloquear(cliente.getIdMesa());

        if (Boolean.TRUE.equals(cliente.getPago())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cliente já pagou a conta: " + id);
        }
        if (pedidoRepository.existsByIdClienteAndEntregueFalse(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cliente possui pedidos que ainda não foram entregues: " + id);
        }

        BigDecimal total = subtotal(pedidoRepository.findByIdClienteOrderByIdPedido(id));
        cliente.setPago(true);
        repository.save(cliente);

        boolean mesaLiberada = false;
        long pendentes = 0;
        if (mesa != null) {
            pendentes = repository.countByIdMesaAndPagoFalseAndIdClienteNot(mesa.getIdMesa(), id);
            if (pendentes == 0) {
                mesa.setDisponivel(true);
                mesaRepository.save(mesa);
                mesaLiberada = true;
            }
        }
        return new PagarClienteResponse(mapeador.cliente(cliente), total,
                mesaLiberada, (int) pendentes);
    }

    private Cliente buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado: " + id));
    }

    private Long validarMesa(ClienteRequest request) {
        if (request.mesa() == null || request.mesa().idMesa() == null) {
            return null;
        }
        Long idMesa = request.mesa().idMesa();
        if (!mesaRepository.existsById(idMesa)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mesa não encontrado: " + idMesa);
        }
        return idMesa;
    }

    private BigDecimal subtotal(List<Pedido> pedidos) {
        return pedidos.stream()
                .flatMap(p -> p.getItens().stream())
                .map((ItemPedido i) -> i.getPrecoUnitario().multiply(BigDecimal.valueOf(i.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record Pagamento(Cliente cliente, BigDecimal total, boolean mesaLiberada, int pendentes) {
    }
}
