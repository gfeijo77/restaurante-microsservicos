package br.com.restaurante.produtos.controller;

import br.com.restaurante.produtos.dto.EstoqueRequest;
import br.com.restaurante.produtos.dto.ProdutoCreateRequest;
import br.com.restaurante.produtos.dto.ProdutoUpdateRequest;
import br.com.restaurante.produtos.dto.StatusRequest;
import br.com.restaurante.produtos.model.Produto;
import br.com.restaurante.produtos.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Produto cadastrar(@Valid @RequestBody ProdutoCreateRequest req) {
        return service.cadastrar(req);
    }

    @GetMapping
    public List<Produto> listar(@RequestParam(required = false) String categoria,
                                @RequestParam(required = false) Boolean ativo) {
        return service.listar(categoria, ativo);
    }

    @GetMapping("/estoque-baixo")
    public List<Produto> estoqueBaixo() {
        return service.estoqueBaixo();
    }

    @GetMapping("/{id}")
    public Produto buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    public Produto atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoUpdateRequest req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/estoque")
    public Produto movimentarEstoque(@PathVariable Long id, @Valid @RequestBody EstoqueRequest req) {
        return service.movimentarEstoque(id, req);
    }

    @PatchMapping("/{id}/status")
    public Produto alterarStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return service.alterarStatus(id, req.ativo());
    }
}
