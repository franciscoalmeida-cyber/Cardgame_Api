package com.cardgame.config;

import com.cardgame.model.Carta;
import com.cardgame.model.Colecao;
import com.cardgame.model.Raridade;
import com.cardgame.model.TipoCarta;
import com.cardgame.repository.CartaRepository;
import com.cardgame.repository.ColecaoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataLoader implements CommandLineRunner {

    private final CartaRepository cartaRepository;
    private final ColecaoRepository colecaoRepository;

    public DataLoader(CartaRepository cartaRepository, ColecaoRepository colecaoRepository) {
        this.cartaRepository = cartaRepository;
        this.colecaoRepository = colecaoRepository;
    }

    @Override
    public void run(String... args) {
        if (colecaoRepository.count() > 0) return;

        Colecao chamas = colecaoRepository.save(
                colecao("Chamas Ancestrais", "Dragões, fogo e criaturas das montanhas."));
        Colecao bosque = colecaoRepository.save(
                colecao("Bosque Sombrio", "Goblins, feitiços e artefatos esquecidos."));
        colecaoRepository.save(colecao("Reino Celestial", "Coleção ainda sem cartas."));

        cartaRepository.save(nova("Dragão das Cinzas", TipoCarta.CRIATURA, Raridade.LENDARIA, 8, 9, 7,
                "Ao entrar em campo, causa 3 de dano a todas as criaturas inimigas.", chamas));
        cartaRepository.save(nova("Bola de Fogo", TipoCarta.FEITICO, Raridade.INCOMUM, 4, null, null,
                "Causa 5 de dano a um alvo.", chamas));
        cartaRepository.save(nova("Goblin Batedor", TipoCarta.CRIATURA, Raridade.COMUM, 1, 2, 1,
                "Uma criatura rápida e barulhenta.", bosque));
        cartaRepository.save(nova("Amuleto da Aurora", TipoCarta.ARTEFATO, Raridade.RARA, 3, null, null,
                "Cura 2 pontos de vida no início de cada turno.", bosque));
    }

    private Colecao colecao(String nome, String descricao) {
        Colecao c = new Colecao();
        c.setNome(nome);
        c.setDescricao(descricao);
        return c;
    }

    private Carta nova(String nome, TipoCarta tipo, Raridade raridade, int custo,
                       Integer ataque, Integer defesa, String descricao, Colecao colecao) {
        Carta c = new Carta();
        c.setNome(nome);
        c.setTipo(tipo);
        c.setRaridade(raridade);
        c.setCustoMana(custo);
        c.setAtaque(ataque);
        c.setDefesa(defesa);
        c.setDescricao(descricao);
        c.setColecao(colecao);
        return c;
    }
}
