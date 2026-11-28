package br.com.restaurante.produtos.service;

import br.com.restaurante.produtos.client.FuncionarioClient;
import br.com.restaurante.produtos.dto.EstoqueRequest;
import br.com.restaurante.produtos.dto.ProdutoCreateRequest;
import br.com.restaurante.produtos.dto.ProdutoUpdateRequest;
import br.com.restaurante.produtos.exception.RecursoNaoEncontradoException;
import br.com.restaurante.produtos.exception.RegraDeNegocioException;
import br.com.restaurante.produtos.model.Produto;
import br.com.restaurante.produtos.model.TipoMovimentacao;
import br.com.restaurante.produtos.repository.ProdutoRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;
    private final FuncionarioClient funcionarioClient;
    private final TransactionTemplate transactionTemplate;

    public ProdutoService(ProdutoRepository repository, FuncionarioClient funcionarioClient,
                          TransactionTemplate transactionTemplate) {
        this.repository = repository;
        this.funcionarioClient = funcionarioClient;
        this.transactionTemplate = transactionTemplate;
    }

    public Produto cadastrar(ProdutoCreateRequest req) {
        // Chamada HTTP ao outro microsserviço, feita antes de abrir a transação no banco.
        funcionarioClient.validarFuncionarioAtivo(req.funcionarioId());

        Produto p = new Produto();
        p.setNome(req.nome().trim());
        p.setDescricao(req.descricao());
        p.setCategoria(req.categoria().trim());
        p.setPreco(req.preco());
        p.setQuantidadeEstoque(req.quantidadeInicial());
        p.setEstoqueMinimo(req.estoqueMinimo());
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

    @Transactional(readOnly = true)
    public List<Produto> estoqueBaixo() {
        return repository.findComEstoqueBaixo();
    }

    @Transactional
    public Produto atualizar(Long id, ProdutoUpdateRequest req) {
        Produto p = buscar(id);
        p.setNome(req.nome().trim());
        p.setDescricao(req.descricao());
        p.setCategoria(req.categoria().trim());
        p.setPreco(req.preco());
        p.setEstoqueMinimo(req.estoqueMinimo());
        return repository.save(p);
    }

    public Produto movimentarEstoque(Long id, EstoqueRequest req) {
        funcionarioClient.validarFuncionarioAtivo(req.funcionarioId());
        // Só a parte do banco roda dentro da transação (a chamada HTTP fica de fora).
        return transactionTemplate.execute(status -> aplicarMovimentacao(id, req));
    }

    private Produto aplicarMovimentacao(Long id, EstoqueRequest req) {
        Produto p = buscar(id);
        if (!p.isAtivo()) {
            throw new RegraDeNegocioException("Produto " + id + " está inativo");
        }
        if (req.tipo() == TipoMovimentacao.ENTRADA) {
            p.setQuantidadeEstoque(p.getQuantidadeEstoque() + req.quantidade());
        } else {
            if (req.quantidade() > p.getQuantidadeEstoque()) {
                throw new RegraDeNegocioException("Estoque insuficiente: disponível "
                        + p.getQuantidadeEstoque() + ", solicitado " + req.quantidade());
            }
            p.setQuantidadeEstoque(p.getQuantidadeEstoque() - req.quantidade());
        }
        p.setResponsavelId(req.funcionarioId());
        return repository.save(p);
    }

    @Transactional
    public Produto alterarStatus(Long id, boolean ativo) {
        Produto p = buscar(id);
        p.setAtivo(ativo);
        return repository.save(p);
    }
}
