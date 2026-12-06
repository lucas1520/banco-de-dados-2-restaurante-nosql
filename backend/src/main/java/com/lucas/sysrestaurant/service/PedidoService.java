package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.PedidoRequest;
import com.lucas.sysrestaurant.dto.PedidoResponse;
import com.lucas.sysrestaurant.dto.Ref;
import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.Funcionario;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.FuncionarioRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository repository;
    private final ClienteRepository clienteRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ItemPedidoService itemPedidoService;
    private final Mapeador mapeador;

    public PedidoService(PedidoRepository repository, ClienteRepository clienteRepository,
                         FuncionarioRepository funcionarioRepository, ItemPedidoService itemPedidoService,
                         Mapeador mapeador) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.itemPedidoService = itemPedidoService;
        this.mapeador = mapeador;
    }

    public List<PedidoResponse> findAll() {
        return mapeador.pedidos(repository.findAll(Sort.by("idPedido")));
    }

    public PedidoResponse findById(Long id) {
        return mapeador.pedido(buscar(id));
    }

    public PedidoResponse create(PedidoRequest request) {
        if (request.cliente() == null || request.cliente().idCliente() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cliente é obrigatório");
        }

        // NoSql
        Long idCliente = request.cliente().idCliente();
        Cliente cliente = clienteRepository.findById(idCliente).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado: " + idCliente));
        // ---

        if (Boolean.TRUE.equals(cliente.getPago())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cliente já pagou a conta, não é possível criar pedido: " + idCliente);
        }

        //NoSql
        Funcionario funcionario = buscarFuncionario(request.funcionario());

        Pedido pedidoSalvo = repository.save(new Pedido(false, idCliente, funcionario.getMatricula()));

        return mapeador.pedido(pedidoSalvo);
        // ---
    }

    public PedidoResponse update(Long id, PedidoRequest request) {
        Pedido existente = buscar(id);
        if (Boolean.TRUE.equals(existente.getEntregue())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pedido já foi entregue, não é possível editar: " + id);
        }
        existente.setMatricula(buscarFuncionario(request.funcionario()).getMatricula());

        return mapeador.pedido(repository.save(existente));
    }

    @Transactional
    public void delete(Long id) {
        Pedido pedido = buscar(id);
        if (Boolean.TRUE.equals(pedido.getEntregue())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Pedido já foi entregue, não é possível excluir: " + id);
        }
        itemPedidoService.removerItensDoPedido(pedido);
        repository.deleteById(id);
    }

    public PedidoResponse entregar(Long id) {
        Pedido pedido = buscar(id);
        if (Boolean.TRUE.equals(pedido.getEntregue())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pedido já foi entregue: " + id);
        }
        if (pedido.getItens().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pedido não possui itens: " + id);
        }
        pedido.setEntregue(true);
        return mapeador.pedido(repository.save(pedido));
    }

    private Pedido buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado: " + id));
    }

    private Funcionario buscarFuncionario(Ref.Funcionario informado) {
        if (informado == null || informado.matricula() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Funcionário é obrigatório");
        }

        Funcionario funcionario = funcionarioRepository.findById(informado.matricula()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Funcionário não encontrado: " + informado.matricula()));

        if (Boolean.FALSE.equals(funcionario.getAtivo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Funcionário inativo, não pode ser responsável por pedido: " + funcionario.getNome());
        }

        return funcionario;
    }
}
