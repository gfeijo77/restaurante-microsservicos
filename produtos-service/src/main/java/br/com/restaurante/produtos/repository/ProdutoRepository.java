package br.com.restaurante.produtos.repository;

import br.com.restaurante.produtos.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProdutoRepository extends JpaRepository<Produto, Long>, JpaSpecificationExecutor<Produto> {

    @Query("select p from Produto p where p.ativo = true and p.quantidadeEstoque < p.estoqueMinimo")
    List<Produto> findComEstoqueBaixo();
}
