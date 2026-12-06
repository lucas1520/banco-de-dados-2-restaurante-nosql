package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Mesa;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MesaRepository extends MongoRepository<Mesa, Long> {
}
