package br.com.restaurante.produtos.exception;

/** Violação de regra de negócio (ex.: saída maior que o estoque, funcionário inativo). */
public class RegraDeNegocioException extends RuntimeException {
    public RegraDeNegocioException(String mensagem) { super(mensagem); }
}
