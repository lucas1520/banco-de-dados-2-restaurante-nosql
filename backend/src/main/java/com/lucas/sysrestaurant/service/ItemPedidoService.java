package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.AdicionarItemRequest;
import com.lucas.sysrestaurant.dto.AlterarItemRequest;
import com.lucas.sysrestaurant.dto.ItemPedidoResponse;
import com.lucas.sysrestaurant.model.ComposicaoPrato;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.ItemPedido;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.repository.IngredienteRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import com.lucas.sysrestaurant.repository.PratoRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ItemPedidoService {

    private final PedidoRepository pedidoRepository;
    private final PratoRepository pratoRepository;
    private final IngredienteRepository ingredienteRepository;
    private final MongoTemplate mongo;
    private final Mapeador mapeador;

    public ItemPedidoService(PedidoRepository pedidoRepository, PratoRepository pratoRepository,
                             IngredienteRepository ingredienteRepository, MongoTemplate mongo, Mapeador mapeador) {
        this.pedidoRepository = pedidoRepository;
        this.pratoRepository = pratoRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.mongo = mongo;
        this.mapeador = mapeador;
    }

    @Transactional
    public ItemPedidoResponse adicionarItem(Long idPedido, AdicionarItemRequest request) {
        if (request.idPrato() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prato é obrigatório");
        }

        Pedido pedidoAtual = buscarPedidoEditavel(idPedido);
        validarQuantidade(request.quantidade());

        Prato prato = pratoRepository.findById(request.idPrato()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prato não encontrado: " + request.idPrato()));

        if (Boolean.FALSE.equals(prato.getAtivo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Prato inativo, não pode ser adicionado ao pedido: " + prato.getNome());
        }

        ItemPedido existente = procurarItem(pedidoAtual, prato.getIdPrato());

        if (existente != null) {
            int quantidadeNova = existente.getQuantidade() + request.quantidade();
            ajustarEstoque(prato, existente.getQuantidade(), quantidadeNova);
            existente.setQuantidade(quantidadeNova);

        } else {
            ajustarEstoque(prato, 0, request.quantidade());
            pedidoAtual.getItens().add(new ItemPedido(prato.getIdPrato(), request.quantidade(), prato.getValor()));
        }

        Pedido pedido = pedidoRepository.save(pedidoAtual);

        //NoSql
        return mapeador.item(pedido, procurarItem(pedido, request.idPrato()));
    }

    @Transactional
    public ItemPedidoResponse alterarItem(Long idPedido, Long idPrato, AlterarItemRequest request) {
        Pedido atual = buscarPedidoEditavel(idPedido);
        validarQuantidade(request.quantidade());
        ItemPedido item = buscarItemDoPedido(atual, idPrato);

        ajustarEstoque(buscarPrato(idPrato), item.getQuantidade(), request.quantidade());

        item.setQuantidade(request.quantidade());
        Pedido pedido = pedidoRepository.save(atual);
        return mapeador.item(pedido, procurarItem(pedido, idPrato));
    }

    @Transactional
    public void removerItem(Long idPedido, Long idPrato) {
        Pedido pedido = buscarPedidoEditavel(idPedido);
        ItemPedido item = buscarItemDoPedido(pedido, idPrato);

        ajustarEstoque(buscarPrato(idPrato), item.getQuantidade(), 0);

        pedido.getItens().remove(item);
        pedidoRepository.save(pedido);
    }

    public void removerItensDoPedido(Pedido pedido) {
        for (ItemPedido item : pedido.getItens()) {
            ajustarEstoque(buscarPrato(item.getIdPrato()), item.getQuantidade(), 0);
        }
    }

    private Pedido buscarPedidoEditavel(Long idPedido) {
        Pedido pedido = pedidoRepository.findById(idPedido).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado: " + idPedido));

        if (Boolean.TRUE.equals(pedido.getEntregue())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pedido já foi entregue, não é possível alterar itens: " + idPedido);
        }

        return pedido;
    }

    private Prato buscarPrato(Long idPrato) {
        return pratoRepository.findById(idPrato)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prato não encontrado: " + idPrato));
    }

    private ItemPedido procurarItem(Pedido pedido, Long idPrato) {
        return pedido.getItens().stream()
                .filter(i -> i.getIdPrato().equals(idPrato))
                .findFirst()
                .orElse(null);
    }

    private ItemPedido buscarItemDoPedido(Pedido pedido, Long idPrato) {
        ItemPedido item = procurarItem(pedido, idPrato);
        if (item == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Prato " + idPrato + " não está no pedido " + pedido.getIdPedido());
        }
        return item;
    }

    private void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade deve ser maior que zero");
        }
    }

    private void ajustarEstoque(Prato prato, int quantidadeAntiga, int quantidadeNova) {
        for (ComposicaoPrato composicao : prato.getComposicao()) {
            int baixaNova = composicao.getQuantidade().multiply(BigDecimal.valueOf(quantidadeNova)).intValue();
            int baixaAntiga = composicao.getQuantidade().multiply(BigDecimal.valueOf(quantidadeAntiga)).intValue();
            int baixa = baixaNova - baixaAntiga;
            boolean aumentou = quantidadeNova > quantidadeAntiga;
            if (baixa == 0 && !aumentou) {
                continue;
            }

            Criteria criterio = Criteria.where("idIngrediente").is(composicao.getIdIngrediente());
            if (aumentou) {
                BigDecimal necessario = composicao.getQuantidade().multiply(BigDecimal.valueOf(quantidadeNova - quantidadeAntiga));
                criterio = criterio.and("estoque").gte(necessario.setScale(0, RoundingMode.CEILING).intValue());
            }

            UpdateResult resultado = mongo.updateFirst(Query.query(criterio), new Update().inc("estoque", -baixa), Ingrediente.class);

            if (resultado.getMatchedCount() == 0) {
                String nome = ingredienteRepository.findById(composicao.getIdIngrediente())
                        .map(Ingrediente::getNome)
                        .orElse(String.valueOf(composicao.getIdIngrediente()));
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Estoque insuficiente de " + nome);
            }
        }
    }
}
