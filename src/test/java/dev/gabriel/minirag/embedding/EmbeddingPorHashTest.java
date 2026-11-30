package dev.gabriel.minirag.embedding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import dev.gabriel.minirag.armazenamento.ArmazemVetorial;

class EmbeddingPorHashTest {

    private final EmbeddingPorHash embeddings = new EmbeddingPorHash();

    @Test
    void vetorTemNormaUm() {
        double[] vetor = embeddings.gerarEmbedding("reembolso de despesas de viagem");

        double norma = Math.sqrt(Arrays.stream(vetor).map(v -> v * v).sum());
        assertEquals(1.0, norma, 1e-9);
    }

    @Test
    void textoSemPalavrasUteisGeraVetorZero() {
        double[] vetor = embeddings.gerarEmbedding("de a o");

        assertTrue(Arrays.stream(vetor).allMatch(v -> v == 0.0));
    }

    @Test
    void acentosNaoMudamOVetor() {
        assertArrayEquals(embeddings.gerarEmbedding("férias"), embeddings.gerarEmbedding("ferias"));
    }

    @Test
    void textosRelacionadosSaoMaisSimilaresQueTextosNaoRelacionados() {
        double[] base = embeddings.gerarEmbedding("prazo de reembolso de despesas de viagem");
        double[] parecido = embeddings.gerarEmbedding("reembolso das despesas em viagem");
        double[] diferente = embeddings.gerarEmbedding("política de férias do colaborador");

        assertTrue(ArmazemVetorial.similaridadeCosseno(base, parecido)
                > ArmazemVetorial.similaridadeCosseno(base, diferente));
    }
}
