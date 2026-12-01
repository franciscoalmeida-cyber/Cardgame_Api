package com.cardgame.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ColecaoRequest(

        @NotBlank(message = "O nome da coleção é obrigatório")
        @Size(min = 2, max = 100, message = "O nome deve ter entre 2 e 100 caracteres")
        String nome,

        @Size(max = 200, message = "A descrição deve ter no máximo 200 caracteres")
        String descricao
) {
}
