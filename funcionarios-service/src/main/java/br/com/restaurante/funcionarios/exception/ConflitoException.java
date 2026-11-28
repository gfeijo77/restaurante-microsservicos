package br.com.restaurante.funcionarios.exception;

public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) { super(mensagem); }
}
