package dev.gabriel.minirag.armazenamento;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.gabriel.minirag.model.Chunk;
import dev.gabriel.minirag.model.Resultado;

/** Banco vetorial em memória: guarda (trecho, vetor) e busca por similaridade de cosseno. */
public final class ArmazemVetorial {

    private record Entrada(Chunk chunk, double[] vetor) {
    }

    private final List<Entrada> entradas = new ArrayList<>();

    public void adicionar(Chunk chunk, double[] vetor) {
        entradas.add(new Entrada(chunk, vetor));
    }

    public int tamanho() {
        return entradas.size();
    }

    /** Devolve até {@code topK} trechos com similaridade >= {@code scoreMinimo}, do mais parecido ao menos. */
    public List<Resultado> buscar(double[] consulta, int topK, double scoreMinimo) {
        return entradas.stream()
                .map(e -> new Resultado(e.chunk(), similaridadeCosseno(consulta, e.vetor())))
                .filter(r -> r.score() >= scoreMinimo)
                .sorted(Comparator.comparingDouble(Resultado::score).reversed())
                .limit(topK)
                .toList();
    }

    public static double similaridadeCosseno(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "Vetores com dimensões diferentes: " + a.length + " e " + b.length);
        }
        double produto = 0;
        double normaA = 0;
        double normaB = 0;
        for (int i = 0; i < a.length; i++) {
            produto += a[i] * b[i];
            normaA += a[i] * a[i];
            normaB += b[i] * b[i];
        }
        if (normaA == 0 || normaB == 0) {
            return 0;
        }
        return produto / (Math.sqrt(normaA) * Math.sqrt(normaB));
    }
}
