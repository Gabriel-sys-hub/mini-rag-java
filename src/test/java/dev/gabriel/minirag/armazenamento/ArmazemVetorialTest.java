package dev.gabriel.minirag.armazenamento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.gabriel.minirag.model.Chunk;
import dev.gabriel.minirag.model.Resultado;

class ArmazemVetorialTest {

    @Test
    void cossenoDeVetoresIguaisEhUmEOrtogonaisEhZero() {
        assertEquals(1.0, ArmazemVetorial.similaridadeCosseno(new double[]{1, 2}, new double[]{1, 2}), 1e-9);
        assertEquals(0.0, ArmazemVetorial.similaridadeCosseno(new double[]{1, 0}, new double[]{0, 1}), 1e-9);
    }

    @Test
    void dimensoesDiferentesLancamExcecao() {
        assertThrows(IllegalArgumentException.class,
                () -> ArmazemVetorial.similaridadeCosseno(new double[]{1}, new double[]{1, 2}));
    }

    @Test
    void buscaOrdenaPorSimilaridadeELimitaOTopK() {
        ArmazemVetorial armazem = new ArmazemVetorial();
        armazem.adicionar(new Chunk("a.md", 0, "longe"), new double[]{0, 1});
        armazem.adicionar(new Chunk("a.md", 1, "perto"), new double[]{1, 0.1});
        armazem.adicionar(new Chunk("a.md", 2, "meio"), new double[]{1, 1});

        List<Resultado> resultados = armazem.buscar(new double[]{1, 0}, 2, 0.0);

        assertEquals(2, resultados.size());
        assertEquals("perto", resultados.get(0).chunk().texto());
        assertEquals("meio", resultados.get(1).chunk().texto());
    }

    @Test
    void buscaIgnoraResultadosAbaixoDoScoreMinimo() {
        ArmazemVetorial armazem = new ArmazemVetorial();
        armazem.adicionar(new Chunk("a.md", 0, "ortogonal"), new double[]{0, 1});

        assertEquals(0, armazem.buscar(new double[]{1, 0}, 5, 0.5).size());
    }
}
