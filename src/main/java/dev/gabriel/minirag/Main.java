package dev.gabriel.minirag;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import dev.gabriel.minirag.armazenamento.ArmazemVetorial;
import dev.gabriel.minirag.embedding.EmbeddingPorHash;
import dev.gabriel.minirag.embedding.ProvedorDeEmbeddings;
import dev.gabriel.minirag.geracao.GeradorDeResposta;
import dev.gabriel.minirag.geracao.GeradorExtrativo;
import dev.gabriel.minirag.model.Resposta;
import dev.gabriel.minirag.model.Resultado;
import dev.gabriel.minirag.ollama.ClienteOllama;
import dev.gabriel.minirag.ollama.EmbeddingOllama;
import dev.gabriel.minirag.ollama.GeradorOllama;
import dev.gabriel.minirag.ollama.OllamaException;
import dev.gabriel.minirag.rag.RagService;
import dev.gabriel.minirag.texto.CarregadorDeDocumentos;
import dev.gabriel.minirag.texto.CarregadorDeDocumentos.Documento;
import dev.gabriel.minirag.texto.TextChunker;
import dev.gabriel.minirag.web.ServidorWeb;

/** Ponto de entrada: indexa os documentos de uma pasta e abre um terminal de perguntas e respostas. */
public final class Main {

    enum Modo { OFFLINE, OLLAMA }

    record Config(Path docs, Modo modo, int topK, double scoreMinimo, boolean web, int porta) {

        static Config deArgs(String[] args) {
            Path docs = Path.of("docs");
            Modo modo = Modo.OFFLINE;
            int topK = 3;
            Double score = null;
            boolean web = false;
            int porta = 8080;

            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--docs" -> docs = Path.of(valor(args, ++i, "--docs"));
                    case "--modo" -> modo = Modo.valueOf(valor(args, ++i, "--modo").toUpperCase(Locale.ROOT));
                    case "--top-k" -> topK = Integer.parseInt(valor(args, ++i, "--top-k"));
                    case "--min-score" -> score = Double.parseDouble(valor(args, ++i, "--min-score"));
                    case "--web" -> web = true;
                    case "--porta" -> porta = Integer.parseInt(valor(args, ++i, "--porta"));
                    default -> throw new IllegalArgumentException("Argumento desconhecido: " + args[i]);
                }
            }
            // Embeddings por hash geram scores baixos; embeddings semânticos geram scores mais altos.
            double scorePadrao = modo == Modo.OFFLINE ? 0.20 : 0.40;
            return new Config(docs, modo, topK, score != null ? score : scorePadrao, web, porta);
        }

        private static String valor(String[] args, int indice, String opcao) {
            if (indice >= args.length) {
                throw new IllegalArgumentException("Faltou o valor de " + opcao);
            }
            return args[indice];
        }
    }

    public static void main(String[] args) throws IOException {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));

        Config config;
        try {
            config = Config.deArgs(args);
        } catch (IllegalArgumentException e) {
            System.out.println("Erro: " + e.getMessage());
            System.out.println("Uso: --docs <pasta> [--modo offline|ollama] [--top-k N] [--min-score X] [--web] [--porta N]");
            return;
        }

        RagService rag = montarRag(config);

        List<Documento> documentos = CarregadorDeDocumentos.carregar(config.docs());
        System.out.printf("Indexando %d documento(s) em modo %s...%n", documentos.size(), config.modo());
        try {
            int trechos = rag.indexar(documentos);
            System.out.printf("Pronto: %d trechos indexados.%n", trechos);
        } catch (OllamaException e) {
            System.out.println("Erro: " + e.getMessage());
            return;
        }

        if (config.web()) {
            new ServidorWeb(rag, config.porta()).iniciar();
            System.out.println("Interface no ar: http://localhost:" + config.porta());
            return;
        }
        conversar(rag);
    }

    private static RagService montarRag(Config config) {
        ProvedorDeEmbeddings embeddings;
        GeradorDeResposta gerador;

        switch (config.modo()) {
            case OFFLINE -> {
                embeddings = new EmbeddingPorHash();
                gerador = new GeradorExtrativo();
            }
            case OLLAMA -> {
                ClienteOllama cliente = new ClienteOllama(URI.create(
                        env("OLLAMA_URL", "http://localhost:11434")));
                embeddings = new EmbeddingOllama(cliente, env("OLLAMA_EMBED_MODEL", "nomic-embed-text"));
                gerador = new GeradorOllama(cliente, env("OLLAMA_CHAT_MODEL", "llama3.2"));
            }
            default -> throw new IllegalStateException("Modo não suportado: " + config.modo());
        }

        return new RagService(new TextChunker(300, 50), embeddings, new ArmazemVetorial(),
                gerador, config.topK(), config.scoreMinimo());
    }

    private static void conversar(RagService rag) {
        Scanner entrada = new Scanner(System.in, StandardCharsets.UTF_8);
        while (true) {
            System.out.print("%nPergunta (ou 'sair'): ".formatted());
            if (!entrada.hasNextLine()) {
                break;
            }
            String linha = entrada.nextLine().strip();
            if (linha.isEmpty()) {
                continue;
            }
            if (linha.equalsIgnoreCase("sair")) {
                break;
            }
            try {
                imprimir(rag.perguntar(linha));
            } catch (OllamaException e) {
                System.out.println("Erro: " + e.getMessage());
            }
        }
    }

    private static void imprimir(Resposta resposta) {
        System.out.println("\nResposta:\n" + resposta.texto());
        if (resposta.fontes().isEmpty()) {
            return;
        }
        System.out.println("\nFontes:");
        int numero = 1;
        for (Resultado r : resposta.fontes()) {
            String previa = r.chunk().texto().replaceAll("\\s+", " ");
            if (previa.length() > 100) {
                previa = previa.substring(0, 100) + "...";
            }
            System.out.printf("  [%d] %s (trecho %d, similaridade %.2f)%n      %s%n",
                    numero++, r.chunk().fonte(), r.chunk().indice(), r.score(), previa);
        }
    }

    private static String env(String nome, String padrao) {
        String valor = System.getenv(nome);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
