"use strict";

/* ============================================================
 * CardGame Manager - cliente da API REST (somente HTTP/Fetch)
 * ============================================================ */

// Altere aqui se o backend rodar em outra porta/host.
const API_URL = "http://localhost:8081/api";

const TIPOS = { CRIATURA: "Criatura", FEITICO: "Feitiço", ARTEFATO: "Artefato" };
const RARIDADES = { COMUM: "Comum", INCOMUM: "Incomum", RARA: "Rara", EPICA: "Épica", LENDARIA: "Lendária" };

/* ---------------------- camada HTTP ---------------------- */

class ApiError extends Error {
  constructor(status, corpo) {
    super((corpo && corpo.mensagem) || `Erro inesperado (HTTP ${status})`);
    this.status = status;
    this.corpo = corpo;
  }
}

async function api(caminho, { method = "GET", body } = {}) {
  const opcoes = { method };
  if (body !== undefined) {
    opcoes.headers = { "Content-Type": "application/json" };
    opcoes.body = JSON.stringify(body);
  }

  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, opcoes);
  } catch (e) {
    throw new ApiError(0, { mensagem: `Não foi possível conectar à API (${API_URL}). O backend está rodando?` });
  }

  if (resposta.status === 204) return null;

  let corpo = null;
  try { corpo = await resposta.json(); } catch (e) { /* sem corpo JSON */ }

  if (!resposta.ok) throw new ApiError(resposta.status, corpo);
  return corpo;
}

/* ---------------------- helpers de UI ---------------------- */

const $ = (sel, raiz = document) => raiz.querySelector(sel);

function toast(mensagem, tipo = "ok") {
  const el = document.createElement("div");
  el.className = "toast" + (tipo === "erro" ? " erro-toast" : tipo === "aviso" ? " aviso-toast" : "");
  el.textContent = mensagem;
  $("#toasts").appendChild(el);
  setTimeout(() => el.remove(), 5000);
}

function limparErros(form) {
  form.querySelectorAll(".erro").forEach(e => (e.textContent = ""));
  form.querySelectorAll("label.invalido").forEach(l => l.classList.remove("invalido"));
}

function mostrarErrosDeCampo(form, campos) {
  for (const [campo, msg] of Object.entries(campos)) {
    const span = form.querySelector(`[data-erro="${campo}"]`);
    if (span) {
      span.textContent = msg;
      span.closest("label").classList.add("invalido");
    }
  }
}

/** Traduz erros da API em feedback visual amigável. */
function tratarErro(err, form) {
  if (!(err instanceof ApiError)) {
    console.error(err);
    toast("Ocorreu um erro inesperado na interface.", "erro");
    return;
  }
  if (err.status === 400 && err.corpo && err.corpo.campos && form) {
    mostrarErrosDeCampo(form, err.corpo.campos);
    toast("Corrija os campos destacados e tente novamente.", "aviso");
  } else if (err.status === 409) {
    toast(err.message, "aviso");
  } else {
    toast(err.message, "erro");
  }
}

function celula(texto) {
  const td = document.createElement("td");
  td.textContent = texto ?? "—";
  return td;
}

function botao(rotulo, classe, aoClicar) {
  const b = document.createElement("button");
  b.type = "button";
  b.className = "btn pequeno " + classe;
  b.textContent = rotulo;
  b.addEventListener("click", aoClicar);
  return b;
}

function numeroOuNulo(valor) {
  return valor === "" || valor === null || valor === undefined ? null : Number(valor);
}

async function comBotaoOcupado(botaoEl, fn) {
  botaoEl.disabled = true;
  try { await fn(); } finally { botaoEl.disabled = false; }
}

/* ---------------------- navegação por abas ---------------------- */

document.querySelectorAll(".aba").forEach(aba => {
  aba.addEventListener("click", () => {
    document.querySelectorAll(".aba").forEach(a => a.classList.toggle("ativa", a === aba));
    document.querySelectorAll(".view").forEach(v => (v.hidden = v.id !== "view-" + aba.dataset.view));
  });
});

/* ============================================================
 * COLEÇÕES
 * ============================================================ */

const formColecao = $("#form-colecao");
let colecoes = [];

async function carregarColecoes() {
  try {
    colecoes = await api("/colecoes");
    renderColecoes();
    preencherSelectColecoes();
  } catch (err) {
    tratarErro(err);
  }
}

function renderColecoes() {
  const tbody = $("#tbody-colecoes");
  tbody.replaceChildren();
  colecoes.forEach(c => {
    const tr = document.createElement("tr");
    tr.append(celula(c.id), celula(c.nome), celula(c.descricao));
    const acoes = document.createElement("td");
    acoes.className = "acoes-cel";
    acoes.append(botao("Excluir", "perigo", () => excluirColecao(c)));
    tr.append(acoes);
    tbody.append(tr);
  });
  $("#vazio-colecoes").hidden = colecoes.length > 0;
}

function preencherSelectColecoes() {
  const select = formCarta.elements.colecaoId;
  const valorAtual = select.value;
  select.replaceChildren(new Option("Selecione…", ""));
  colecoes.forEach(c => select.append(new Option(c.nome, c.id)));
  select.value = valorAtual;
}

formColecao.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  limparErros(formColecao);
  const dados = {
    nome: formColecao.elements.nome.value,
    descricao: formColecao.elements.descricao.value || null,
  };
  await comBotaoOcupado($("#btn-salvar-colecao"), async () => {
    try {
      await api("/colecoes", { method: "POST", body: dados });
      formColecao.reset();
      toast("Coleção criada com sucesso!");
      await carregarColecoes();
    } catch (err) {
      tratarErro(err, formColecao);
    }
  });
});

async function excluirColecao(colecao) {
  if (!confirm(`Excluir a coleção "${colecao.nome}"?`)) return;
  try {
    await api(`/colecoes/${colecao.id}`, { method: "DELETE" });
    toast("Coleção excluída.");
    await carregarColecoes();
  } catch (err) {
    tratarErro(err); // 409 quando há cartas vinculadas
  }
}

/* ============================================================
 * CARTAS
 * ============================================================ */

const formCarta = $("#form-carta");
let cartaEmEdicao = null;

async function carregarCartas() {
  const params = new URLSearchParams();
  const nome = $("#filtro-nome").value.trim();
  const raridade = $("#filtro-raridade").value;
  if (nome) params.set("nome", nome);
  if (raridade) params.set("raridade", raridade);

  try {
    const cartas = await api("/cartas" + (params.toString() ? "?" + params : ""));
    renderCartas(cartas);
    marcarApi(true);
  } catch (err) {
    marcarApi(err.status !== 0);
    tratarErro(err);
  }
}

function renderCartas(cartas) {
  const tbody = $("#tbody-cartas");
  tbody.replaceChildren();

  cartas.forEach(c => {
    const tr = document.createElement("tr");

    const tdRaridade = document.createElement("td");
    const badge = document.createElement("span");
    badge.className = "badge raridade-" + c.raridade.toLowerCase();
    badge.textContent = RARIDADES[c.raridade] || c.raridade;
    tdRaridade.append(badge);

    tr.append(
      celula(c.id),
      celula(c.nome),
      celula(c.colecao ? c.colecao.nome : null), // dado vindo da 2ª tabela (JOIN)
      celula(TIPOS[c.tipo] || c.tipo),
      tdRaridade,
      celula(c.custoMana),
      celula(c.ataque),
      celula(c.defesa)
    );

    const acoes = document.createElement("td");
    acoes.className = "acoes-cel";
    acoes.append(
      botao("Editar", "", () => iniciarEdicao(c)),
      botao("Excluir", "perigo", () => excluirCarta(c))
    );
    tr.append(acoes);
    tbody.append(tr);
  });

  $("#vazio-cartas").hidden = cartas.length > 0;
}

function iniciarEdicao(carta) {
  cartaEmEdicao = carta;
  limparErros(formCarta);
  const f = formCarta.elements;
  f.nome.value = carta.nome;
  f.colecaoId.value = carta.colecao ? carta.colecao.id : "";
  f.tipo.value = carta.tipo;
  f.raridade.value = carta.raridade;
  f.custoMana.value = carta.custoMana ?? "";
  f.ataque.value = carta.ataque ?? "";
  f.defesa.value = carta.defesa ?? "";
  f.descricao.value = carta.descricao ?? "";

  $("#titulo-form-carta").textContent = `Editando carta #${carta.id}`;
  $("#btn-salvar-carta").textContent = "Atualizar carta";
  $("#btn-cancelar-carta").hidden = false;
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function sairDaEdicao() {
  cartaEmEdicao = null;
  formCarta.reset();
  limparErros(formCarta);
  $("#titulo-form-carta").textContent = "Nova carta";
  $("#btn-salvar-carta").textContent = "Salvar carta";
  $("#btn-cancelar-carta").hidden = true;
}

$("#btn-cancelar-carta").addEventListener("click", sairDaEdicao);

formCarta.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  limparErros(formCarta);

  const f = formCarta.elements;
  const dados = {
    nome: f.nome.value,
    tipo: f.tipo.value || null,
    raridade: f.raridade.value || null,
    custoMana: numeroOuNulo(f.custoMana.value),
    ataque: numeroOuNulo(f.ataque.value),
    defesa: numeroOuNulo(f.defesa.value),
    descricao: f.descricao.value || null,
    colecaoId: numeroOuNulo(f.colecaoId.value),
  };

  await comBotaoOcupado($("#btn-salvar-carta"), async () => {
    try {
      if (cartaEmEdicao) {
        await api(`/cartas/${cartaEmEdicao.id}`, { method: "PUT", body: dados });
        toast("Carta atualizada com sucesso!");
      } else {
        await api("/cartas", { method: "POST", body: dados });
        toast("Carta criada com sucesso!");
      }
      sairDaEdicao();
      await carregarCartas();
    } catch (err) {
      tratarErro(err, formCarta);
    }
  });
});

async function excluirCarta(carta) {
  if (!confirm(`Excluir a carta "${carta.nome}"?`)) return;
  try {
    await api(`/cartas/${carta.id}`, { method: "DELETE" });
    toast("Carta excluída.");
    if (cartaEmEdicao && cartaEmEdicao.id === carta.id) sairDaEdicao();
    await carregarCartas();
  } catch (err) {
    tratarErro(err);
  }
}

/* filtros */
let temporizador;
$("#filtro-nome").addEventListener("input", () => {
  clearTimeout(temporizador);
  temporizador = setTimeout(carregarCartas, 300);
});
$("#filtro-raridade").addEventListener("change", carregarCartas);

/* ---------------------- status da API ---------------------- */

function marcarApi(online) {
  const el = $("#status-api");
  el.className = "status " + (online ? "online" : "offline");
  el.textContent = online ? "API online" : "API offline";
}

/* ---------------------- inicialização ---------------------- */

(async function iniciar() {
  await carregarColecoes();
  await carregarCartas();
})();
