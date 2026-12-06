package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.ComposicaoPratoRequest;
import com.lucas.sysrestaurant.dto.ComposicaoPratoResponse;
import com.lucas.sysrestaurant.model.ComposicaoPrato;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.repository.IngredienteRepository;
import com.lucas.sysrestaurant.repository.PratoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class ComposicaoPratoService {

    private final PratoRepository pratoRepository;
    private final IngredienteRepository ingredienteRepository;

    public ComposicaoPratoService(PratoRepository pratoRepository, IngredienteRepository ingredienteRepository) {
        this.pratoRepository = pratoRepository;
        this.ingredienteRepository = ingredienteRepository;
    }

    public List<ComposicaoPratoResponse> findAll() {
        Map<Long, Ingrediente> ingredientes = Mapeador.porId(ingredienteRepository.findAll(),
                Ingrediente::getIdIngrediente);
        return pratoRepository.findAll(Sort.by("idPrato")).stream()
                .flatMap(prato -> prato.getComposicao().stream()
                        .sorted(Comparator.comparing(ComposicaoPrato::getIdIngrediente))
                        .map(c -> new ComposicaoPratoResponse(prato, ingredientes.get(c.getIdIngrediente()),
                                c.getQuantidade())))
                .toList();
    }

    public ComposicaoPratoResponse findById(Long idPrato, Long idIngrediente) {
        Prato prato = pratoRepository.findById(idPrato).orElseThrow(() -> naoEncontrada(idPrato, idIngrediente));
        ComposicaoPrato composicao = buscar(prato, idIngrediente);
        if (composicao == null) {
            throw naoEncontrada(idPrato, idIngrediente);
        }
        return resposta(prato, composicao);
    }

    public ComposicaoPratoResponse create(ComposicaoPratoRequest request) {
        if (request.prato() == null || request.prato().idPrato() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prato é obrigatório");
        }
        if (request.ingrediente() == null || request.ingrediente().idIngrediente() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrediente é obrigatório");
        }
        Long idPrato = request.prato().idPrato();
        Long idIngrediente = request.ingrediente().idIngrediente();
        Prato prato = pratoRepository.findById(idPrato)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prato não encontrado: " + idPrato));
        if (!ingredienteRepository.existsById(idIngrediente)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingrediente não encontrado: " + idIngrediente);
        }
        if (buscar(prato, idIngrediente) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ingrediente já faz parte da composição do prato: prato " + idPrato
                            + ", ingrediente " + idIngrediente);
        }
        ComposicaoPrato composicao = new ComposicaoPrato(idIngrediente, request.quantidade());
        prato.getComposicao().add(composicao);
        pratoRepository.save(prato);
        return resposta(prato, composicao);
    }

    public ComposicaoPratoResponse update(Long idPrato, Long idIngrediente, ComposicaoPratoRequest request) {
        Prato prato = pratoRepository.findById(idPrato).orElseThrow(() -> naoEncontrada(idPrato, idIngrediente));
        ComposicaoPrato composicao = buscar(prato, idIngrediente);
        if (composicao == null) {
            throw naoEncontrada(idPrato, idIngrediente);
        }
        composicao.setQuantidade(request.quantidade());
        pratoRepository.save(prato);
        return resposta(prato, composicao);
    }

    public void delete(Long idPrato, Long idIngrediente) {
        Prato prato = pratoRepository.findById(idPrato).orElseThrow(() -> naoEncontrada(idPrato, idIngrediente));
        ComposicaoPrato composicao = buscar(prato, idIngrediente);
        if (composicao == null) {
            throw naoEncontrada(idPrato, idIngrediente);
        }
        prato.getComposicao().remove(composicao);
        pratoRepository.save(prato);
    }

    private ComposicaoPrato buscar(Prato prato, Long idIngrediente) {
        return prato.getComposicao().stream()
                .filter(c -> c.getIdIngrediente().equals(idIngrediente))
                .findFirst()
                .orElse(null);
    }

    private ComposicaoPratoResponse resposta(Prato prato, ComposicaoPrato composicao) {
        Ingrediente ingrediente = ingredienteRepository.findById(composicao.getIdIngrediente()).orElseThrow();
        return new ComposicaoPratoResponse(prato, ingrediente, composicao.getQuantidade());
    }

    private ResponseStatusException naoEncontrada(Long idPrato, Long idIngrediente) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "ComposicaoPrato não encontrada: prato " + idPrato + ", ingrediente " + idIngrediente);
    }
}
