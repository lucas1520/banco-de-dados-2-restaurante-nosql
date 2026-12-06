package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.AbrirMesaRequest;
import com.lucas.sysrestaurant.dto.ClienteResponse;
import com.lucas.sysrestaurant.dto.PedidoContaResponse;
import com.lucas.sysrestaurant.dto.PratoQuantidadeResponse;
import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Mesa;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.MesaRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class MesaService {

    private final MesaRepository repository;
    private final ClienteRepository clienteRepository;
    private final PedidoRepository pedidoRepository;
    private final MongoTemplate mongo;
    private final Mapeador mapeador;

    public MesaService(MesaRepository repository, ClienteRepository clienteRepository,
                       PedidoRepository pedidoRepository, MongoTemplate mongo, Mapeador mapeador) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.pedidoRepository = pedidoRepository;
        this.mongo = mongo;
        this.mapeador = mapeador;
    }

    public List<Mesa> findAll() {
        return repository.findAll(Sort.by("idMesa"));
    }

    public Mesa findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mesa não encontrado: " + id));
    }

    public Mesa create(Mesa mesa) {
        mesa.setIdMesa(null);
        mesa.setVersao(null);
        mesa.setDisponivel(true);
        return repository.save(mesa);
    }

    public Mesa update(Long id, Mesa mesa) {
        Mesa existente = findById(id);
        mesa.setIdMesa(id);
        mesa.setVersao(existente.getVersao());
        return repository.save(mesa);
    }

    public void delete(Long id) {
        findById(id);
        if (clienteRepository.existsByIdMesa(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mesa possui clientes e não pode ser excluída: " + id);
        }
        repository.deleteById(id);
    }

    public List<PratoQuantidadeResponse> pratosDaMesa(Long idMesa) {
        List<Pedido> pedidos = pedidosEmAberto(idMesa);
        List<ItemPedido> itens = pedidos.stream().flatMap(p -> p.getItens().stream()).toList();
        return PratoQuantidadeResponse.agrupar(itens, mapeador.pratosDosPedidos(pedidos));
    }

    public List<PedidoContaResponse> pedidosDaMesa(Long idMesa) {
        return mapeador.contas(pedidosEmAberto(idMesa));
    }

    @Transactional
    public ClienteResponse abrirMesa(Long id, AbrirMesaRequest request) {
        if (request == null || request.nomeCliente() == null || request.nomeCliente().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome do cliente é obrigatório");
        }
        Mesa mesa = bloquear(id);
        Cliente novo = clienteRepository.save(new Cliente(request.nomeCliente().trim(), id, LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS)));
        mesa.setDisponivel(false);
        repository.save(mesa);
        return mapeador.cliente(novo);
    }

    public Mesa bloquear(Long idMesa) {
        UpdateResult resultado = mongo.updateFirst(Query.query(Criteria.where("idMesa").is(idMesa)),
                new Update().inc("versao", 1), Mesa.class);
        if (resultado.getMatchedCount() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mesa não encontrado: " + idMesa);
        }
        return findById(idMesa);
    }

    private List<Pedido> pedidosEmAberto(Long idMesa) {
        findById(idMesa);
        List<Long> clientes = clienteRepository.findByIdMesaAndPagoFalse(idMesa).stream()
                .map(Cliente::getIdCliente)
                .toList();
        return pedidoRepository.findByIdClienteInOrderByIdPedido(clientes);
    }
}
