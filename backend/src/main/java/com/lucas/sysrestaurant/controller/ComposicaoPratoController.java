package com.lucas.sysrestaurant.controller;

import com.lucas.sysrestaurant.dto.ComposicaoPratoRequest;
import com.lucas.sysrestaurant.dto.ComposicaoPratoResponse;
import com.lucas.sysrestaurant.service.ComposicaoPratoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/composicoes")
public class ComposicaoPratoController {

    private final ComposicaoPratoService service;

    public ComposicaoPratoController(ComposicaoPratoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ComposicaoPratoResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{idPrato}/{idIngrediente}")
    public ComposicaoPratoResponse findById(@PathVariable Long idPrato, @PathVariable Long idIngrediente) {
        return service.findById(idPrato, idIngrediente);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComposicaoPratoResponse create(@RequestBody ComposicaoPratoRequest request) {
        return service.create(request);
    }

    @PutMapping("/{idPrato}/{idIngrediente}")
    public ComposicaoPratoResponse update(@PathVariable Long idPrato, @PathVariable Long idIngrediente,
                                          @RequestBody ComposicaoPratoRequest request) {
        return service.update(idPrato, idIngrediente, request);
    }

    @DeleteMapping("/{idPrato}/{idIngrediente}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long idPrato, @PathVariable Long idIngrediente) {
        service.delete(idPrato, idIngrediente);
    }
}
