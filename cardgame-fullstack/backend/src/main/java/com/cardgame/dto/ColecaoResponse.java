package com.cardgame.dto;

import com.cardgame.model.Colecao;

public record ColecaoResponse(Long id, String nome, String descricao) {

    public static ColecaoResponse de(Colecao c) {
        return new ColecaoResponse(c.getId(), c.getNome(), c.getDescricao());
    }
}
