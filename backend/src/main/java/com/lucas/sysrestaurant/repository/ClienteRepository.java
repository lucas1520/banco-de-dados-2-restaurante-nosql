package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Cliente;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ClienteRepository extends MongoRepository<Cliente, Long> {

    boolean existsByIdMesa(Long idMesa);

    List<Cliente> findByIdMesaAndPagoFalse(Long idMesa);

    long countByIdMesaAndPagoFalseAndIdClienteNot(Long idMesa, Long idCliente);

    @Query("{ 'dataChegada': { $gte: ?0, $lt: ?1 } }")
    List<Cliente> findByChegadaNoPeriodo(LocalDateTime inicio, LocalDateTime fim);

    @Query("{ 'pago': true, 'dataChegada': { $gte: ?0, $lt: ?1 } }")
    List<Cliente> findPagosByChegadaNoPeriodo(LocalDateTime inicio, LocalDateTime fim);
}
