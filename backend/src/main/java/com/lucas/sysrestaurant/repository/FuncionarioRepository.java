package com.lucas.sysrestaurant.repository;

import com.lucas.sysrestaurant.model.Funcionario;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface FuncionarioRepository extends MongoRepository<Funcionario, Long> {
}
