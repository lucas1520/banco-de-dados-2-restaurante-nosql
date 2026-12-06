package com.lucas.sysrestaurant.config;

import com.lucas.sysrestaurant.model.Cliente;
import com.lucas.sysrestaurant.model.Funcionario;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.Mesa;
import com.lucas.sysrestaurant.model.Pedido;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.service.SequenciaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions.BigDecimalRepresentation;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;

@Configuration
public class MongoConfig {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory factory) {
        return new MongoTransactionManager(factory);
    }

    @Bean
    MongoCustomConversions mongoCustomConversions() {
        return MongoCustomConversions.create(adapter -> adapter.bigDecimal(BigDecimalRepresentation.DECIMAL128));
    }

    @Bean
    BeforeConvertCallback<Mesa> idDaMesa(SequenciaService sequencia) {
        return (mesa, colecao) -> {
            if (mesa.getIdMesa() == null) {
                mesa.setIdMesa(sequencia.proximo("mesa"));
            }
            return mesa;
        };
    }

    @Bean
    BeforeConvertCallback<Funcionario> idDoFuncionario(SequenciaService sequencia) {
        return (funcionario, colecao) -> {
            if (funcionario.getMatricula() == null) {
                funcionario.setMatricula(sequencia.proximo("funcionario"));
            }
            return funcionario;
        };
    }

    @Bean
    BeforeConvertCallback<Ingrediente> idDoIngrediente(SequenciaService sequencia) {
        return (ingrediente, colecao) -> {
            if (ingrediente.getIdIngrediente() == null) {
                ingrediente.setIdIngrediente(sequencia.proximo("ingrediente"));
            }
            return ingrediente;
        };
    }

    @Bean
    BeforeConvertCallback<Prato> idDoPrato(SequenciaService sequencia) {
        return (prato, colecao) -> {
            if (prato.getIdPrato() == null) {
                prato.setIdPrato(sequencia.proximo("pratos"));
            }
            return prato;
        };
    }

    @Bean
    BeforeConvertCallback<Cliente> idDoCliente(SequenciaService sequencia) {
        return (cliente, colecao) -> {
            if (cliente.getIdCliente() == null) {
                cliente.setIdCliente(sequencia.proximo("clientes"));
            }
            return cliente;
        };
    }

    @Bean
    BeforeConvertCallback<Pedido> idDoPedido(SequenciaService sequencia) {
        return (pedido, colecao) -> {
            if (pedido.getIdPedido() == null) {
                pedido.setIdPedido(sequencia.proximo("pedidos"));
            }
            return pedido;
        };
    }
}
