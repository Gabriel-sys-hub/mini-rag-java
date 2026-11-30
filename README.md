# mini-rag-java

Um **RAG em Java puro**, sem frameworks: divide documentos em trechos, gera embeddings, guarda os vetores em memória, busca por similaridade de cosseno e gera a resposta. Roda no terminal, **sem custo e sem chave de API**.

A ideia é mostrar o que acontece "por baixo" de bibliotecas como Spring AI ou LangChain4j: cada etapa do RAG é uma classe pequena e testada.

## Como funciona

```mermaid
flowchart LR
    subgraph Indexação
        A[Pasta docs/<br/>.md e .txt] --> B[TextChunker<br/>divide em trechos]
        B --> C[ProvedorDeEmbeddings<br/>texto vira vetor]
        C --> D[(ArmazemVetorial<br/>em memória)]
    end
    subgraph Consulta
        E[Pergunta] --> F[Embedding da pergunta]
        F --> G[Busca por cosseno<br/>top-k + score mínimo]
        D --> G
        G --> H[GeradorDeResposta]
        H --> I[Resposta + fontes]
    end
```

Dois modos, trocáveis por interface (`ProvedorDeEmbeddings` e `GeradorDeResposta`):

| Modo | Embeddings | Resposta | Precisa instalar |
|------|-----------|----------|------------------|
| `offline` (padrão) | Hashing de palavras (`EmbeddingPorHash`) | Trecho mais relevante (`GeradorExtrativo`) | Só o JDK |
| `ollama` | Modelo semântico local (`nomic-embed-text`) | LLM local (`llama3.2`) | [Ollama](https://ollama.com) |

> O modo `offline` compara **palavras**, não significado. É ótimo para entender o fluxo, mas "carro" e "automóvel" não são vistos como parecidos. Para busca semântica de verdade, use o modo `ollama`.

## Conceitos de Java usados

`record` · interfaces e injeção por construtor (Strategy) · `enum` · `switch` com setas · Streams e `Comparator` · `try-with-resources` · `java.nio.file` · `java.net.http.HttpClient` · text blocks · exceções próprias · testes com JUnit 5.

## Estrutura

```
src/main/java/dev/gabriel/minirag
├── Main.java            # terminal interativo e leitura de argumentos
├── model/               # Chunk, Resultado, Resposta (records)
├── texto/               # TextChunker, CarregadorDeDocumentos
├── embedding/           # ProvedorDeEmbeddings, EmbeddingPorHash
├── armazenamento/       # ArmazemVetorial (similaridade de cosseno)
├── geracao/             # GeradorDeResposta, GeradorExtrativo
├── rag/                 # RagService (orquestra indexação e consulta)
└── ollama/              # ClienteOllama, EmbeddingOllama, GeradorOllama
```

## Como rodar

Requisitos: JDK 21 e Maven 3.9+ (ou apenas o IntelliJ, que traz o Maven).

```bash
mvn -q compile exec:java -Dexec.args="--docs docs"
```

Exemplo de uso:

```
Indexando 1 documento(s) em modo OFFLINE...
Pronto: 5 trechos indexados.

Pergunta (ou 'sair'): Quantos dias de férias eu tenho?

Resposta:
Trecho mais relevante encontrado:
## Férias
Todo colaborador tem direito a 30 dias de férias após 12 meses de trabalho.
...
Fontes:
  [1] manual-onboarding.md (trecho 1, similaridade 0.47)
```

Para usar seus próprios documentos, aponte para outra pasta: `-Dexec.args="--docs minha-pasta"`.

### Modo Ollama (opcional, gratuito)

```bash
ollama pull nomic-embed-text
ollama pull llama3.2
mvn -q compile exec:java -Dexec.args="--docs docs --modo ollama"
```

Variáveis opcionais: `OLLAMA_URL`, `OLLAMA_EMBED_MODEL`, `OLLAMA_CHAT_MODEL`.

### Opções

| Opção | Padrão | Descrição |
|-------|--------|-----------|
| `--docs` | `docs` | Pasta com arquivos `.md` e `.txt` |
| `--modo` | `offline` | `offline` ou `ollama` |
| `--top-k` | `3` | Quantos trechos recuperar |
| `--min-score` | `0.20` (offline) / `0.40` (ollama) | Similaridade mínima para considerar um trecho |

## Testes

```bash
mvn test
```

## Decisões de projeto

- **Sem frameworks:** o foco é mostrar entendimento de Java e do fluxo de RAG.
- **Interfaces nos pontos de variação:** trocar embeddings ou gerador não exige mexer no `RagService`.
- **Sem contexto relevante, sem resposta inventada:** se nenhum trecho passa do score mínimo, o programa diz que não encontrou.

## Limitações e próximos passos

- [ ] Suporte a PDF
- [ ] Persistir o índice em disco para não reindexar a cada execução
- [ ] Busca híbrida (palavras + semântica)
- [ ] Resposta do LLM em streaming
