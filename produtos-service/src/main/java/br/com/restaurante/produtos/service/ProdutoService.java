package br.com.restaurante.produtos.service;

import br.com.restaurante.produtos.client.FuncionarioClient;
import br.com.restaurante.produtos.dto.ProdutoCreateRequest;
import br.com.restaurante.produtos.dto.ProdutoUpdateRequest;
import br.com.restaurante.produtos.exception.RecursoNaoEncontradoException;
import br.com.restaurante.produtos.model.Produto;
import br.com.restaurante.produtos.repository.ProdutoRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;
    private final FuncionarioClient funcionarioClient;

    public ProdutoService(ProdutoRepository repository, FuncionarioClient funcionarioClient) {
        this.repository = repository;
        this.funcionarioClient = funcionarioClient;
    }

    /** A chamada HTTP ao serviço de Funcionários é feita antes de abrir a transação no banco. */
    public Produto cadastrar(ProdutoCreateRequest req) {
        funcionarioClient.validarFuncionarioAtivo(req.funcionarioId());

        Produto p = new Produto();
        p.setNome(req.nome().trim());
        p.setDescricao(req.descricao());
        p.setCategoria(req.categoria().trim());
        p.setPreco(req.preco());
        p.setAtivo(true);
        p.setResponsavelId(req.funcionarioId());
        return repository.save(p);
    }

    @Transactional(readOnly = true)
    public List<Produto> listar(String categoria, Boolean ativo) {
        Specification<Produto> spec = (root, query, cb) -> {
            List<Predicate> filtros = new ArrayList<>();
            if (categoria != null && !categoria.isBlank()) {
                filtros.add(cb.equal(cb.lower(root.get("categoria")), categoria.trim().toLowerCase()));
            }
            if (ativo != null) {
                filtros.add(cb.equal(root.get("ativo"), ativo));
            }
            return cb.and(filtros.toArray(new Predicate[0]));
        };
        return repository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public Produto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto " + id + " não encontrado"));
    }

    @Transactional
    public Produto atualizar(Long id, ProdutoUpdateRequest req) {
        Produto p = buscar(id);
        p.setNome(req.nome().trim());
        p.setDescricao(req.descricao());
        p.setCategoria(req.categoria().trim());
        p.setPreco(req.preco());
        return repository.save(p);
    }

    @Transactional
    public Produto alterarStatus(Long id, boolean ativo) {
        Produto p = buscar(id);
        p.setAtivo(ativo);
        return repository.save(p);
    }
}
