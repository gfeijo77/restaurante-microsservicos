package br.com.restaurante.produtos.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProdutoCreateRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres") String nome,

        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres") String descricao,

        @NotBlank(message = "A categoria é obrigatória") String categoria,

        @NotNull(message = "O preço é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "O preço deve ser maior que zero")
        BigDecimal preco,

        @Min(value = 0, message = "A quantidade inicial não pode ser negativa") int quantidadeInicial,

        @Min(value = 0, message = "O estoque mínimo não pode ser negativo") int estoqueMinimo,

        @NotNull(message = "O id do funcionário responsável é obrigatório") Long funcionarioId
) {}
