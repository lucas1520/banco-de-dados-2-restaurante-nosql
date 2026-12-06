package com.lucas.sysrestaurant;

import com.lucas.sysrestaurant.dto.AdicionarItemRequest;
import com.lucas.sysrestaurant.dto.AlterarItemRequest;
import com.lucas.sysrestaurant.dto.AbrirMesaRequest;
import com.lucas.sysrestaurant.dto.ClienteResponse;
import com.lucas.sysrestaurant.dto.ComposicaoPratoRequest;
import com.lucas.sysrestaurant.dto.PagarClienteResponse;
import com.lucas.sysrestaurant.dto.PedidoRequest;
import com.lucas.sysrestaurant.dto.PedidoResponse;
import com.lucas.sysrestaurant.dto.Ref;
import com.lucas.sysrestaurant.model.Funcionario;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.Mesa;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.service.ClienteService;
import com.lucas.sysrestaurant.service.ComposicaoPratoService;
import com.lucas.sysrestaurant.service.FuncionarioService;
import com.lucas.sysrestaurant.service.IngredienteService;
import com.lucas.sysrestaurant.service.ItemPedidoService;
import com.lucas.sysrestaurant.service.LimpezaService;
import com.lucas.sysrestaurant.service.MesaService;
import com.lucas.sysrestaurant.service.PedidoService;
import com.lucas.sysrestaurant.service.PratoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf("mongoDisponivel")
@SpringBootTest(properties = "spring.mongodb.uri=mongodb://localhost:27017/sysrestaurant_teste?replicaSet=rs0")
class SysrestaurantApplicationTests {

    static boolean mongoDisponivel() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 27017), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Autowired LimpezaService limpeza;
    @Autowired MesaService mesas;
    @Autowired FuncionarioService funcionarios;
    @Autowired IngredienteService ingredientes;
    @Autowired PratoService pratos;
    @Autowired ComposicaoPratoService composicoes;
    @Autowired ClienteService clientes;
    @Autowired PedidoService pedidos;
    @Autowired ItemPedidoService itens;

    private Mesa mesa;
    private Funcionario garcom;
    private Ingrediente farinha;
    private Prato pizza;

    @BeforeEach
    void cenario() {
        limpeza.limpar();
        mesa = mesas.create(new Mesa(true, 4));
        garcom = funcionarios.create(new Funcionario("Ana", "Garçom", "000.000.000-00"));
        farinha = ingredientes.create(new Ingrediente("Farinha", new BigDecimal("2.50"), 10));
        pizza = pratos.create(new Prato("Pizza", new BigDecimal("30.00"), 20));
        composicoes.create(new ComposicaoPratoRequest(new Ref.Prato(pizza.getIdPrato()),
                new Ref.Ingrediente(farinha.getIdIngrediente()), new BigDecimal("2")));
    }

    @Test
    void fluxoCompletoAbrirPedirAlterarEntregarPagarELiberar() {
        ClienteResponse cliente = mesas.abrirMesa(mesa.getIdMesa(), new AbrirMesaRequest("  Bia "));
        assertEquals("Bia", cliente.nome());
        assertEquals(mesa.getIdMesa(), cliente.mesa().getIdMesa());
        assertEquals(false, mesas.findById(mesa.getIdMesa()).getDisponivel());

        Long idPedido = novoPedido(cliente).idPedido();
        Long idPrato = pizza.getIdPrato();

        itens.adicionarItem(idPedido, new AdicionarItemRequest(idPrato, 3));
        assertEquals(4, estoque());
        itens.alterarItem(idPedido, idPrato, new AlterarItemRequest(1));
        assertEquals(8, estoque());

        assertEquals(409, status(() -> itens.adicionarItem(idPedido, new AdicionarItemRequest(idPrato, 10))));
        assertEquals(8, estoque(), "a tentativa sem estoque não pode baixar nada");

        assertEquals(409, status(() -> clientes.pagar(cliente.idCliente())), "pedido ainda não entregue");
        pedidos.entregar(idPedido);

        PagarClienteResponse pagamento = clientes.pagar(cliente.idCliente());
        assertEquals(0, new BigDecimal("30.00").compareTo(pagamento.total()));
        assertTrue(pagamento.mesaLiberada());
        assertEquals(true, mesas.findById(mesa.getIdMesa()).getDisponivel());
        assertEquals(409, status(() -> clientes.pagar(cliente.idCliente())), "já pago");
    }

    @Test
    void excluirPedidoDevolveOEstoque() {
        ClienteResponse cliente = mesas.abrirMesa(mesa.getIdMesa(), new AbrirMesaRequest("Caio"));
        Long idPedido = novoPedido(cliente).idPedido();
        itens.adicionarItem(idPedido, new AdicionarItemRequest(pizza.getIdPrato(), 2));
        assertEquals(6, estoque());

        pedidos.delete(idPedido);

        assertEquals(10, estoque());
        assertEquals(404, status(() -> pedidos.findById(idPedido)));
    }

    @Test
    void baixaDeEstoqueTruncaQuantidadesFracionarias() {
        Ingrediente sal = ingredientes.create(new Ingrediente("Sal", new BigDecimal("1.00"), 3));
        Prato tempero = pratos.create(new Prato("Tempero", new BigDecimal("5.00"), 1));
        composicoes.create(new ComposicaoPratoRequest(new Ref.Prato(tempero.getIdPrato()),
                new Ref.Ingrediente(sal.getIdIngrediente()), new BigDecimal("0.5")));
        ClienteResponse cliente = mesas.abrirMesa(mesa.getIdMesa(), new AbrirMesaRequest("Duda"));
        Long idPedido = novoPedido(cliente).idPedido();

        itens.adicionarItem(idPedido, new AdicionarItemRequest(tempero.getIdPrato(), 1));
        assertEquals(3, ingredientes.findById(sal.getIdIngrediente()).getEstoque(), "0,5 trunca para 0");
        itens.alterarItem(idPedido, tempero.getIdPrato(), new AlterarItemRequest(3));
        assertEquals(2, ingredientes.findById(sal.getIdIngrediente()).getEstoque(), "1,5 trunca para 1");
        assertEquals(409, status(() -> itens.alterarItem(idPedido, tempero.getIdPrato(), new AlterarItemRequest(8))),
                "4,0 > 3 de estoque");
    }

    @Test
    void depoisDeApagarOsPratosEmPedidosAExclusaoContinuaBloqueada() {
        ClienteResponse cliente = mesas.abrirMesa(mesa.getIdMesa(), new AbrirMesaRequest("Eli"));
        itens.adicionarItem(novoPedido(cliente).idPedido(), new AdicionarItemRequest(pizza.getIdPrato(), 1));

        assertEquals(409, status(() -> mesas.delete(mesa.getIdMesa())));
        assertEquals(409, status(() -> clientes.delete(cliente.idCliente())));
        assertEquals(409, status(() -> funcionarios.delete(garcom.getMatricula())));
        assertEquals(409, status(() -> ingredientes.delete(farinha.getIdIngrediente())));
        assertEquals(409, status(() -> pratos.delete(pizza.getIdPrato())));
    }

    private PedidoResponse novoPedido(ClienteResponse cliente) {
        return pedidos.create(new PedidoRequest(new Ref.Cliente(cliente.idCliente()),
                new Ref.Funcionario(garcom.getMatricula())));
    }

    private int estoque() {
        return ingredientes.findById(farinha.getIdIngrediente()).getEstoque();
    }

    private int status(Runnable acao) {
        return assertThrows(ResponseStatusException.class, acao::run).getStatusCode().value();
    }
}
