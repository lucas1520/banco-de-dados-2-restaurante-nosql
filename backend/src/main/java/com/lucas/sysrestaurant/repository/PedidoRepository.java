package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Pedido;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface PedidoRepository extends MongoRepository<Pedido, Long> {

    List<Pedido> findByIdClienteOrderByIdPedido(Long idCliente);

    List<Pedido> findByIdClienteInOrderByIdPedido(Collection<Long> idsCliente);

    List<Pedido> findByMatriculaAndIdClienteInOrderByIdPedido(Long matricula, Collection<Long> idsCliente);

    boolean existsByIdCliente(Long idCliente);

    boolean existsByIdClienteAndEntregueFalse(Long idCliente);

    boolean existsByMatricula(Long matricula);

    boolean existsByItens_IdPrato(Long idPrato);
}
