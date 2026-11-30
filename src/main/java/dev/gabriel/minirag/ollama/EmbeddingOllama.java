package dev.gabriel.minirag.ollama;

import dev.gabriel.minirag.embedding.ProvedorDeEmbeddings;

/** Embeddings semânticos de verdade, gerados localmente pelo Ollama (ex.: nomic-embed-text). */
public final class EmbeddingOllama implements ProvedorDeEmbeddings {

    private final ClienteOllama cliente;
    private final String modelo;

    public EmbeddingOllama(ClienteOllama cliente, String modelo) {
        this.cliente = cliente;
        this.modelo = modelo;
    }

    @Override
    public double[] gerarEmbedding(String texto) {
        return cliente.embed(modelo, texto);
    }
}
