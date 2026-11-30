package dev.gabriel.minirag.embedding;

/** Transforma texto em um vetor numérico (embedding). Textos parecidos geram vetores próximos. */
public interface ProvedorDeEmbeddings {

    double[] gerarEmbedding(String texto);
}
