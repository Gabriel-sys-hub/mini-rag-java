const $ = (id) => document.getElementById(id);
const sugestoes = ["Quantos dias de férias eu tenho?", "Qual o limite de alimentação em viagens?", "Como funciona o trabalho remoto?"];

function el(tag, classe, texto) {
  const e = document.createElement(tag);
  if (classe) e.className = classe;
  if (texto !== undefined) e.textContent = texto; // textContent evita injeção de HTML
  return e;
}

function mostrarCarregando() {
  const caixa = $("resultado");
  caixa.replaceChildren(el("div", "skeleton"), el("div", "skeleton"));
}

function mostrarErro(mensagem) {
  $("resultado").replaceChildren(el("p", "notice", mensagem));
}

function mostrarResposta(dados) {
  const caixa = $("resultado");
  caixa.replaceChildren(el("p", "answer", dados.resposta));
  if (!dados.fontes.length) return;

  caixa.append(el("h2", "sources-title", "Trechos usados na resposta"));
  for (const f of dados.fontes) {
    const cartao = el("article", "source");
    const cabecalho = el("div", "source-head");
    cabecalho.append(el("span", "", `${f.fonte}, trecho ${f.indice}`));

    const medidor = el("span", "gauge", `${Math.round(f.score * 100)}% parecido`);
    const barra = el("i");
    const preenchimento = el("b");
    preenchimento.style.width = `${Math.min(100, Math.round(f.score * 100))}%`;
    barra.append(preenchimento);
    medidor.prepend(barra);
    cabecalho.append(medidor);

    cartao.append(cabecalho, el("p", "source-text", f.trecho));
    caixa.append(cartao);
  }
}

async function perguntar(pergunta) {
  const botao = document.querySelector("#form button");
  botao.disabled = true;
  mostrarCarregando();
  try {
    const resposta = await fetch("/api/perguntar?q=" + encodeURIComponent(pergunta));
    const dados = await resposta.json();
    if (!resposta.ok) throw new Error(dados.erro);
    mostrarResposta(dados);
  } catch (erro) {
    mostrarErro(erro.message || "Não foi possível consultar os documentos. Verifique se o servidor está rodando.");
  } finally {
    botao.disabled = false;
  }
}

$("form").addEventListener("submit", (e) => {
  e.preventDefault();
  const pergunta = $("q").value.trim();
  if (pergunta) perguntar(pergunta);
});

for (const texto of sugestoes) {
  const chip = el("button", "chip", texto);
  chip.type = "button";
  chip.addEventListener("click", () => { $("q").value = texto; perguntar(texto); });
  $("chips").append(chip);
}

$("tema").addEventListener("click", () => {
  const novo = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = novo;
  try { localStorage.setItem("tema", novo); } catch (e) { /* armazenamento indisponível */ }
});
