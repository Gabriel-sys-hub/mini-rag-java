package dev.gabriel.minirag.ollama;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import dev.gabriel.minirag.geracao.GeradorDeResposta;
import dev.gabriel.minirag.model.Chunk;

/** Gera a resposta com um LLM local via Ollama, usando os trechos recuperados como contexto. */
public final class GeradorOllama implements GeradorDeResposta {

    private static final String SISTEMA = """
            Você responde perguntas sobre documentos.
            Use SOMENTE o contexto fornecido. Se a resposta não estiver no contexto,
            diga que não encontrou a informação nos documentos.
            Responda em português, de forma objetiva, e cite o número do trecho, como [1].
            """;

    private final ClienteOllama cliente;
    private final String modelo;

    public GeradorOllama(ClienteOllama cliente, String modelo) {
        this.cliente = cliente;
        this.modelo = modelo;
    }

    @Override
    public String gerar(String pergunta, List<Chunk> contexto) {
        String trechos = IntStream.range(0, contexto.size())
                .mapToObj(i -> "[%d] (%s)%n%s".formatted(i + 1, contexto.get(i).fonte(), contexto.get(i).texto()))
                .collect(Collectors.joining("\n\n"));

        String usuario = "Contexto:\n%s\n\nPergunta: %s".formatted(trechos, pergunta);
        return cliente.chat(modelo, SISTEMA, usuario);
    }
}
