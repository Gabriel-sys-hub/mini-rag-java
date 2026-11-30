package dev.gabriel.minirag.model;

/** Trecho recuperado da busca, junto com sua similaridade (0 a 1) em relação à pergunta. */
public record Resultado(Chunk chunk, double score) {
}
