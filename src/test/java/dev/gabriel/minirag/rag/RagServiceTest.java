package dev.gabriel.minirag.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.gabriel.minirag.armazenamento.ArmazemVetorial;
import dev.gabriel.minirag.embedding.EmbeddingPorHash;
import dev.gabriel.minirag.geracao.GeradorExtrativo;
import dev.gabriel.minirag.model.Resposta;
import dev.gabriel.minirag.texto.CarregadorDeDocumentos.Documento;
import dev.gabriel.minirag.texto.TextChunker;

class RagServiceTest {

    private RagService rag;

    @BeforeEach
    void preparar() {
        rag = new RagService(new TextChunker(200, 20), new EmbeddingPorHash(), new ArmazemVetorial(),
                new GeradorExtrativo(), 2, 0.10);

        String manual = """
                ## Férias
                Todo colaborador tem direito a 30 dias de férias após 12 meses de trabalho.

                ## Reembolso
                Despesas de viagem são reembolsadas em até 10 dias úteis após a nota fiscal.
                """;
        rag.indexar(List.of(new Documento("manual.md", manual)));
    }

    @Test
    void indexaUmTrechoPorSecaoQuandoCadaSecaoOcupaOLimite() {
        ArmazemVetorial armazem = new ArmazemVetorial();
        RagService outro = new RagService(new TextChunker(80, 10), new EmbeddingPorHash(), armazem,
                new GeradorExtrativo(), 2, 0.10);

        int total = outro.indexar(List.of(new Documento("d.md", "primeira seção " + "x".repeat(60)
                + "\n\nsegunda seção " + "y".repeat(60))));

        assertEquals(2, total);
        assertEquals(2, armazem.tamanho());
    }

    @Test
    void respondeComOTrechoMaisRelevanteEIndicaAFonte() {
        Resposta resposta = rag.perguntar("Quantos dias de férias eu tenho?");

        assertTrue(resposta.texto().contains("30 dias de férias"));
        assertEquals("manual.md", resposta.fontes().get(0).chunk().fonte());
    }

    @Test
    void naoInventaRespostaQuandoNaoHaTrechoRelevante() {
        Resposta resposta = rag.perguntar("Qual é a capital da Austrália?");

        assertEquals(RagService.SEM_RESULTADO, resposta.texto());
        assertTrue(resposta.fontes().isEmpty());
    }
}
