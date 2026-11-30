package dev.gabriel.minirag.geracao;

import java.util.List;

import dev.gabriel.minirag.model.Chunk;

/** Modo offline: sem LLM, devolve o trecho mais relevante como resposta. */
public final class GeradorExtrativo implements GeradorDeResposta {

    @Override
    public String gerar(String pergunta, List<Chunk> contexto) {
        return "Trecho mais relevante encontrado:\n" + contexto.get(0).texto();
    }
}
