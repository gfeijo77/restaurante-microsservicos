package br.com.restaurante.produtos.dto;

import br.com.restaurante.produtos.model.TipoMovimentacao;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EstoqueRequest(
        @NotNull(message = "O tipo é obrigatório (ENTRADA ou SAIDA)") TipoMovimentacao tipo,

        @Min(value = 1, message = "A quantidade deve ser pelo menos 1") int quantidade,

        @NotNull(message = "O id do funcionário responsável é obrigatório") Long funcionarioId
) {}
