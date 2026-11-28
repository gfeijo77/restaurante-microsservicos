package br.com.restaurante.funcionarios.dto;

import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull(message = "O campo 'ativo' é obrigatório") Boolean ativo) {}
