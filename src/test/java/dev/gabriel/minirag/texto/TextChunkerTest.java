package dev.gabriel.minirag.texto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class TextChunkerTest {

    @Test
    void textoVazioNaoGeraTrechos() {
        assertTrue(new TextChunker(100, 10).dividir("   ").isEmpty());
    }

    @Test
    void agrupaParagrafosCurtosNoMesmoTrecho() {
        List<String> trechos = new TextChunker(100, 10).dividir("primeiro\n\nsegundo");

        assertEquals(1, trechos.size());
        assertEquals("primeiro\n\nsegundo", trechos.get(0));
    }

    @Test
    void separaQuandoOsParagrafosNaoCabemJuntos() {
        String a = "a".repeat(60);
        String b = "b".repeat(60);

        List<String> trechos = new TextChunker(100, 10).dividir(a + "\n\n" + b);

        assertEquals(List.of(a, b), trechos);
    }

    @Test
    void paragrafoGiganteViraJanelasComSobreposicao() {
        List<String> trechos = new TextChunker(100, 20).dividir("x".repeat(250));

        assertEquals(3, trechos.size());
        assertTrue(trechos.stream().allMatch(t -> t.length() <= 100));
    }

    @Test
    void rejeitaConfiguracaoInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new TextChunker(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new TextChunker(10, 10));
    }
}
