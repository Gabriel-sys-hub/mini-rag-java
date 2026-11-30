package dev.gabriel.minirag.rag;

import java.util.List;

import dev.gabriel.minirag.armazenamento.ArmazemVetorial;
import dev.gabriel.minirag.embedding.ProvedorDeEmbeddings;
import dev.gabriel.minirag.geracao.GeradorDeResposta;
import dev.gabriel.minirag.model.Chunk;
import dev.gabriel.minirag.model.Resposta;
import dev.gabriel.minirag.model.Resultado;
import dev.gabriel.minirag.texto.CarregadorDeDocumentos.Documento;
import dev.gabriel.minirag.texto.TextChunker;

/**
 * Orquestra o RAG em duas fases:
 * indexação (dividir, gerar embeddings e guardar) e consulta (buscar, montar contexto e gerar a resposta).
 */
public final class RagService {

    public static final String SEM_RESULTADO = "Não encontrei essa informação nos documentos.";

    private final TextChunker chunker;
    private final ProvedorDeEmbeddings embeddings;
    private final ArmazemVetorial armazem;
    private final GeradorDeResposta gerador;
    private final int topK;
    private final double scoreMinimo;

    public RagService(TextChunker chunker, ProvedorDeEmbeddings embeddings, ArmazemVetorial armazem,
                      GeradorDeResposta gerador, int topK, double scoreMinimo) {
        this.chunker = chunker;
        this.embeddings = embeddings;
        this.armazem = armazem;
        this.gerador = gerador;
        this.topK = topK;
        this.scoreMinimo = scoreMinimo;
    }

    /** @return quantidade de trechos indexados */
    public int indexar(List<Documento> documentos) {
        int total = 0;
        for (Documento documento : documentos) {
            List<String> trechos = chunker.dividir(documento.conteudo());
            for (int i = 0; i < trechos.size(); i++) {
                Chunk chunk = new Chunk(documento.nome(), i, trechos.get(i));
                armazem.adicionar(chunk, embeddings.gerarEmbedding(chunk.texto()));
                total++;
            }
        }
        return total;
    }

    public Resposta perguntar(String pergunta) {
        double[] vetorPergunta = embeddings.gerarEmbedding(pergunta);
        List<Resultado> encontrados = armazem.buscar(vetorPergunta, topK, scoreMinimo);

        // Sem contexto relevante, não há o que gerar: evita resposta inventada.
        if (encontrados.isEmpty()) {
            return new Resposta(SEM_RESULTADO, List.of());
        }

        List<Chunk> contexto = encontrados.stream().map(Resultado::chunk).toList();
        return new Resposta(gerador.gerar(pergunta, contexto), encontrados);
    }
}
