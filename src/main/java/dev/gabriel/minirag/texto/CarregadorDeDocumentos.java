package dev.gabriel.minirag.texto;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Lê todos os arquivos .md e .txt de uma pasta (inclusive subpastas). */
public final class CarregadorDeDocumentos {

    public record Documento(String nome, String conteudo) {
    }

    private CarregadorDeDocumentos() {
    }

    public static List<Documento> carregar(Path pasta) throws IOException {
        if (!Files.isDirectory(pasta)) {
            throw new IllegalArgumentException("Pasta não encontrada: " + pasta);
        }
        try (Stream<Path> arquivos = Files.walk(pasta)) {
            return arquivos
                    .filter(Files::isRegularFile)
                    .filter(CarregadorDeDocumentos::ehTexto)
                    .sorted()
                    .map(arquivo -> ler(pasta, arquivo))
                    .toList();
        }
    }

    private static boolean ehTexto(Path arquivo) {
        String nome = arquivo.getFileName().toString().toLowerCase(Locale.ROOT);
        return nome.endsWith(".md") || nome.endsWith(".txt");
    }

    private static Documento ler(Path pasta, Path arquivo) {
        try {
            String nome = pasta.relativize(arquivo).toString();
            return new Documento(nome, Files.readString(arquivo, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler " + arquivo, e);
        }
    }
}
