package br.com.restaurante.produtos.dto;

/** Campos que interessam deste serviço na resposta de GET /funcionarios/{id}. */
public record FuncionarioResumo(Long id, String nome, boolean ativo) {}
