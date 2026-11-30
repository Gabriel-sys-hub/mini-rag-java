package dev.gabriel.minirag.model;

/** Trecho de um documento, a unidade que é indexada e recuperada no RAG. */
public record Chunk(String fonte, int indice, String texto) {
}
