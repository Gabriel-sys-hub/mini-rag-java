package dev.gabriel.minirag.ollama;

/** Falha ao conversar com o servidor Ollama local. */
public class OllamaException extends RuntimeException {

    public OllamaException(String mensagem) {
        super(mensagem);
    }

    public OllamaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
