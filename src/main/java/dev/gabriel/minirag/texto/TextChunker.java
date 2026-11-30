package dev.gabriel.minirag.texto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Divide um texto em trechos de tamanho limitado.
 *
 * <p>Estratégia: agrupa parágrafos inteiros até atingir o limite. Um parágrafo maior que o limite
 * é quebrado em janelas deslizantes com sobreposição, para não perder contexto na fronteira.
 */
public final class TextChunker {

    private final int tamanhoMax;
    private final int sobreposicao;

    public TextChunker(int tamanhoMax, int sobreposicao) {
        if (tamanhoMax <= 0) {
            throw new IllegalArgumentException("tamanhoMax deve ser positivo");
        }
        if (sobreposicao < 0 || sobreposicao >= tamanhoMax) {
            throw new IllegalArgumentException("sobreposicao deve estar entre 0 e tamanhoMax - 1");
        }
        this.tamanhoMax = tamanhoMax;
        this.sobreposicao = sobreposicao;
    }

    public List<String> dividir(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }

        List<String> paragrafos = Arrays.stream(texto.split("\\R\\s*\\R"))
                .map(String::strip)
                .filter(p -> !p.isEmpty())
                .toList();

        List<String> trechos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();

        for (String paragrafo : paragrafos) {
            if (paragrafo.length() > tamanhoMax) {
                descarregar(atual, trechos);
                trechos.addAll(janelas(paragrafo));
                continue;
            }
            boolean estoura = !atual.isEmpty() && atual.length() + 2 + paragrafo.length() > tamanhoMax;
            if (estoura) {
                descarregar(atual, trechos);
            }
            if (!atual.isEmpty()) {
                atual.append("\n\n");
            }
            atual.append(paragrafo);
        }
        descarregar(atual, trechos);
        return trechos;
    }

    private List<String> janelas(String texto) {
        List<String> janelas = new ArrayList<>();
        int passo = tamanhoMax - sobreposicao;
        for (int inicio = 0; inicio < texto.length(); inicio += passo) {
            int fim = Math.min(texto.length(), inicio + tamanhoMax);
            janelas.add(texto.substring(inicio, fim).strip());
            if (fim == texto.length()) {
                break;
            }
        }
        return janelas;
    }

    private static void descarregar(StringBuilder atual, List<String> destino) {
        if (!atual.isEmpty()) {
            destino.add(atual.toString());
            atual.setLength(0);
        }
    }
}
