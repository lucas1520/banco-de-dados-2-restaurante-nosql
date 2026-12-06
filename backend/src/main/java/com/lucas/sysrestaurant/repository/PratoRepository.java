package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Prato;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PratoRepository extends MongoRepository<Prato, Long> {

    List<Prato> findByAtivoTrueOrderByNome();

    boolean existsByComposicao_IdIngrediente(Long idIngrediente);
}
