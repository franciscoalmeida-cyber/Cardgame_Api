package com.cardgame.repository;

import com.cardgame.model.Colecao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ColecaoRepository extends JpaRepository<Colecao, Long> {

    boolean existsByNomeIgnoreCase(String nome);
}
