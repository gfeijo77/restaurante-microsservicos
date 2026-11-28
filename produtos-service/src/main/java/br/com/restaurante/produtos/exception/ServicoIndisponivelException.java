package br.com.restaurante.produtos.exception;

/** O microsserviço de Funcionários não respondeu. */
public class ServicoIndisponivelException extends RuntimeException {
    public ServicoIndisponivelException(String mensagem, Throwable causa) { super(mensagem, causa); }
}
