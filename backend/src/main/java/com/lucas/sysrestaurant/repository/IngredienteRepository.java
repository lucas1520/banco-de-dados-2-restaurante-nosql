package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Ingrediente;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface IngredienteRepository extends MongoRepository<Ingrediente, Long> {
}
