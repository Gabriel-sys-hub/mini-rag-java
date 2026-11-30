package dev.gabriel.minirag.web;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import dev.gabriel.minirag.model.Resposta;
import dev.gabriel.minirag.model.Resultado;
import dev.gabriel.minirag.ollama.OllamaException;
import dev.gabriel.minirag.rag.RagService;

/** Servidor HTTP embutido no JDK (sem dependências): entrega a interface e a API de perguntas. */
public final class ServidorWeb {

    private final RagService rag;
    private final int porta;

    public ServidorWeb(RagService rag, int porta) {
        this.rag = rag;
        this.porta = porta;
    }

    public void iniciar() throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 0);
        servidor.createContext("/api/perguntar", this::perguntar);
        servidor.createContext("/", this::arquivoEstatico);
        servidor.start();
    }

    private void perguntar(HttpExchange troca) throws IOException {
        String consulta = troca.getRequestURI().getRawQuery();
        String pergunta = consulta != null && consulta.startsWith("q=")
                ? URLDecoder.decode(consulta.substring(2), UTF_8).strip() : "";
        if (pergunta.isEmpty() || pergunta.length() > 500) {
            responder(troca, 400, "application/json", "{\"erro\":\"Digite uma pergunta de até 500 caracteres.\"}");
            return;
        }
        try {
            responder(troca, 200, "application/json", paraJson(rag.perguntar(pergunta)));
        } catch (OllamaException e) {
            responder(troca, 502, "application/json", "{\"erro\":" + aspas(e.getMessage()) + "}");
        }
    }

    private void arquivoEstatico(HttpExchange troca) throws IOException {
        String caminho = troca.getRequestURI().getPath();
        if ("/".equals(caminho)) {
            caminho = "/index.html";
        }
        String tipo = caminho.endsWith(".css") ? "text/css" : caminho.endsWith(".js") ? "text/javascript" : "text/html";
        InputStream arquivo = caminho.contains("..") ? null : getClass().getResourceAsStream("/web" + caminho);
        if (arquivo == null) {
            responder(troca, 404, "text/plain", "Página não encontrada.");
            return;
        }
        try (arquivo) {
            responder(troca, 200, tipo, new String(arquivo.readAllBytes(), UTF_8));
        }
    }

    private static void responder(HttpExchange troca, int status, String tipo, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(UTF_8);
        troca.getResponseHeaders().set("Content-Type", tipo + "; charset=utf-8");
        troca.sendResponseHeaders(status, bytes.length);
        try (var saida = troca.getResponseBody()) {
            saida.write(bytes);
        }
    }

    static String paraJson(Resposta resposta) {
        List<Resultado> fontes = resposta.fontes();
        String itens = fontes.stream()
                .map(r -> "{\"fonte\":%s,\"indice\":%d,\"score\":%s,\"trecho\":%s}".formatted(
                        aspas(r.chunk().fonte()), r.chunk().indice(),
                        String.format(Locale.ROOT, "%.4f", r.score()), aspas(r.chunk().texto())))
                .collect(Collectors.joining(","));
        return "{\"resposta\":%s,\"fontes\":[%s]}".formatted(aspas(resposta.texto()), itens);
    }

    static String aspas(String texto) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c < 0x20 ? "\\u%04x".formatted((int) c) : String.valueOf(c));
            }
        }
        return sb.append('"').toString();
    }
}
