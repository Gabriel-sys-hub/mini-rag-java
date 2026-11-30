package dev.gabriel.minirag.embedding;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Embedding didático e offline (sem modelo de IA): conta as palavras do texto e usa o hash de cada
 * palavra para escolher uma posição do vetor ("hashing trick").
 *
 * <p>Captura <b>semelhança de palavras</b>, não de significado. Serve para entender o fluxo do RAG
 * sem instalar nada; para busca semântica de verdade use {@code EmbeddingOllama}.
 */
public final class EmbeddingPorHash implements ProvedorDeEmbeddings {

    private static final int DIMENSOES = 1024;

    private static final Set<String> STOPWORDS = Set.of(
            "a", "o", "as", "os", "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas",
            "um", "uma", "e", "ou", "que", "para", "por", "com", "se", "ao", "aos", "eu", "meu",
            "minha", "qual", "quais", "como", "quanto", "quantos", "quantas", "tem", "sao", "ser");

    @Override
    public double[] gerarEmbedding(String texto) {
        double[] vetor = new double[DIMENSOES];

        for (String token : tokenizar(texto)) {
            vetor[Math.floorMod(token.hashCode(), DIMENSOES)] += 1.0;
        }

        double norma = Math.sqrt(Arrays.stream(vetor).map(v -> v * v).sum());
        if (norma > 0) {
            for (int i = 0; i < vetor.length; i++) {
                vetor[i] /= norma;
            }
        }
        return vetor;
    }

    static String[] tokenizar(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return Arrays.stream(semAcento.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(t -> t.length() > 1)
                .filter(t -> !STOPWORDS.contains(t))
                .map(EmbeddingPorHash::removerPluralSimples)
                .toArray(String[]::new);
    }

    private static String removerPluralSimples(String token) {
        return token.length() > 3 && token.endsWith("s") ? token.substring(0, token.length() - 1) : token;
    }
}
