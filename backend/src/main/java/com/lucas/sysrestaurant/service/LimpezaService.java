package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.ContagemTabelasResponse;
import com.lucas.sysrestaurant.repository.ClienteRepository;
import com.lucas.sysrestaurant.repository.FuncionarioRepository;
import com.lucas.sysrestaurant.repository.IngredienteRepository;
import com.lucas.sysrestaurant.repository.MesaRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import com.lucas.sysrestaurant.repository.PratoRepository;
import org.springframework.stereotype.Service;

@Service
public class LimpezaService {

    private final MesaRepository mesas;
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final PedidoRepository pedidos;
    private final PratoRepository pratos;
    private final IngredienteRepository ingredientes;
    private final SequenciaService sequencia;

    public LimpezaService(MesaRepository mesas, ClienteRepository clientes, FuncionarioRepository funcionarios,
                          PedidoRepository pedidos, PratoRepository pratos, IngredienteRepository ingredientes,
                          SequenciaService sequencia) {
        this.mesas = mesas;
        this.clientes = clientes;
        this.funcionarios = funcionarios;
        this.pedidos = pedidos;
        this.pratos = pratos;
        this.ingredientes = ingredientes;
        this.sequencia = sequencia;
    }

    public ContagemTabelasResponse limpar() {
        long composicoes = pratos.findAll().stream().mapToLong(p -> p.getComposicao().size()).sum();
        long itens = pedidos.findAll().stream().mapToLong(p -> p.getItens().size()).sum();
        ContagemTabelasResponse removidos = new ContagemTabelasResponse(mesas.count(), clientes.count(),
                funcionarios.count(), pratos.count(), ingredientes.count(), composicoes, pedidos.count(), itens);

        pedidos.deleteAll();
        clientes.deleteAll();
        mesas.deleteAll();
        funcionarios.deleteAll();
        pratos.deleteAll();
        ingredientes.deleteAll();
        sequencia.reiniciar();
        return removidos;
    }
}
