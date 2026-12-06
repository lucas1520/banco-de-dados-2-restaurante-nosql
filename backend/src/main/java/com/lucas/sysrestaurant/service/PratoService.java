package com.lucas.sysrestaurant.service;

import com.lucas.sysrestaurant.dto.PratoPossivelResponse;
import com.lucas.sysrestaurant.model.ComposicaoPrato;
import com.lucas.sysrestaurant.model.Ingrediente;
import com.lucas.sysrestaurant.model.Prato;
import com.lucas.sysrestaurant.repository.IngredienteRepository;
import com.lucas.sysrestaurant.repository.PedidoRepository;
import com.lucas.sysrestaurant.repository.PratoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PratoService {

    private final PratoRepository repository;
    private final IngredienteRepository ingredienteRepository;
    private final PedidoRepository pedidoRepository;

    public PratoService(PratoRepository repository, IngredienteRepository ingredienteRepository,
                        PedidoRepository pedidoRepository) {
        this.repository = repository;
        this.ingredienteRepository = ingredienteRepository;
        this.pedidoRepository = pedidoRepository;
    }

    public List<Prato> findAll() {
        return repository.findAll(Sort.by("idPrato"));
    }

    public Prato findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prato não encontrado: " + id));
    }

    public Prato create(Prato prato) {
        prato.setIdPrato(null);
        prato.setComposicao(new ArrayList<>());
        return repository.save(prato);
    }

    public Prato update(Long id, Prato prato) {
        Prato existente = findById(id);
        prato.setIdPrato(id);
        prato.setComposicao(existente.getComposicao());
        return repository.save(prato);
    }

    public void delete(Long id) {
        Prato prato = findById(id);
        if (!prato.getComposicao().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Prato possui composição e não pode ser excluído: " + id);
        }
        if (pedidoRepository.existsByItens_IdPrato(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Prato está em pedidos e não pode ser excluído: " + id);
        }
        repository.deleteById(id);
    }

    public List<PratoPossivelResponse> possiveis() {
        Map<Long, Ingrediente> ingredientes = Mapeador.porId(ingredienteRepository.findAll(),
                Ingrediente::getIdIngrediente);
        return repository.findByAtivoTrueOrderByNome().stream()
                .map(p -> new PratoPossivelResponse(p.getIdPrato(), p.getNome(),
                        quantidadePossivel(p.getComposicao(), ingredientes)))
                .toList();
    }

    private Integer quantidadePossivel(List<ComposicaoPrato> composicao, Map<Long, Ingrediente> ingredientes) {
        Integer menor = null;
        for (ComposicaoPrato c : composicao) {
            if (c.getQuantidade() == null || c.getQuantidade().signum() <= 0) {
                continue;
            }
            int n = BigDecimal.valueOf(ingredientes.get(c.getIdIngrediente()).getEstoque())
                    .divide(c.getQuantidade(), 0, RoundingMode.DOWN)
                    .intValue();
            menor = menor == null ? Math.max(n, 0) : Math.min(menor, Math.max(n, 0));
        }
        return menor;
    }
}
