package dev.gabriel.minirag.ollama;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Cliente HTTP mínimo da API local do Ollama (https://ollama.com), usando java.net.http. */
public final class ClienteOllama {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final URI baseUrl;

    public ClienteOllama(URI baseUrl) {
        this.baseUrl = baseUrl;
    }

    public double[] embed(String modelo, String texto) {
        JsonNode resposta = postJson("/api/embed", Map.of("model", modelo, "input", texto));
        JsonNode vetor = resposta.path("embeddings").path(0);
        if (!vetor.isArray() || vetor.size() == 0) {
            throw new OllamaException("Resposta inesperada do Ollama para embeddings: " + resposta);
        }
        double[] resultado = new double[vetor.size()];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = vetor.get(i).asDouble();
        }
        return resultado;
    }

    public String chat(String modelo, String sistema, String usuario) {
        Map<String, Object> corpo = Map.of(
                "model", modelo,
                "stream", false,
                "options", Map.of("temperature", 0.2),
                "messages", List.of(
                        Map.of("role", "system", "content", sistema),
                        Map.of("role", "user", "content", usuario)));
        JsonNode resposta = postJson("/api/chat", corpo);
        String conteudo = resposta.path("message").path("content").asText("");
        if (conteudo.isBlank()) {
            throw new OllamaException("Resposta inesperada do Ollama para chat: " + resposta);
        }
        return conteudo.strip();
    }

    private JsonNode postJson(String caminho, Object corpo) {
        try {
            HttpRequest requisicao = HttpRequest.newBuilder(baseUrl.resolve(caminho))
                    .timeout(Duration.ofMinutes(3))
                    .header("Content-Type", "application/json")
                    .POST(BodyPublishers.ofString(mapper.writeValueAsString(corpo)))
                    .build();

            HttpResponse<String> resposta = http.send(requisicao, BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw new OllamaException(
                        "Ollama respondeu HTTP " + resposta.statusCode() + ": " + resposta.body());
            }
            return mapper.readTree(resposta.body());
        } catch (IOException e) {
            throw new OllamaException("Falha ao falar com o Ollama em " + baseUrl
                    + ". Ele está rodando? Tente 'ollama serve'.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OllamaException("Requisição ao Ollama interrompida.", e);
        }
    }
}
