package dev.gabriel.minirag.model;

import java.util.List;

/** Resposta final: o texto e os trechos que a embasaram. */
public record Resposta(String texto, List<Resultado> fontes) {
}
