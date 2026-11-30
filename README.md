<div align="center">

# mini-rag-java

**RAG em Java puro: sem frameworks, sem API paga, sem banco de dados.**
Faça perguntas sobre seus documentos direto no terminal e veja de onde veio cada resposta.

![Java 21](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/testes-JUnit%205-25A162?logo=junit5&logoColor=white)
![Custo zero](https://img.shields.io/badge/custo-zero-brightgreen)

</div>

---

## Sobre o projeto

Bibliotecas como Spring AI e LangChain4j escondem boa parte do que acontece num RAG (Retrieval-Augmented Generation). Este projeto faz o caminho inverso: **cada etapa é uma classe pequena, legível e testada**, para deixar claro como a busca por documentos e a geração de respostas funcionam por baixo.

- Divide documentos em trechos (*chunking*)
- Transforma texto em vetores (*embeddings*)
- Busca os trechos mais parecidos com a pergunta (similaridade de cosseno)
- Gera a resposta e **mostra as fontes** usadas
- Quando nada relevante é encontrado, **diz que não sabe** em vez de inventar

## Demonstração

```text
$ mvn -q compile exec:java
Indexando 1 documento(s) em modo OFFLINE...
Pronto: 5 trechos indexados.

Pergunta (ou 'sair'): Quantos dias de férias eu tenho?

Resposta:
Trecho mais relevante encontrado:
## Férias
Todo colaborador tem direito a 30 dias de férias após 12 meses de trabalho.
As férias podem ser divididas em até três períodos, e nenhum deles pode ter menos de 5 dias corridos.
O pedido deve ser feito com pelo menos 30 dias de antecedência pelo portal do RH.

Fontes:
  [1] manual-onboarding.md (trecho 1, similaridade 0.47)
      ## Férias Todo colaborador tem direito a 30 dias de férias após 12 meses de trabalho. As férias pode...
  [2] manual-onboarding.md (trecho 3, similaridade 0.28)
      ## Trabalho remoto A empresa adota o modelo híbrido: 3 dias remotos e 2 dias presenciais por semana....

Pergunta (ou 'sair'): Qual a capital da Austrália?

Resposta:
Não encontrei essa informação nos documentos.
```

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

O `RagService` orquestra as duas fases, mas não conhece as implementações concretas: ele depende apenas das interfaces `ProvedorDeEmbeddings` e `GeradorDeResposta`. É isso que permite trocar o modo de execução sem mexer na lógica do RAG.

## Modos de execução

| | `offline` (padrão) | `ollama` (opcional) |
|---|---|---|
| **Embeddings** | Hashing de palavras (`EmbeddingPorHash`) | Modelo semântico local (`nomic-embed-text`) |
| **Resposta** | Trecho mais relevante (`GeradorExtrativo`) | LLM local (`llama3.2`) |
| **Precisa instalar** | Só o JDK | [Ollama](https://ollama.com) |
| **Custo** | Zero | Zero (roda no seu computador) |

> **Atenção:** o modo `offline` compara **palavras**, não significado. Ele é ideal para entender o fluxo, mas não percebe que "carro" e "automóvel" são parecidos. Para busca semântica de verdade, use o modo `ollama`.

## Como rodar

**Requisitos:** JDK 21 e Maven 3.9+ (ou o IntelliJ IDEA, que já traz o Maven).

```bash
git clone https://github.com/Gabriel-sys-hub/mini-rag-java.git
cd mini-rag-java
mvn -q compile exec:java
```

Por padrão ele lê os arquivos `.md` e `.txt` da pasta `docs/`. Digite suas perguntas e use `sair` para encerrar.

**Usando as opções:**

```bash
# Linux e macOS
mvn -q compile exec:java -Dexec.args="--docs minha-pasta --top-k 5"
```

```powershell
# Windows (PowerShell): o argumento inteiro precisa ficar entre aspas
mvn -q compile exec:java "-Dexec.args=--docs minha-pasta --top-k 5"
```

| Opção | Padrão | Descrição |
|---|---|---|
| `--docs` | `docs` | Pasta com os arquivos `.md` e `.txt` |
| `--modo` | `offline` | `offline` ou `ollama` |
| `--top-k` | `3` | Quantos trechos recuperar |
| `--min-score` | `0.20` (offline) / `0.40` (ollama) | Similaridade mínima para um trecho ser considerado |

### Modo Ollama

```bash
ollama pull nomic-embed-text
ollama pull llama3.2
```

```bash
mvn -q compile exec:java -Dexec.args="--modo ollama"
```

Variáveis de ambiente opcionais: `OLLAMA_URL`, `OLLAMA_EMBED_MODEL` e `OLLAMA_CHAT_MODEL`.

### Pelo IntelliJ

Abra a pasta do projeto, aguarde o Maven importar as dependências, abra `Main.java` e clique no ▶ ao lado do método `main`. Para passar opções, use **Run → Edit Configurations → Program arguments**.

### Interface web

Além do terminal, o projeto traz uma interface web servida pelo próprio Java (`com.sun.net.httpserver`, sem dependências extras):

```bash
mvn -q compile exec:java "-Dexec.args=--web"
```

Depois abra [http://localhost:8080](http://localhost:8080). Use `--porta 9000` para mudar a porta.

A interface fica em `src/main/resources/web` e foi pensada como um pequeno design system em CSS puro:

- **Tokens** de cor, tipografia, espaçamento e raio em variáveis CSS, com tema claro e escuro (respeita a preferência do sistema e guarda a escolha).
- **Componentes** reutilizáveis: botão, campo, chip, cartão de fonte com medidor de similaridade, aviso de erro e *skeleton* de carregamento.
- **Acessibilidade:** rótulos, foco visível, `aria-live` para a resposta, `prefers-reduced-motion` e conteúdo inserido com `textContent` (sem injeção de HTML).
- **Responsivo:** o formulário empilha em telas pequenas.

### Exemplo de funcionamento

Ao iniciar, o projeto indexa os arquivos `.md` e `.txt` da pasta `docs/`. Na interface, escreva uma pergunta ou escolha uma sugestão. O sistema busca os trechos mais relevantes e exibe uma resposta baseada neles, junto da fonte, do número do trecho e da similaridade encontrada.

**Pergunta:** Quantos dias de férias eu tenho?

![Interface respondendo sobre férias e mostrando os trechos usados](docs/images/pergunta-ferias.png)

**Pergunta:** Qual o limite de alimentação em viagens?

![Interface respondendo sobre o limite de alimentação em viagens](docs/images/pergunta-alimentacao.png)

**Pergunta:** Como funciona o trabalho remoto?

![Interface respondendo sobre trabalho remoto e mostrando a fonte](docs/images/pergunta-trabalho-remoto.png)

## Estrutura do projeto

```text
src/main/java/dev/gabriel/minirag
├── Main.java            # terminal interativo e leitura de argumentos
├── model/               # Chunk, Resultado, Resposta (records)
├── texto/               # TextChunker, CarregadorDeDocumentos
├── embedding/           # ProvedorDeEmbeddings, EmbeddingPorHash
├── armazenamento/       # ArmazemVetorial (similaridade de cosseno)
├── geracao/             # GeradorDeResposta, GeradorExtrativo
├── rag/                 # RagService (orquestra indexação e consulta)
├── ollama/              # ClienteOllama, EmbeddingOllama, GeradorOllama
└── web/                 # ServidorWeb (HTTP embutido); interface em resources/web
```

## Conceitos de Java presentes no código

| Conceito | Onde aparece |
|---|---|
| `record` | `Chunk`, `Resultado`, `Resposta`, `Config` |
| Interfaces e Strategy | `ProvedorDeEmbeddings`, `GeradorDeResposta` |
| Injeção de dependência por construtor | `RagService` |
| `enum` e `switch` com setas | `Main.Modo`, leitura de argumentos |
| Streams e `Comparator` | `ArmazemVetorial.buscar`, `EmbeddingPorHash.tokenizar` |
| `try-with-resources` e `java.nio.file` | `CarregadorDeDocumentos` |
| `java.net.http.HttpClient` | `ClienteOllama` |
| Exceções próprias | `OllamaException` |
| Text blocks | prompts do `GeradorOllama` |
| Testes com JUnit 5 | `src/test` |

## Testes

```bash
mvn test
```

Os testes cobrem o *chunking* (agrupamento, janelas com sobreposição, validação), os embeddings (normalização, acentos, similaridade), a busca vetorial (ordenação, `top-k`, score mínimo) e o fluxo completo do `RagService`, inclusive o caso em que nenhum trecho é relevante.

## Decisões de projeto

- **Sem frameworks:** o foco é mostrar entendimento de Java e do fluxo de RAG, não de uma biblioteca.
- **Interfaces nos pontos de variação:** trocar embeddings ou gerador não exige alterar o `RagService`.
- **Sem contexto, sem resposta inventada:** se nenhum trecho passa do score mínimo, o programa informa que não encontrou.
- **Índice em memória:** simples e suficiente para poucos documentos; o custo é reindexar a cada execução.

## Próximos passos

- [ ] Suporte a arquivos PDF
- [ ] Persistir o índice em disco para não reindexar a cada execução
- [ ] Busca híbrida (palavras + semântica)
- [ ] Resposta do LLM em streaming
- [ ] Versão com API REST (Spring Boot) reaproveitando o mesmo núcleo

## Autor

**Gabriel Pimentel Fernandes** — Desenvolvedor Fullstack

[LinkedIn](https://www.linkedin.com/in/gabrielpfernandes) · [GitHub](https://github.com/Gabriel-sys-hub) · [Portfólio](https://gabriel-sys-hub.github.io/MyPortifolio)
