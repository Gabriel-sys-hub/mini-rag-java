package dev.gabriel.minirag.geracao;

import java.util.List;

import dev.gabriel.minirag.model.Chunk;

/** Produz a resposta final a partir da pergunta e dos trechos recuperados. */
public interface GeradorDeResposta {

    String gerar(String pergunta, List<Chunk> contexto);
}
