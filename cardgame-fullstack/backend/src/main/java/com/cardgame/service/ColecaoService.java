package com.cardgame.service;

import com.cardgame.dto.ColecaoRequest;
import com.cardgame.exception.ConflitoException;
import com.cardgame.exception.RecursoNaoEncontradoException;
import com.cardgame.model.Colecao;
import com.cardgame.repository.CartaRepository;
import com.cardgame.repository.ColecaoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ColecaoService {

    private final ColecaoRepository colecaoRepository;
    private final CartaRepository cartaRepository;

    public ColecaoService(ColecaoRepository colecaoRepository, CartaRepository cartaRepository) {
        this.colecaoRepository = colecaoRepository;
        this.cartaRepository = cartaRepository;
    }

    @Transactional(readOnly = true)
    public List<Colecao> listar() {
        return colecaoRepository.findAll(Sort.by("nome"));
    }

    @Transactional(readOnly = true)
    public Colecao buscarPorId(Long id) {
        return colecaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Coleção com id " + id + " não encontrada"));
    }

    @Transactional
    public Colecao criar(ColecaoRequest req) {
        String nome = req.nome().trim();
        if (colecaoRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflitoException("Já existe uma coleção com o nome '" + nome + "'");
        }
        Colecao colecao = new Colecao();
        colecao.setNome(nome);
        colecao.setDescricao(req.descricao());
        return colecaoRepository.save(colecao);
    }

    @Transactional
    public void deletar(Long id) {
        Colecao colecao = buscarPorId(id);
        if (cartaRepository.existsByColecaoId(id)) {
            throw new ConflitoException("Não é possível excluir a coleção '" + colecao.getNome()
                    + "': existem cartas vinculadas a ela");
        }
        colecaoRepository.delete(colecao);
    }
}
