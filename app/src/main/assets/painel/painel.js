/* Painel dos pais do Vagalume. Página simples, sem bibliotecas, servida pela própria TV. */
"use strict";

// ------------------------------------------------------------------ ícones (mesmos desenhos da TV)
const ICONES = {
  play: [["M6 3.5v17l14-8.5z"]],
  continuar: [["M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", 1], ["M10 8.5v7l6-3.5z"]],
  coracao: [["M12 21s-7.5-4.6-9.5-9.2C1 8.3 3.2 4.5 7 4.5c2.1 0 3.6 1.1 5 2.8 1.4-1.7 2.9-2.8 5-2.8 3.8 0 6 3.8 4.5 7.3C19.5 16.4 12 21 12 21z"]],
  estrela: [["M12 2l2.6 6.6L21 11l-6.4 2.4L12 20l-2.6-6.6L3 11l6.4-2.4z"]],
  pata: [["M3.8 9a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0M7.8 5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0M11.8 5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0M15.8 9a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0M12 10.5c3 0 6 4 6 6.5 0 2-1.6 3-3 3-1.2 0-2-.6-3-.6s-1.8.6-3 .6c-1.4 0-3-1-3-3 0-2.5 3-6.5 6-6.5z"]],
  livro: [["M3 5.5C5.5 4 9 4 12 6c3-2 6.5-2 9-.5V19c-2.5-1.5-6-1.5-9 .5-3-2-6.5-2-9-.5z", 1], ["M12 6v13.5", 1]],
  lua: [["M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z"]],
  musica: [["M9 18V5l11-2v13", 1], ["M6 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M17 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"]],
  carro: [["M2.5 14v-2.5l2.2-4.8c.3-.6.9-1 1.6-1h11.4c.7 0 1.3.4 1.6 1l2.2 4.8V14z"], ["M4.7 17.2a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0M14.7 17.2a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0"]],
  bola: [["M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", 1], ["M12 3c-3.2 3-3.2 15 0 18M12 3c3.2 3 3.2 15 0 18M3 12h18", 1]],
  foguete: [["M12 2.5c3 2 4.5 5.5 4.5 9.5v4h-9v-4c0-4 1.5-7.5 4.5-9.5z"], ["M7.5 12.5l-3 3.2V19l3-1.5zM16.5 12.5l3 3.2V19l-3-1.5z"], ["M10 17.5h4l-2 4.2z"]],
  flor: [["M8.8 7a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M8.8 17a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M3.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M13.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0"]],
  peixe: [["M2.5 12c2.5-4 6-5.5 9.5-5.5 3.2 0 5.5 2.2 7 5.5-1.5 3.3-3.8 5.5-7 5.5-3.5 0-7-1.5-9.5-5.5z"], ["M18 12l3.8-4v8z"]],
  sol: [["M7.5 12a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0 -9 0"], ["M12 1.8v2.4M12 19.8v2.4M1.8 12h2.4M19.8 12h2.4M4.8 4.8l1.7 1.7M17.5 17.5l1.7 1.7M4.8 19.2l1.7-1.7M17.5 6.5l1.7-1.7", 1]],
  dino: [["M3.5 20v-4c0-3 2-5 5-5h4V6c0-1.7 1.3-3 3-3h2c1.7 0 3 1.3 3 3v1.5h-4V12c0 3-1.5 5-3.5 6v2H10v-2H7.5v2z"]],
  pincel: [["M12 3a9 9 0 0 0 0 18c1.2 0 1.8-.8 1.8-1.7 0-1.2-1-1.6-1-2.6 0-.9.7-1.4 1.7-1.4H17a4 4 0 0 0 4-4C21 6.7 17 3 12 3z"]],
  claquete: [["M3 10h18v9.5a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 19.5z"], ["M2.6 6.2l16.6-3.4.8 3.9-16.6 3.4z"]],
  // ícones só do painel
  videos: [["M3 6.5A2.5 2.5 0 0 1 5.5 4h13A2.5 2.5 0 0 1 21 6.5v11a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 17.5z", 1], ["M10 9v6l5-3z"]],
  mais: [["M12 5v14M5 12h14", 1]],
  tv: [["M3 6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", 1], ["M8 21h8", 1]],
  pessoas: [["M8.5 11a3.5 3.5 0 1 0 0-7a3.5 3.5 0 1 0 0 7zM2 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6", 1], ["M16 11a3 3 0 1 0 0-6M17.5 14c2.6.4 4.5 2.6 4.5 5.5", 1]],
  ajustes: [["M4 7h10M18 7h2M4 17h4M12 17h8", 1], ["M14 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M8 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", 1]],
  lupa: [["M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0M20 20l-4-4", 1]],
  fechar: [["M6 6l12 12M18 6L6 18", 1]],
  alca: [["M8 6h.01M8 12h.01M8 18h.01M16 6h.01M16 12h.01M16 18h.01", 1]],
  lapis: [["M4 20h4L19 9l-4-4L4 16z", 1], ["M13.5 6.5l4 4", 1]],
  lixo: [["M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13", 1]],
  alerta: [["M12 3l10 18H2z", 1], ["M12 10v4M12 17.5h.01", 1]],
  foto: [["M3 7a2 2 0 0 1 2-2h2l2-2h6l2 2h2a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", 1], ["M8.5 12.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0", 1]],
  check: [["M5 12.5l4.5 4.5L19 7", 1]],
  baixar: [["M12 4v11M7 10l5 5 5-5M5 20h14", 1]],
  subir: [["M12 20V9M7 14l5-5 5 5M5 4h14", 1]],
  serie: [["M4 8h16v12H4z", 1], ["M7 5h10M9.5 2.5h5", 1]],
  brilho: [["M10 3l1.9 5.1L17 10l-5.1 1.9L10 17l-1.9-5.1L3 10l5.1-1.9z"], ["M18.5 13.5l.9 2.1 2.1.9-2.1.9-.9 2.1-.9-2.1-2.1-.9 2.1-.9z"], ["M18 2.5l.7 1.6 1.6.7-1.6.7-.7 1.6-.7-1.6-1.6-.7 1.6-.7z"]],
  relogio: [["M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", 1], ["M12 7v5l3 2", 1]],
};
const ICONES_CATEGORIA = ["pata", "livro", "musica", "estrela", "lua", "coracao", "carro", "bola", "foguete", "flor", "peixe", "sol", "dino", "pincel", "claquete"];

function icone(nome) {
  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("aria-hidden", "true");
  for (const [d, contorno] of (ICONES[nome] || ICONES.estrela)) {
    const p = document.createElementNS(ns, "path");
    p.setAttribute("d", d);
    if (contorno) { p.setAttribute("fill", "none"); p.setAttribute("stroke", "currentColor"); p.setAttribute("stroke-width", "2.2"); p.setAttribute("stroke-linecap", "round"); p.setAttribute("stroke-linejoin", "round"); }
    else p.setAttribute("fill", "currentColor");
    svg.appendChild(p);
  }
  return svg;
}

// ------------------------------------------------------------------ construir a página (sem innerHTML com dados)
function el(tag, attrs, ...filhos) {
  const [nome, ...classes] = tag.split(".");
  const e = document.createElement(nome || "div");
  if (classes.length) e.className = classes.join(" ");
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === undefined || v === null || v === false) continue;
    if (k.startsWith("on")) e.addEventListener(k.slice(2), v);
    else if (k === "class") e.className += " " + v;
    else if (k === "value") e.value = v;
    else if (k === "checked") e.checked = !!v;
    else e.setAttribute(k, v === true ? "" : v);
  }
  for (const f of filhos.flat(Infinity)) {
    if (f === null || f === undefined || f === false) continue;
    e.appendChild(f instanceof Node ? f : document.createTextNode(String(f)));
  }
  return e;
}
const $ = (s) => document.querySelector(s);
/** Troca o conteúdo de um elemento, ignorando os "vazios" (null/false). */
function trocar(alvo, ...filhos) { alvo.replaceChildren(...filhos.flat(Infinity).filter((f) => f !== null && f !== undefined && f !== false)); }

function avisar(texto, erro) {
  const a = $("#aviso");
  a.textContent = texto;
  a.className = "ver" + (erro ? " erro" : "");
  clearTimeout(avisar.t);
  avisar.t = setTimeout(() => (a.className = ""), erro ? 4200 : 2400);
}

// ------------------------------------------------------------------ conversa com a TV
class ErroApi extends Error { constructor(msg, status, dados) { super(msg); this.status = status; this.dados = dados; } }

async function api(metodo, caminho, corpo, tipo) {
  const opcoes = { method: metodo, headers: { "X-Vagalume": "1" }, credentials: "same-origin" };
  if (corpo !== undefined) {
    if (corpo instanceof Blob) { opcoes.body = corpo; opcoes.headers["Content-Type"] = tipo || corpo.type || "application/octet-stream"; }
    else { opcoes.body = JSON.stringify(corpo); opcoes.headers["Content-Type"] = "application/json"; }
  }
  let r;
  try { r = await fetch(caminho, opcoes); }
  catch (e) { marcarTv(false); throw new ErroApi("Não achei a TV. O Vagalume precisa estar aberto na TV, e o celular no mesmo Wi-Fi.", 0); }
  marcarTv(true);
  let dados = {};
  try { dados = await r.json(); } catch (e) { /* vazio */ }
  if (r.status === 401 && caminho !== "/api/entrar" && caminho !== "/api/pin") { estado.entrou = false; desenhar(); }
  if (!r.ok) throw new ErroApi(dados.erro || "Algo deu errado. Tente de novo.", r.status, dados);
  return dados;
}

function marcarTv(ok) { estado.tvOk = ok; const t = $(".topo .tv"); if (t) { t.classList.toggle("off", !ok); t.lastChild.textContent = ok ? "TV conectada" : "TV fora do ar"; } }

/** Endereço de imagem que o celular consegue abrir. */
function img(ref) {
  if (!ref) return "";
  if (ref.startsWith("imagem:")) return "/img/" + ref.slice(7);
  if (ref.startsWith("file:///android_asset/")) return "/asset/" + ref.slice(22);
  return ref;
}

function imagem(ref, alt) {
  const src = img(ref);
  if (!src) return el("div.vazio", {}, el("i"));
  return el("img", { src, alt: alt || "", loading: "lazy", referrerpolicy: "no-referrer" });
}

// ------------------------------------------------------------------ estado
const estado = {
  entrou: false, temPin: false, versao: "", tvOk: true,
  aba: "videos", dados: null, busca: "", filtro: "tudo",
  codigo: (location.hash.match(/c=([A-Za-z0-9]+)/) || [])[1] || "",
  serieParaAdicionar: null,
};
if (estado.codigo) history.replaceState(null, "", location.pathname); // o código não fica no histórico

async function carregarTudo() { estado.dados = await api("GET", "/api/tudo"); conferirVersao(estado.dados.versao); return estado.dados; }

// O app salvo na tela do celular pode estar com o painel antigo guardado: se a TV mudou de versão, recarrega uma vez.
const VERSAO_PAGINA = (() => { try { return new URL(document.currentScript.src).searchParams.get("v") || ""; } catch (e) { return ""; } })();
function conferirVersao(v) {
  if (!v || !VERSAO_PAGINA || v === VERSAO_PAGINA || sessionStorage.getItem("recarregou-" + v)) return;
  sessionStorage.setItem("recarregou-" + v, "1");
  location.reload();
}
document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible") api("GET", "/api/estado").then((e) => conferirVersao(e.versao)).catch(() => null);
});

async function iniciar() {
  trocar($("#app"), el("div.carregando", {}, el("div.girando")));
  try {
    const e = await api("GET", "/api/estado");
    Object.assign(estado, { entrou: e.entrou, temPin: e.temPin, versao: e.versao, espera: e.esperaSeg });
    conferirVersao(e.versao);
    if (estado.entrou) await carregarTudo();
  } catch (err) {
    trocar($("#app"), el("div.entrar", {}, logo(), el("p", {}, err.message), el("button.btn.forte", { onclick: iniciar }, "Tentar de novo")));
    return;
  }
  desenhar();
}

function logo() { return el("div.logo", {}, "vagalume", el("i")); }

function desenhar() {
  fecharTodas();
  estado.pendente = false;
  if (!estado.entrou) return telaEntrar();
  const conteudo = el("main");
  const telas = { videos: telaVideos, adicionar: telaAdicionar, inicio: telaInicioTv, perfis: telaPerfis, mais: telaMais };
  (telas[estado.aba] || telaVideos)(conteudo);
  trocar($("#app"), topo(), conteudo, navegacao());
  window.scrollTo(0, 0);
}

function topo() {
  return el("header.topo", {}, logo(), el("span.sub", {}, "painel dos pais"),
    el("span.tv" + (estado.tvOk ? "" : ".off"), {}, el("b"), estado.tvOk ? "TV conectada" : "TV fora do ar"));
}

function navegacao() {
  const item = (aba, ic, nome, extra) => el("button" + (estado.aba === aba ? ".ativo" : "") + (extra || ""), {
    onclick: async () => {
      if (estado.pendente && aba !== estado.aba && !(await confirmar("Ainda não foi para a TV", "Você leu o link, mas não tocou em \"Colocar na TV\". Se sair agora, o vídeo não entra.", "Sair sem colocar", true))) return;
      estado.pendente = false;
      estado.aba = aba; if (aba !== "adicionar") estado.serieParaAdicionar = null; desenhar();
    }, "aria-label": nome,
  }, extra ? el("span.bola", {}, icone(ic)) : icone(ic), nome);
  return el("nav.nav", {},
    item("videos", "videos", "Vídeos"),
    item("inicio", "tv", "Na TV"),
    item("adicionar", "mais", "Adicionar", ".mais-grande"),
    item("perfis", "relogio", "Tempo"),
    item("mais", "ajustes", "Mais"));
}

// ------------------------------------------------------------------ entrar / PIN
function telaEntrar() {
  const criando = !estado.temPin || estado.esqueci;
  const precisaCodigo = criando && !estado.codigo;
  const pin = el("input.entrada.pin", { type: "password", inputmode: "numeric", pattern: "[0-9]*", maxlength: 8, autocomplete: criando ? "new-password" : "current-password", placeholder: "••••", "aria-label": "PIN" });
  const pin2 = el("input.entrada.pin", { type: "password", inputmode: "numeric", pattern: "[0-9]*", maxlength: 8, autocomplete: "new-password", placeholder: "••••", "aria-label": "Repita o PIN" });
  const codigo = el("input.entrada", { value: estado.codigo, maxlength: 6, autocapitalize: "characters", placeholder: "Ex.: K7PQ2M", style: "text-align:center;letter-spacing:6px;font-size:22px" });
  const botao = el("button.btn.forte.largo", { type: "submit" }, criando ? "Criar PIN e entrar" : "Entrar");
  const erro = el("p", { style: "color:var(--perigo);min-height:22px;margin:10px 0 0" });

  async function enviar(ev) {
    ev.preventDefault();
    erro.textContent = "";
    if (!/^\d{4,8}$/.test(pin.value)) { erro.textContent = "O PIN precisa ter de 4 a 8 números."; return; }
    if (criando && pin.value !== pin2.value) { erro.textContent = "Os dois PINs não são iguais."; return; }
    botao.disabled = true;
    try {
      if (criando) await api("POST", "/api/pin", { pin: pin.value, codigo: (codigo.value || "").trim().toUpperCase() });
      else await api("POST", "/api/entrar", { pin: pin.value });
      estado.entrou = true; estado.temPin = true; estado.esqueci = false; estado.codigo = "";
      await carregarTudo();
      avisar(criando ? "PIN criado. Bem-vindo!" : "Oi de novo!");
      desenhar();
    } catch (e) {
      erro.textContent = e.message; botao.disabled = false; pin.value = ""; pin.focus();
    }
  }

  const form = el("form", { onsubmit: enviar },
    criando
      ? [el("h1", {}, estado.esqueci ? "Criar um PIN novo" : "Vamos criar seu PIN"),
         el("p", {}, "O PIN protege o painel. Só quem souber o PIN muda os vídeos da TV."),
         precisaCodigo ? el("label.campo", {}, el("span", {}, "Código que aparece na TV (botão ☰ do controle)"), codigo) : null,
         el("label.campo", {}, el("span", {}, "PIN novo (4 a 8 números)"), pin),
         el("label.campo", {}, el("span", {}, "Repita o PIN"), pin2)]
      : [el("h1", {}, "Digite o PIN"), el("p", {}, "O mesmo que você criou na primeira vez."), el("label.campo", {}, pin)],
    erro, botao,
    !criando ? el("p", {}, el("a", { href: "#", onclick: (e) => { e.preventDefault(); estado.esqueci = true; telaEntrar(); } }, "Esqueci o PIN")) : null,
    estado.esqueci ? el("p.miuda", {}, "Para trocar o PIN, aperte o botão ☰ no controle da TV e leia o QR de novo (ou digite o código que aparece lá).") : null,
    estado.esqueci && estado.temPin ? el("p", {}, el("a", { href: "#", onclick: (e) => { e.preventDefault(); estado.esqueci = false; telaEntrar(); } }, "Lembrei, voltar")) : null,
  );
  trocar($("#app"), el("div.entrar", {}, logo(), form));
  setTimeout(() => (precisaCodigo ? codigo : pin).focus(), 50);
}

// ------------------------------------------------------------------ vídeos
function nomeCategoria(id) { const c = estado.dados.categorias.find((x) => x.id === id); return c ? c.nome : ""; }
function serieDe(id) { return estado.dados.series.find((s) => s.id === id); }
function episodiosDe(id) { return estado.dados.videos.filter((v) => v.serie === id).sort((a, b) => (a.episodio ?? 1e9) - (b.episodio ?? 1e9) || a.adicionadoEm - b.adicionadoEm); }
function minutos(v) { return v.duracaoMin > 0 ? v.duracaoMin + " min" : (v.fonte === "YOUTUBE" ? "YouTube" : "Vídeo"); }
function semAcento(s) { return (s || "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase(); }

function telaVideos(main) {
  const d = estado.dados;
  main.append(el("div.titulo-acao", {}, el("h1", {}, "Vídeos"),
    d.videos.some((v) => !v.teste) ? el("button.btn.pequeno", { onclick: arrumarNomes }, icone("brilho"), "Arrumar nomes") : null));
  const semTempo = el("div");
  main.append(semTempo);
  avisoSemTempo(semTempo);

  if (d.temTeste) {
    main.append(el("div.caixa.destaque-amarelo", {},
      el("b", {}, "Os vídeos de exemplo ainda estão na TV."),
      el("p.dica", { style: "margin:6px 0 12px" }, "Quando você colocar os seus, pode apagar os exemplos de uma vez."),
      el("div.botoes", { style: "margin:0" },
        el("button.btn.forte", { onclick: () => { estado.aba = "adicionar"; desenhar(); } }, icone("mais"), "Adicionar vídeo"),
        el("button.btn", { onclick: apagarExemplos }, "Apagar exemplos"))));
  }

  const lista = el("div");
  const busca = el("input.entrada", { type: "search", placeholder: "Procurar", value: estado.busca, oninput: (e) => { estado.busca = e.target.value; preencher(); } });
  const filtros = [["tudo", "Tudo"], ["series", "Séries"], ["soltos", "Filmes e vídeos"], ["escondidos", "Escondidos"], ...d.categorias.map((c) => ["c:" + c.id, c.nome])];
  const barra = el("div.filtros");
  for (const [id, nome] of filtros) {
    barra.append(el("button.chip" + (estado.filtro === id ? ".sim" : ""), { onclick: () => { estado.filtro = id; desenhar(); } }, nome));
  }
  main.append(el("div.busca", {}, icone("lupa"), busca), barra, lista);

  function preencher() {
    const termo = semAcento(estado.busca.trim());
    const f = estado.filtro;
    const cartoes = [];
    const vistos = new Set();
    const videos = [...d.videos].sort((a, b) => b.adicionadoEm - a.adicionadoEm);
    for (const v of videos) {
      const s = v.serie ? serieDe(v.serie) : null;
      if (f === "soltos" && s) continue;
      if (f === "series" && !s) continue;
      if (f === "escondidos" && v.publicado) continue;
      if (f.startsWith("c:") && !v.categorias.includes(f.slice(2))) continue;
      if (s && f !== "escondidos") {
        if (vistos.has(s.id)) continue;
        vistos.add(s.id);
        if (termo && !semAcento(s.titulo).includes(termo) && !episodiosDe(s.id).some((e) => semAcento(e.titulo).includes(termo))) continue;
        cartoes.push(cartaoSerie(s));
      } else {
        if (termo && !semAcento(v.titulo).includes(termo)) continue;
        cartoes.push(cartaoVideo(v));
      }
    }
    if (f === "series" || f === "tudo") {
      for (const s of d.series) if (!vistos.has(s.id) && (!termo || semAcento(s.titulo).includes(termo))) cartoes.push(cartaoSerie(s));
    }
    trocar(lista, cartoes.length ? el("div.grade", {}, cartoes) : el("div.vazio-grande", {},
      el("div.lua", {}, icone("lua")),
      d.videos.length ? "Nada encontrado." : "Ainda não tem vídeo. Toque no + para colocar o primeiro.",
    ));
  }
  preencher();
}

/** Mostra o que dá para organizar (nomes, episódio solto, filmes) e aplica só o que o pai deixar marcado. */
async function arrumarNomes() {
  const corpo = el("div", {}, el("div.carregando", {}, el("div.girando")));
  abrirJanela("Arrumar nomes", corpo);
  let r;
  try { r = await api("POST", "/api/organizar", { aplicar: false }); }
  catch (e) { trocar(corpo, el("div.alerta", {}, icone("alerta"), e.message)); return; }
  if (!r.mudancas.length) {
    trocar(corpo, el("div.vazio-grande", {}, el("div.lua", {}, icone("check")), "Está tudo organizado."));
    return;
  }
  const marcadas = new Set(r.mudancas.map((m) => m.chave));
  const rotulo = { nome: "Nome", serie: "Nome da série", "serie-de": "Entra na série", filme: "Vai para Filmes" };
  const botao = el("button.btn.forte.largo", {});
  const contar = () => { trocar(botao, icone("check"), "Arrumar " + marcadas.size + (marcadas.size === 1 ? " item" : " itens")); botao.disabled = !marcadas.size; };
  const lista = el("ul.lista-eps.arrumar", {}, r.mudancas.map((m) => el("li", {},
    el("input", { type: "checkbox", checked: true, style: "width:22px;height:22px;accent-color:#FFE27A;flex:none", onchange: (e) => { e.target.checked ? marcadas.add(m.chave) : marcadas.delete(m.chave); contar(); } }),
    m.capa ? imagem(m.capa, "") : null,
    el("div.t", {}, el("small", {}, rotulo[m.tipo] || ""), el("s", {}, m.de), el("b", {}, m.tipo === "filme" ? "→ fileira Filmes" : "→ " + m.para)))));
  contar();
  botao.addEventListener("click", async () => {
    botao.disabled = true;
    try {
      const res = await api("POST", "/api/organizar", { aplicar: true, chaves: [...marcadas] });
      await carregarTudo();
      fecharJanela();
      avisar(res.feitas ? "Pronto! A TV já está organizada." : "Nada mudou.");
      desenhar();
    } catch (e) { avisar(e.message, true); botao.disabled = false; }
  });
  trocar(corpo,
    el("p.dica", {}, "Tirei dos nomes o que veio do YouTube e só atrapalha (\"episódio completo\", \"desenho animado\", nome do canal...). Desmarque o que não quiser."),
    lista, el("div", { style: "height:12px" }), botao);
}

function cartaoVideo(v) {
  const destaque = estado.dados.destaque === "v:" + v.id;
  return el("div.capa" + (v.publicado ? "" : ".escondido"), { onclick: () => editarVideo(v.id), role: "button", tabindex: 0 },
    el("div.img", {}, imagem(v.capa, ""),
      destaque ? el("span.selo.amarelo", {}, "Destaque") : null,
      !v.publicado ? el("span.selo", {}, "Escondido") : null,
      v.teste ? el("span.selo.dir", {}, "Exemplo") : null),
    el("div.nome", {}, v.titulo),
    el("div.meta", {}, [v.serie && v.episodio ? "Ep. " + v.episodio : null, minutos(v), v.categorias.map(nomeCategoria).filter(Boolean)[0]].filter(Boolean).join(" · ")));
}

function cartaoSerie(s) {
  const eps = episodiosDe(s.id);
  const destaque = estado.dados.destaque === "s:" + s.id;
  return el("div.capa.pilha", { onclick: () => editarSerie(s.id), role: "button", tabindex: 0 },
    el("div.img", {}, imagem(s.capa || (eps[0] && eps[0].capa), ""),
      destaque ? el("span.selo.amarelo", {}, "Destaque") : el("span.selo", {}, "Série"),
      s.teste ? el("span.selo.dir", {}, "Exemplo") : null),
    el("div.nome", {}, s.titulo),
    el("div.meta", {}, eps.length + (eps.length === 1 ? " episódio" : " episódios")));
}

async function apagarExemplos() {
  if (!(await confirmar("Apagar os vídeos de exemplo?", "Os 5 vídeos de demonstração saem da TV. Os seus continuam.", "Apagar exemplos", true))) return;
  try { await api("POST", "/api/testes"); await carregarTudo(); avisar("Exemplos apagados."); desenhar(); } catch (e) { avisar(e.message, true); }
}

// ------------------------------------------------------------------ peças de formulário
function chipsCategorias(selecionadas) {
  const sel = new Set(selecionadas);
  const caixa = el("div.chips");
  function pintar() {
    trocar(caixa, 
      ...estado.dados.categorias.map((c) => el("button.chip" + (sel.has(c.id) ? ".sim" : ""), {
        type: "button", onclick: () => { sel.has(c.id) ? sel.delete(c.id) : sel.add(c.id); pintar(); },
      }, icone(c.icone), c.nome)),
      el("button.chip.novo", { type: "button", onclick: async () => {
        const id = await janelaCategoria();
        if (id) { sel.add(id); pintar(); }
      } }, icone("mais"), "Nova"),
    );
  }
  pintar();
  caixa.valor = () => [...sel];
  caixa.marcar = (id, sim) => { sim ? sel.add(id) : sel.delete(id); pintar(); };
  return caixa;
}

function chipsPerfis(selecionados) {
  // vazio = todos
  const todos = estado.dados.perfis;
  const sel = new Set(selecionados && selecionados.length ? selecionados : todos.map((p) => p.id));
  const caixa = el("div.chips");
  function pintar() {
    trocar(caixa, ...todos.map((p) => el("button.chip" + (sel.has(p.id) ? ".sim" : ""), {
      type: "button", onclick: () => { if (sel.has(p.id) && sel.size === 1) return avisar("Pelo menos um perfil precisa ver."); sel.has(p.id) ? sel.delete(p.id) : sel.add(p.id); pintar(); },
    }, el("img", { src: img(p.foto), alt: "" }), p.nome, !p.ativo ? " (desligado)" : "")));
  }
  pintar();
  caixa.valor = () => (sel.size === todos.length ? [] : [...sel]);
  return caixa;
}

function escolhaSerie(atual, aoMudar) {
  const s = el("select.entrada", { onchange: () => aoMudar && aoMudar(s.value) },
    el("option", { value: "" }, "Nenhuma (vídeo solto)"),
    ...estado.dados.series.map((x) => el("option", { value: x.id }, x.titulo)),
    el("option", { value: "__nova" }, "+ Nova série..."));
  s.value = atual || "";
  return s;
}

function interruptor(rotulo, explica, ligado) {
  const input = el("input", { type: "checkbox", checked: ligado });
  const linha = el("label.linha-opcao", {}, el("span.txt", {}, rotulo, explica ? el("small", {}, explica) : null), el("span.chave", {}, input, el("b")));
  linha.valor = () => input.checked;
  return linha;
}

/** Escolher e mandar uma foto. Reduz no celular antes (rápido no Wi-Fi e leve para a TV). */
function escolherFoto(formato) {
  return new Promise((resolve) => {
    const entrada = el("input", { type: "file", accept: "image/*" });
    entrada.onchange = async () => {
      const arq = entrada.files && entrada.files[0];
      if (!arq) return resolve(null);
      try {
        avisar("Enviando foto...");
        const blob = await reduzir(arq, formato === "perfil" ? [512, 512] : [1280, 720]);
        const r = await api("POST", "/api/imagem", blob, "image/jpeg");
        resolve(r.ref);
      } catch (e) { avisar(e.message || "Não deu para usar essa foto.", true); resolve(null); }
    };
    entrada.click();
  });
}

async function reduzir(arquivo, [w, h]) {
  const url = URL.createObjectURL(arquivo);
  try {
    const foto = await new Promise((ok, falha) => { const i = new Image(); i.onload = () => ok(i); i.onerror = falha; i.src = url; });
    const escala = Math.max(w / foto.naturalWidth, h / foto.naturalHeight);
    const sw = w / escala, sh = h / escala;
    const sx = (foto.naturalWidth - sw) / 2, sy = (foto.naturalHeight - sh) / 2;
    const c = el("canvas", { width: w, height: h });
    c.getContext("2d").drawImage(foto, sx, sy, sw, sh, 0, 0, w, h);
    return await new Promise((ok) => c.toBlob(ok, "image/jpeg", 0.86));
  } finally { URL.revokeObjectURL(url); }
}

// ------------------------------------------------------------------ janelas
// Janelas empilhadas: abrir uma nova esconde a de baixo; fechar volta para ela.
const pilhaJanelas = [];
function abrirJanela(titulo, ...conteudo) {
  const janela = el("div.janela", { role: "dialog", "aria-modal": "true", "aria-label": titulo },
    el("div.puxador"),
    el("div.cab", {}, el("h2", {}, titulo), el("button.fechar", { onclick: () => fecharJanela(), "aria-label": "Fechar" }, icone("fechar"))),
    ...conteudo);
  const fundo = el("div.fundo-janela", { onclick: (e) => { if (e.target === fundo) fecharJanela(); } }, janela);
  const anterior = pilhaJanelas[pilhaJanelas.length - 1];
  if (anterior) anterior.fundo.style.display = "none";
  pilhaJanelas.push({ fundo, aoFechar: null });
  $("#camada").append(fundo);
  document.body.style.overflow = "hidden";
  return janela;
}
/** O que fazer quando a janela de cima fechar (com o valor escolhido). */
function aoFechar(fn) { const topo = pilhaJanelas[pilhaJanelas.length - 1]; if (topo) topo.aoFechar = fn; }
function fecharJanela(valor) {
  const topo = pilhaJanelas.pop();
  if (!topo) return;
  topo.fundo.remove();
  const anterior = pilhaJanelas[pilhaJanelas.length - 1];
  if (anterior) anterior.fundo.style.display = ""; else document.body.style.overflow = "";
  if (topo.aoFechar) topo.aoFechar(valor);
}
function fecharTodas() { while (pilhaJanelas.length) fecharJanela(); }

// Aviso que aparece logo depois de ler um link: ainda falta salvar.
function falta(botao) {
  return el("div.alerta.falta", {}, icone("alerta"),
    el("span", {}, el("b", {}, "Ainda não está na TV. "), "Confira abaixo e toque em ", el("b", {}, "\"" + botao + "\""), "."));
}

window.addEventListener("beforeunload", (e) => { if (estado.pendente) { e.preventDefault(); e.returnValue = ""; } });

function confirmar(titulo, texto, sim, perigo) {
  return new Promise((resolve) => {
    abrirJanela(titulo, el("p.dica", {}, texto),
      el("div.botoes", {},
        el("button.btn", { onclick: () => fecharJanela(false) }, "Cancelar"),
        el("button.btn" + (perigo ? ".perigo" : ".forte"), { onclick: () => fecharJanela(true) }, sim)));
    aoFechar((v) => resolve(!!v));
  });
}

function pedirTexto(titulo, rotulo, inicial) {
  return new Promise((resolve) => {
    const campo = el("input.entrada", { value: inicial || "", maxlength: 120 });
    abrirJanela(titulo, el("label.campo", {}, el("span", {}, rotulo), campo),
      el("div.botoes", {}, el("button.btn", { onclick: () => fecharJanela(null) }, "Cancelar"),
        el("button.btn.forte", { onclick: () => fecharJanela(campo.value.trim() || null) }, "Pronto")));
    aoFechar((v) => resolve(v || null));
    setTimeout(() => campo.focus(), 60);
  });
}

async function janelaCategoria(cat) {
  return new Promise((resolve) => {
    let escolhido = cat ? cat.icone : "estrela";
    const nome = el("input.entrada", { value: cat ? cat.nome : "", maxlength: 40, placeholder: "Ex.: Bichos, Músicas, Dormir" });
    const grade = el("div.icones");
    const pintar = () => trocar(grade, ...ICONES_CATEGORIA.map((i) => el("button" + (i === escolhido ? ".sim" : ""), { type: "button", "aria-label": i, onclick: () => { escolhido = i; pintar(); } }, icone(i))));
    pintar();
    const salvar = el("button.btn.forte", { onclick: async () => {
      if (!nome.value.trim()) return avisar("Dê um nome para a categoria.", true);
      salvar.disabled = true;
      try {
        let id = cat && cat.id;
        if (cat) await api("PUT", "/api/categorias/" + cat.id, { nome: nome.value, icone: escolhido });
        else id = (await api("POST", "/api/categorias", { nome: nome.value, icone: escolhido })).id;
        await carregarTudo();
        fecharJanela(id);
      } catch (e) { avisar(e.message, true); salvar.disabled = false; }
    } }, cat ? "Salvar" : "Criar categoria");
    abrirJanela(cat ? "Editar categoria" : "Nova categoria",
      el("label.campo", {}, el("span", {}, "Nome"), nome),
      el("label.campo", {}, el("span", {}, "Ícone (é o que a criança vê na TV)"), grade),
      el("div.botoes", {},
        cat ? el("button.btn.perigo", { onclick: async () => {
          if (!(await confirmar("Apagar a categoria \"" + cat.nome + "\"?", "Os vídeos continuam no app, só saem desta fileira.", "Apagar", true))) return;
          try { await api("DELETE", "/api/categorias/" + cat.id); await carregarTudo(); avisar("Categoria apagada."); } catch (e) { avisar(e.message, true); }
          fecharJanela(null); desenhar();
        } }, icone("lixo")) : null,
        salvar));
    aoFechar((v) => resolve(v || null));
    setTimeout(() => nome.focus(), 60);
  });
}

// ------------------------------------------------------------------ editar vídeo
function editarVideo(id) {
  const v = estado.dados.videos.find((x) => x.id === id);
  if (!v) return;
  let capa = v.capa;
  let novaSerie = null;
  const capaImg = el("div.capa-grande", {}, imagem(capa));
  const titulo = el("input.entrada", { value: v.titulo, maxlength: 120 });
  const cats = chipsCategorias(v.categorias);
  const perfis = chipsPerfis(v.perfis);
  const ep = el("input.entrada", { type: "number", inputmode: "numeric", min: 0, value: v.episodio ?? "" });
  const campoEp = el("label.campo", { style: v.serie ? "" : "display:none" }, el("span", {}, "Número do episódio"), ep);
  const serie = escolhaSerie(v.serie, async (valor) => {
    if (valor === "__nova") {
      const nome = await pedirTexto("Nova série", "Nome da série", "");
      if (nome) {
        novaSerie = { titulo: nome, capa };
        serie.insertBefore(el("option", { value: "__criar" }, nome + " (nova)"), serie.lastChild);
        serie.value = "__criar";
      } else serie.value = v.serie || "";
    } else if (valor !== "__criar") novaSerie = null;
    campoEp.style.display = serie.value ? "" : "none";
  });

  const publicado = interruptor("Aparece na TV", "Desligue para esconder sem apagar.", v.publicado);
  const destaque = interruptor("Destaque do topo", "Aparece grande quando a TV abre.", estado.dados.destaque === "v:" + v.id);
  const link = v.fonte === "YOUTUBE" ? "https://www.youtube.com/watch?v=" + v.endereco : v.endereco;

  const salvar = el("button.btn.forte", { onclick: async () => {
    salvar.disabled = true;
    const corpo = { titulo: titulo.value, capa, categorias: cats.valor(), perfis: perfis.valor(), publicado: publicado.valor(), destaque: destaque.valor() };
    if (novaSerie) corpo.novaSerie = novaSerie;
    else if (serie.value && !serie.value.startsWith("__")) corpo.serie = serie.value; else corpo.serie = null;
    if (corpo.serie || novaSerie) corpo.episodio = ep.value === "" ? null : Number(ep.value);
    try { await api("PUT", "/api/videos/" + v.id, corpo); await carregarTudo(); avisar("Salvo. Já mudou na TV."); desenhar(); }
    catch (e) { avisar(e.message, true); salvar.disabled = false; }
  } }, icone("check"), "Salvar");
  abrirJanela("Editar vídeo",
    capaImg,
    el("div.botoes", { style: "margin-top:10px" },
      el("button.btn.pequeno", { onclick: async () => { const r = await escolherFoto("capa"); if (r) { capa = r; trocar(capaImg, imagem(capa)); } } }, icone("foto"), "Trocar capa"),
      v.fonte === "YOUTUBE" ? el("button.btn.pequeno", { onclick: () => { capa = "https://i.ytimg.com/vi/" + v.endereco + "/hqdefault.jpg"; trocar(capaImg, imagem(capa)); } }, "Capa do YouTube") : null),
    el("label.campo", {}, el("span", {}, "Nome"), titulo),
    el("label.campo", {}, el("span", {}, "Categorias (fileiras da TV)"), cats),
    el("label.campo", {}, el("span", {}, "Série"), serie), campoEp,
    el("label.campo", {}, el("span", {}, "Quem pode ver"), perfis),
    el("div.caixa", {}, publicado, destaque),
    el("p.miuda", {}, (v.fonte === "YOUTUBE" ? "YouTube: " : "Link: "), el("a", { href: link, target: "_blank", rel: "noopener noreferrer" }, link)),
    el("div.botoes", {},
      el("button.btn.perigo", { "aria-label": "Apagar", onclick: async () => {
        if (!(await confirmar("Apagar \"" + v.titulo + "\"?", "Ele sai da TV. Para só esconder, use \"Aparece na TV\".", "Apagar", true))) return;
        try { await api("DELETE", "/api/videos/" + v.id); await carregarTudo(); avisar("Vídeo apagado."); desenhar(); } catch (e) { avisar(e.message, true); }
      } }, icone("lixo")),
      salvar));
}

// ------------------------------------------------------------------ editar série
function editarSerie(id) {
  const s = serieDe(id);
  if (!s) return;
  const eps = episodiosDe(id);
  let capa = s.capa;
  let ordem = eps.map((e) => e.id);
  const capaImg = el("div.capa-grande", {}, imagem(capa || (eps[0] && eps[0].capa)));
  const titulo = el("input.entrada", { value: s.titulo, maxlength: 120 });
  const base = eps[0] || { categorias: [], perfis: [], publicado: true };
  const cats = chipsCategorias(base.categorias);
  const perfis = chipsPerfis(base.perfis);
  const publicado = interruptor("Aparece na TV", "Vale para todos os episódios.", eps.length ? eps.some((e) => e.publicado) : true);
  const destaque = interruptor("Destaque do topo", "A série aparece grande quando a TV abre.", estado.dados.destaque === "s:" + id);

  const lista = el("ul.lista-eps");
  function pintarLista() {
    trocar(lista, ...ordem.map((vid, i) => {
      const e = estado.dados.videos.find((x) => x.id === vid);
      return el("li" + (e.publicado ? "" : ".fora"), {},
        el("span.numero", {}, i + 1),
        e.capa ? el("img", { src: img(e.capa), alt: "", loading: "lazy", referrerpolicy: "no-referrer" }) : el("div.sem"),
        el("div.t", {}, e.titulo, el("small", {}, minutos(e))),
        el("button.fechar", { "aria-label": "Subir", onclick: () => { if (i > 0) { [ordem[i - 1], ordem[i]] = [ordem[i], ordem[i - 1]]; pintarLista(); } } }, icone("subir")),
        el("button.fechar", { "aria-label": "Editar", onclick: () => editarVideo(e.id) }, icone("lapis")));
    }));
  }
  pintarLista();

  const salvar = el("button.btn.forte", { onclick: async () => {
    salvar.disabled = true;
    try {
      await api("PUT", "/api/series/" + id, { titulo: titulo.value, capa, ordem, categorias: cats.valor(), perfis: perfis.valor(), publicado: publicado.valor(), destaque: destaque.valor() });
      await carregarTudo(); avisar("Série salva."); desenhar();
    } catch (e) { avisar(e.message, true); salvar.disabled = false; }
  } }, icone("check"), "Salvar");
  abrirJanela("Série",
    capaImg,
    el("div.botoes", { style: "margin-top:10px" },
      el("button.btn.pequeno", { onclick: async () => { const r = await escolherFoto("capa"); if (r) { capa = r; trocar(capaImg, imagem(capa)); } } }, icone("foto"), "Trocar capa")),
    el("label.campo", {}, el("span", {}, "Nome da série"), titulo),
    el("label.campo", {}, el("span", {}, "Categorias"), cats),
    el("label.campo", {}, el("span", {}, "Quem pode ver"), perfis),
    el("div.caixa", {}, publicado, destaque),
    el("h2", {}, "Episódios (" + eps.length + ")"),
    el("p.miuda", {}, "Use a setinha para mudar a ordem. A TV começa sempre no próximo episódio que a criança ainda não viu."),
    lista,
    el("button.btn.largo", { onclick: () => { estado.serieParaAdicionar = id; estado.aba = "adicionar"; desenhar(); } }, icone("mais"), "Adicionar episódio"),
    el("div.botoes", {},
      el("button.btn.perigo", { "aria-label": "Apagar série", onclick: () => apagarSerie(s) }, icone("lixo")),
      salvar));
}

function apagarSerie(s) {
  abrirJanela("Apagar a série \"" + s.titulo + "\"?",
    el("p.dica", {}, "O que fazer com os episódios?"),
    el("button.btn.perigo.largo", { onclick: async () => { try { await api("DELETE", "/api/series/" + s.id + "?videos=apagar"); await carregarTudo(); avisar("Série apagada."); desenhar(); } catch (e) { avisar(e.message, true); } } }, "Apagar a série e os episódios"),
    el("div", { style: "height:10px" }),
    el("button.btn.largo", { onclick: async () => { try { await api("DELETE", "/api/series/" + s.id + "?videos=soltar"); await carregarTudo(); avisar("Os episódios viraram vídeos soltos."); desenhar(); } catch (e) { avisar(e.message, true); } } }, "Manter os episódios como vídeos soltos"),
    el("div", { style: "height:10px" }),
    el("button.btn.largo", { onclick: () => fecharJanela() }, "Cancelar"));
}

// ------------------------------------------------------------------ adicionar
function telaAdicionar(main) {
  const serieFixa = estado.serieParaAdicionar ? serieDe(estado.serieParaAdicionar) : null;
  main.append(el("h1", {}, serieFixa ? "Novo episódio" : "Adicionar"),
    el("p.dica", {}, serieFixa ? "Para a série \"" + serieFixa.titulo + "\"." : "Cole o link de um vídeo do Google Drive, do YouTube, de uma playlist inteira ou de um arquivo de vídeo (.mp4)."));

  const campo = el("textarea.entrada", { placeholder: "Cole o link aqui", rows: 2, autocapitalize: "off", autocorrect: "off", spellcheck: "false" });
  const ler = el("button.btn.forte.largo", { onclick: () => analisar() }, "Ler link");
  const resultado = el("div");
  main.append(campo, el("div", { style: "height:10px" }), ler, resultado,
    el("div.caixa", { style: "margin-top:22px" },
      el("b", {}, "Como copiar o link no YouTube"),
      el("p.dica", { style: "margin:6px 0 0" }, "No vídeo (ou na playlist), toque em Compartilhar → Copiar link. Depois volte aqui e cole. Vídeos \"não listados\" funcionam; vídeos privados não.")),
    el("div.caixa", { style: "margin-top:12px" },
      el("b", {}, "Vídeos da família no Google Drive"),
      el("p.dica", { style: "margin:6px 0 0" }, "No app do Drive, no vídeo: ⋮ → Compartilhar → Acesso geral → \"Qualquer pessoa com o link\" → Copiar link. Cole aqui. O vídeo continua só no seu Drive; a TV toca direto de lá. Precisa ser .mp4 (ou .mov/.mkv).")));

  campo.addEventListener("paste", () => setTimeout(analisar, 30));
  campo.addEventListener("keydown", (e) => { if (e.key === "Enter") { e.preventDefault(); analisar(); } });

  let ultimo = "";
  async function analisar() {
    const url = campo.value.trim();
    if (!url || url === ultimo) return;
    ultimo = url;
    estado.pendente = false;
    ler.disabled = true;
    trocar(resultado, el("div.carregando", {}, el("div.girando")));
    try {
      const r = await api("POST", "/api/link", { url });
      if (r.tipo === "erro") trocar(resultado, el("div.alerta", {}, icone("alerta"), r.mensagem));
      else if (r.tipo === "playlist" || r.tipo === "colecao") formularioPlaylist(resultado, r, serieFixa);
      else formularioVideo(resultado, r, serieFixa);
    } catch (e) { trocar(resultado, el("div.alerta", {}, icone("alerta"), e.message)); ultimo = ""; }
    ler.disabled = false;
  }
  if (!serieFixa) setTimeout(() => campo.focus(), 80);
}

function formularioVideo(caixa, r, serieFixa) {
  const youtube = r.tipo === "video";
  let capa = r.capa || "";
  let duracaoMin = r.duracaoMin || 0;
  let novaSerie = null;
  const capaImg = el("div.img", {}, imagem(capa));
  const titulo = el("input.entrada", { value: r.titulo || "", maxlength: 120, placeholder: "Nome que aparece na TV" });
  const original = r.original && r.original !== r.titulo
    ? el("p.dica.original", {}, "Arrumei o nome. No link estava: ", el("i", {}, r.original), " ",
        el("a", { href: "#", onclick: (e) => { e.preventDefault(); titulo.value = r.original; original.remove(); } }, "Usar o original"))
    : null;
  const cats = chipsCategorias([]);
  const perfis = chipsPerfis([]);
  const ep = el("input.entrada", { type: "number", inputmode: "numeric", min: 0, placeholder: "Automático" });
  const campoEp = el("label.campo", { style: serieFixa ? "" : "display:none" }, el("span", {}, "Número do episódio"), ep);
  const serie = escolhaSerie(serieFixa ? serieFixa.id : "", async (valor) => {
    if (valor === "__nova") {
      const nome = await pedirTexto("Nova série", "Nome da série", "");
      if (nome) {
        novaSerie = { titulo: nome, capa };
        serie.insertBefore(el("option", { value: "__criar" }, nome + " (nova)"), serie.lastChild);
        serie.value = "__criar";
      } else serie.value = "";
    } else if (valor !== "__criar") novaSerie = null;
    campoEp.style.display = serie.value ? "" : "none";
    if (serie.value) mudarFilme(false);
  });
  const destaque = interruptor("Destaque do topo", "Aparece grande quando a TV abre.", false);

  // Série percebida no nome ("Bluey | Ônibus" → série Bluey). O pai pode trocar.
  const sugerida = !serieFixa && r.serieSugerida;
  if (sugerida) {
    if (sugerida.id) serie.value = sugerida.id;
    else {
      novaSerie = { titulo: sugerida.titulo, capa };
      serie.insertBefore(el("option", { value: "__criar" }, sugerida.titulo + " (nova)"), serie.lastChild);
      serie.value = "__criar";
    }
    campoEp.style.display = "";
  }
  if (r.episodio && (serieFixa || sugerida)) ep.value = r.episodio;

  // Filme: pelo nome ("Filme completo") ou pela duração (40 min ou mais, sem cara de série).
  const filme = interruptor("É um filme", "Vai para a fileira Filmes na TV.", false);
  const caixaFilme = filme.querySelector("input");
  let filmeMexido = false;
  function mudarFilme(sim) {
    caixaFilme.checked = sim;
    const id = r.categoriaFilmes || (estado.dados.categorias.find((c) => ["filmes", "filme", "cinema"].includes(semAcento(c.nome.trim()))) || {}).id;
    if (id) cats.marcar(id, sim);
  }
  caixaFilme.addEventListener("change", () => {
    filmeMexido = true;
    mudarFilme(caixaFilme.checked);
    if (caixaFilme.checked && serie.value && !serieFixa) { serie.value = ""; novaSerie = null; campoEp.style.display = "none"; }
  });
  const pareceFilme = (min) => !serieFixa && (r.filmeNoNome || (!r.compilacao && !r.serieSugerida && !r.episodio && min >= 40));
  if (pareceFilme(0)) mudarFilme(true);
  if (youtube) duracaoYoutube(r.id).then((seg) => {
    if (!seg) return;
    duracaoMin = Math.max(1, Math.round(seg / 60));
    if (!filmeMexido && pareceFilme(duracaoMin)) mudarFilme(true);
    if (infoDuracao) infoDuracao.textContent = (youtube ? r.canal || "YouTube" : "Arquivo") + " · " + duracaoMin + " min";
  });

  const avisos = [];
  if (youtube && !r.incorporavel) avisos.push(el("div.alerta", {}, icone("alerta"), "O dono desse vídeo não deixa ele tocar fora do YouTube. Na TV ele provavelmente não vai abrir. Procure outra versão do mesmo vídeo."));
  if (r.origem === "archive" && !r.licencaLivre) avisos.push(el("div.alerta.info", {}, icone("alerta"), "Essa página do Internet Archive não diz que o vídeo é de domínio público. Só coloque se for (ou se você tiver o direito de usar)."));
  if (r.jaExiste) avisos.push(el("div.alerta.info", {}, icone("alerta"), "Esse vídeo já está no app (\"" + r.jaExiste + "\"). Se salvar, vai ficar repetido."));
  if (youtube && r.playlist) avisos.push(el("div.alerta.info", {}, icone("serie"), el("span", {}, "Esse link também tem uma playlist. ",
    el("a", { href: "#", onclick: async (e) => { e.preventDefault(); trocar(caixa, el("div.carregando", {}, el("div.girando"))); try { formularioPlaylist(caixa, await api("POST", "/api/link", { url: "https://www.youtube.com/playlist?list=" + r.playlist }), serieFixa); } catch (er) { avisar(er.message, true); } } }, "Importar a playlist inteira"))));

  // Arquivo direto: confere se toca no celular e descobre a duração.
  let teste = null;
  if (!youtube) {
    teste = el("video", { src: r.url, preload: "metadata", controls: true, playsinline: true, muted: true, style: "width:100%;border-radius:14px;background:#000;margin-top:12px;max-height:220px" });
    teste.addEventListener("loadedmetadata", () => {
      if (!isFinite(teste.duration)) return;
      duracaoMin = Math.max(1, Math.round(teste.duration / 60));
      if (!filmeMexido && pareceFilme(duracaoMin)) mudarFilme(true);
    });
    teste.addEventListener("error", () => teste.replaceWith(el("div.alerta", {}, icone("alerta"), "Esse vídeo não abriu no celular. Pode ser que não abra na TV também. Confira o link.")));
  }

  const salvar = el("button.btn.forte.largo.fixo", { onclick: async () => {
    salvar.disabled = true;
    let categorias = cats.valor();
    if (caixaFilme.checked) {
      try { const id = await categoriaFilmes(); if (id && !categorias.includes(id)) categorias.push(id); }
      catch (e) { avisar(e.message, true); salvar.disabled = false; return; }
    }
    const corpo = {
      titulo: titulo.value, fonte: youtube ? "YOUTUBE" : "ARQUIVO", endereco: youtube ? r.id : r.url, capa,
      categorias, perfis: perfis.valor(), destaque: destaque.valor(), duracaoMin, publicado: true,
    };
    if (novaSerie) corpo.novaSerie = novaSerie;
    else if (serie.value && !serie.value.startsWith("__")) corpo.serie = serie.value;
    if ((corpo.serie || novaSerie) && ep.value !== "") corpo.episodio = Number(ep.value);
    try {
      await api("POST", "/api/videos", corpo);
      estado.pendente = false;
      await carregarTudo();
      avisar("Pronto! Já está na TV.");
      const campo = $("main textarea"); if (campo) { campo.value = ""; campo.focus(); }
      trocar(caixa, el("div.alerta.info", {}, icone("check"), "\"" + corpo.titulo + "\" foi para a TV. Cole outro link para continuar."));
    } catch (e) { avisar(e.message, true); salvar.disabled = false; }
  } }, icone("tv"), "Colocar na TV");

  estado.pendente = true;
  const infoDuracao = el("span.miuda", {}, youtube ? r.canal || "YouTube" : r.origem === "archive" ? "Internet Archive" + (duracaoMin ? " · " + duracaoMin + " min" : "") : r.origem === "drive" ? "Google Drive" : "Arquivo de vídeo");
  trocar(caixa, 
    falta("Colocar na TV"),
    el("div.caixa", {},
      el("div.previa", {}, capaImg, el("div.info", {}, el("b", {}, r.titulo || "Vídeo"), infoDuracao)),
      teste),
    ...avisos,
    el("label.campo", {}, el("span", {}, "Nome na TV"), titulo), original,
    el("div.botoes", { style: "margin-top:0" },
      el("button.btn.pequeno", { onclick: async () => { const f = await escolherFoto("capa"); if (f) { capa = f; trocar(capaImg, imagem(capa)); } } }, icone("foto"), youtube ? "Usar outra capa" : "Escolher capa")),
    el("label.campo", {}, el("span", {}, "Categorias (fileiras da TV)"), cats),
    el("label.campo", {}, el("span", {}, "Faz parte de uma série?"), serie), campoEp,
    serieFixa ? null : el("div.caixa", {}, filme),
    el("label.campo", {}, el("span", {}, "Quem pode ver"), perfis),
    el("div.caixa", {}, destaque),
    salvar);
  if (serieFixa) serie.disabled = true;
}

// ---------- playlist: o celular pergunta ao próprio YouTube quais vídeos ela tem
let apiYoutube = null;
function carregarApiYoutube() {
  if (apiYoutube) return apiYoutube;
  apiYoutube = new Promise((ok, falha) => {
    if (window.YT && window.YT.Player) return ok(window.YT);
    window.onYouTubeIframeAPIReady = () => ok(window.YT);
    const s = el("script", { src: "https://www.youtube.com/iframe_api" });
    s.onerror = () => { apiYoutube = null; falha(new Error("Não consegui falar com o YouTube.")); };
    document.head.append(s);
    setTimeout(() => falha(new Error("O YouTube demorou para responder.")), 20000);
  });
  return apiYoutube;
}

/** Duração (s) de um vídeo do YouTube, perguntada ao player oficial escondido. Nulo se não der. */
async function duracaoYoutube(id) {
  try {
    const YT = await carregarApiYoutube();
    return await new Promise((ok) => {
      const alvo = el("div");
      $("#yt-oculto").append(alvo);
      let pronto = false, jogador = null;
      const fim = (v) => { if (pronto) return; pronto = true; try { jogador && jogador.destroy(); } catch (e) { /* nada */ } alvo.remove(); ok(v); };
      jogador = new YT.Player(alvo, {
        width: 320, height: 180, videoId: id,
        playerVars: { autoplay: 0, controls: 0 },
        events: {
          onReady: (e) => {
            let n = 0;
            const t = setInterval(() => {
              const d = e.target.getDuration && e.target.getDuration();
              if (d > 0 || ++n > 30) { clearInterval(t); fim(d > 0 ? d : null); }
            }, 200);
          },
          onError: () => fim(null),
        },
      });
      setTimeout(() => fim(null), 15000);
    });
  } catch (e) { return null; }
}

/** Id da categoria Filmes; cria (com a claquete) se ainda não existir. */
async function categoriaFilmes() {
  const achar = () => estado.dados.categorias.find((c) => ["filmes", "filme", "cinema"].includes(semAcento(c.nome.trim())));
  let c = achar();
  if (c) return c.id;
  const r = await api("POST", "/api/categorias", { nome: "Filmes", icone: "claquete" });
  await carregarTudo();
  return r.id;
}

async function idsDaPlaylist(lista) {
  const YT = await carregarApiYoutube();
  return new Promise((ok, falha) => {
    const alvo = el("div");
    trocar($("#yt-oculto"), alvo);
    let pronto = false;
    const fim = (f) => { if (pronto) return; pronto = true; try { jogador.destroy(); } catch (e) { /* nada */ } f(); };
    const jogador = new YT.Player(alvo, {
      width: 320, height: 180,
      playerVars: { listType: "playlist", list: lista, autoplay: 0, controls: 0 },
      events: {
        onReady: (e) => {
          let n = 0;
          const t = setInterval(() => {
            const ids = e.target.getPlaylist && e.target.getPlaylist();
            if ((ids && ids.length) || ++n > 60) { clearInterval(t); fim(() => (ids && ids.length ? ok(ids) : falha(new Error("Não consegui ler essa playlist. Ela precisa ser pública ou \"não listada\".")))); }
          }, 250);
        },
        onError: () => fim(() => falha(new Error("Não consegui ler essa playlist."))),
      },
    });
    setTimeout(() => fim(() => falha(new Error("O YouTube demorou para responder."))), 25000);
  });
}

/** Tira o pedaço que se repete no começo de todos os títulos ("Turma X | Ep 3 - O bolo" → "Ep 3 - O bolo"). */
function tirarPrefixoComum(titulos) {
  if (titulos.length < 3) return titulos;
  let p = titulos[0];
  for (const t of titulos) { while (p && !t.startsWith(p)) p = p.slice(0, -1); }
  const corte = Math.max(p.lastIndexOf("|"), p.lastIndexOf(" - "), p.lastIndexOf(":"), p.lastIndexOf("–"));
  if (corte < 4) return titulos;
  const tamanho = corte + (p[corte] === " " ? 3 : 1);
  const limpos = titulos.map((t) => t.slice(tamanho).trim());
  return limpos.every((t) => t.length >= 2) ? limpos : titulos;
}

async function formularioPlaylist(caixa, r, serieFixa) {
  const barra = el("b");
  const status = el("p.dica", {}, "Abrindo a playlist...");
  trocar(caixa, el("div.caixa", {}, el("div.previa", {}, el("div.img", {}, imagem(r.capa)), el("div.info", {}, el("b", {}, r.titulo || "Playlist"), el("span.miuda", {}, r.canal || "YouTube"))), status, el("div.progresso", {}, barra)));
  // Coleção do Internet Archive: a TV já mandou a lista de vídeos (.mp4).
  const colecao = r.tipo === "colecao";
  let ids = [];
  if (!colecao) {
    try { ids = await idsDaPlaylist(r.id); }
    catch (e) { trocar(caixa, el("div.alerta", {}, icone("alerta"), e.message)); return; }
  }

  // Busca nome e capa de cada vídeo.
  const infos = new Array(ids.length);
  let feitos = 0, proximo = 0;
  async function trabalhador() {
    while (proximo < ids.length) {
      const i = proximo++;
      try { infos[i] = await api("POST", "/api/link", { url: ids[i] }); } catch (e) { infos[i] = { tipo: "erro" }; }
      feitos++;
      status.textContent = "Lendo os vídeos: " + feitos + " de " + ids.length;
      barra.style.width = Math.round((feitos / ids.length) * 100) + "%";
    }
  }
  // 2 de cada vez: a TV é quem pergunta ao YouTube, e não pode engasgar o vídeo que está passando.
  await Promise.all([trabalhador(), trabalhador()]);

  const bons = colecao
    ? r.arquivos.filter((a) => !a.jaExiste).map((a) => ({ id: a.url, titulo: a.titulo, capa: r.capa, duracaoMin: a.duracaoMin, arquivo: true }))
    : infos.map((x, i) => ({ ...x, id: ids[i] })).filter((x) => x.tipo === "video" && x.incorporavel);
  const ruins = colecao ? 0 : ids.length - bons.length;
  const titulos = tirarPrefixoComum(bons.map((b) => b.titulo || "Episódio"));
  bons.forEach((b, i) => (b.tituloLimpo = titulos[i]));
  const marcados = new Set(bons.map((b) => b.id));

  const comoSerie = interruptor("Virar uma série", "Uma capa só na TV, com os episódios em ordem.", true);
  const nomeSerie = el("input.entrada", { value: serieFixa ? serieFixa.titulo : (r.titulo || ""), maxlength: 120 });
  const campoNome = el("label.campo", {}, el("span", {}, "Nome da série"), nomeSerie);
  comoSerie.querySelector("input").addEventListener("change", (e) => (campoNome.style.display = e.target.checked ? "" : "none"));
  const cats = chipsCategorias([]);
  const perfis = chipsPerfis([]);
  const destaque = interruptor("Destaque do topo", "A série aparece grande quando a TV abre.", false);

  const lista = el("ul.lista-eps", {}, bons.map((b, i) => {
    const caixinha = el("input", { type: "checkbox", checked: true, style: "width:22px;height:22px;accent-color:#FFE27A", onchange: (e) => { e.target.checked ? marcados.add(b.id) : marcados.delete(b.id); contar(); } });
    return el("li", {}, caixinha, el("img", { src: b.capa, alt: "", loading: "lazy", referrerpolicy: "no-referrer" }), el("div.t", {}, (i + 1) + ". " + b.tituloLimpo));
  }));
  const salvar = el("button.btn.forte.largo.fixo", {});
  function contar() { trocar(salvar, icone("tv"), "Colocar " + marcados.size + (marcados.size === 1 ? " vídeo" : " vídeos") + " na TV"); salvar.disabled = !marcados.size; }
  contar();

  salvar.addEventListener("click", async () => {
    salvar.disabled = true;
    const escolhidos = bons.filter((b) => marcados.has(b.id));
    const corpo = {
      fonte: "YOUTUBE", categorias: cats.valor(), perfis: perfis.valor(), publicado: true, destaque: destaque.valor(),
      videos: escolhidos.map((b) => b.arquivo
        ? { titulo: b.tituloLimpo, endereco: b.id, capa: b.capa, fonte: "ARQUIVO", duracaoMin: b.duracaoMin || 0 }
        : { titulo: b.tituloLimpo, endereco: b.id, capa: b.capa }),
    };
    if (serieFixa) corpo.serie = serieFixa.id;
    else if (comoSerie.valor()) corpo.novaSerie = { titulo: nomeSerie.value || r.titulo || "Série", capa: escolhidos[0] && escolhidos[0].capa };
    try {
      const res = await api("POST", "/api/videos/lote", corpo);
      estado.pendente = false;
      await carregarTudo();
      avisar(res.criados + (res.criados === 1 ? " vídeo foi" : " vídeos foram") + " para a TV!");
      estado.aba = "videos"; estado.serieParaAdicionar = null; desenhar();
    } catch (e) { avisar(e.message, true); salvar.disabled = false; }
  });

  estado.pendente = true;
  trocar(caixa, 
    falta("Colocar na TV"),
    el("div.caixa", {}, el("div.previa", {}, el("div.img", {}, imagem(r.capa)), el("div.info", {}, el("b", {}, r.titulo || "Playlist"), el("span.miuda", {}, bons.length + (bons.length === 1 ? " vídeo encontrado" : " vídeos encontrados"))))),
    colecao && !r.licencaLivre ? el("div.alerta.info", {}, icone("alerta"), "Essa página do Internet Archive não diz que os vídeos são de domínio público. Só coloque se forem (ou se você tiver o direito de usar).") : null,
    ruins ? el("div.alerta", {}, icone("alerta"), ruins + (ruins === 1 ? " vídeo não pode" : " vídeos não podem") + " tocar fora do YouTube (ou foram apagados). Eles ficam de fora.") : null,
    serieFixa ? null : el("div.caixa", {}, comoSerie), serieFixa ? null : campoNome,
    el("label.campo", {}, el("span", {}, "Categorias"), cats),
    el("label.campo", {}, el("span", {}, "Quem pode ver"), perfis),
    serieFixa ? null : el("div.caixa", {}, destaque),
    el("h2", {}, "Vídeos da playlist"), lista,
    salvar);
}

// ------------------------------------------------------------------ o que aparece na TV
function telaInicioTv(main) {
  const d = estado.dados;
  main.append(el("h1", {}, "Na TV"), el("p.dica", {}, "Escolha o destaque e a ordem das fileiras da tela de início."));

  // Nome escrito no logo da TV
  const nome = el("input.entrada", { value: d.nome || "", maxlength: 20, placeholder: "vagalume" });
  const salvarNome = el("button.btn.forte", { onclick: async () => {
    salvarNome.disabled = true;
    try { await api("PUT", "/api/nome", { nome: nome.value.trim() || null }); await carregarTudo(); avisar("Pronto! O nome já mudou na TV."); }
    catch (e) { avisar(e.message, true); }
    salvarNome.disabled = false;
  } }, icone("check"), "Salvar");
  main.append(el("h2", {}, "Nome na tela"),
    el("div.caixa", {}, el("p.dica", { style: "margin:0 0 10px" }, "O que aparece escrito no canto da TV, com o pontinho amarelo. Vazio volta para \"vagalume\"."),
      nome, el("div.botoes", {}, salvarNome)));

  // Voz
  const voz = interruptor("Falar o nome das capas", "A TV diz o nome do vídeo quando a criança para numa capa. Ajuda quem ainda não lê.", d.falar !== false);
  voz.querySelector("input").addEventListener("change", async (e) => {
    try { await api("PUT", "/api/ajustes", { falar: e.target.checked }); await carregarTudo(); avisar(e.target.checked ? "A TV vai falar os nomes." : "A TV ficou em silêncio."); }
    catch (er) { avisar(er.message, true); e.target.checked = !e.target.checked; }
  });
  const auto = interruptor("Próximo vídeo automático", "No fim do vídeo, o próximo episódio (ou um parecido) começa sozinho depois de uma contagem de 10 segundos.", d.autoplay !== false);
  auto.querySelector("input").addEventListener("change", async (e) => {
    try { await api("PUT", "/api/ajustes", { autoplay: e.target.checked }); await carregarTudo(); avisar(e.target.checked ? "O próximo vídeo vai começar sozinho." : "No fim do vídeo, a TV espera a criança escolher."); }
    catch (er) { avisar(er.message, true); e.target.checked = !e.target.checked; }
  });
  main.append(el("h2", {}, "Fim do vídeo"), el("div.caixa", {}, auto));
  main.append(el("h2", {}, "Voz"), el("div.caixa", {}, voz));

  // Destaque
  main.append(el("h2", {}, "Destaque do topo"));
  const chave = d.destaque;
  const item = chave && (chave.startsWith("v:") ? d.videos.find((v) => v.id === chave.slice(2)) : serieDe(chave.slice(2)));
  main.append(el("div.caixa", {},
    item ? el("div.previa", {}, el("div.img", {}, imagem(item.capa || "")), el("div.info", {}, el("b", {}, item.titulo), el("span.miuda", {}, chave.startsWith("s:") ? "Série" : "Vídeo")))
      : el("p.dica", { style: "margin:0" }, "Nenhum. A TV abre direto nas fileiras."),
    el("div.botoes", {}, el("button.btn", { onclick: escolherDestaque }, item ? "Trocar destaque" : "Escolher destaque"),
      item ? el("button.btn", { onclick: async () => { await api("PUT", "/api/destaque", { chave: null }); await carregarTudo(); desenhar(); } }, "Tirar") : null)));

  // Fileiras
  main.append(el("h2", {}, "Fileiras"), el("p.dica", {}, "Arraste pela alça para mudar a ordem. A TV mostra as 5 primeiras que estiverem ligadas e tiverem vídeo."));
  const lista = el("ul.fileiras");
  const ordem = d.ordem.map((f) => ({ ...f }));
  function pintar() {
    let ligadas = 0;
    const filhos = [];
    ordem.forEach((f, i) => {
      if (f.ligada) ligadas++;
      if (f.ligada && ligadas === 6) filhos.push(el("li.corte", {}, "daqui para baixo não cabe na TV"));
      const cat = f.id.startsWith("c:") ? d.categorias.find((c) => "c:" + c.id === f.id) : null;
      const qtd = cat ? d.videos.filter((v) => v.categorias.includes(cat.id) && v.publicado).length : null;
      const chaveLiga = el("span.chave", {}, el("input", { type: "checkbox", checked: f.ligada, "aria-label": "Ligar " + f.nome, onchange: (e) => { f.ligada = e.target.checked; pintar(); salvarOrdem(); } }), el("b"));
      const li = el("li.fileira" + (f.ligada ? "" : ".desligada"), { "data-i": i },
        el("span.alca", { "aria-label": "Arrastar" }, icone("alca")),
        el("span.ic", {}, icone(f.icone)),
        el("span.nome", {}, f.nome, el("small", {}, cat ? qtd + (qtd === 1 ? " vídeo" : " vídeos") : f.id === "continuar" ? "O que a criança começou e não terminou" : f.id === "favoritos" ? "Os corações que a criança marcou" : "Os últimos que você colocou")),
        cat ? el("button.ed", { "aria-label": "Editar categoria", onclick: async () => { await janelaCategoria(cat); await carregarTudo(); desenhar(); } }, icone("lapis")) : null,
        chaveLiga);
      arrastavel(li, i);
      filhos.push(li);
    });
    trocar(lista, ...filhos);
  }

  function arrastavel(li, indice) {
    const alca = li.querySelector(".alca");
    alca.addEventListener("pointerdown", (ev) => {
      ev.preventDefault();
      alca.setPointerCapture(ev.pointerId);
      li.classList.add("arrastando");
      const inicioY = ev.clientY;
      let atual = indice;
      const mover = (e) => {
        const dy = e.clientY - inicioY;
        li.style.transform = "translateY(" + dy + "px)";
        const itens = [...lista.querySelectorAll(".fileira")];
        let novo = indice;
        const meuCentro = li.getBoundingClientRect().top + li.offsetHeight / 2;
        itens.forEach((outro, j) => {
          if (outro === li) return;
          const r = outro.getBoundingClientRect();
          const centro = r.top + r.height / 2;
          if (j < indice && meuCentro < centro) novo = Math.min(novo, j);
          if (j > indice && meuCentro > centro) novo = Math.max(novo, j);
        });
        atual = novo;
      };
      const soltar = () => {
        alca.removeEventListener("pointermove", mover);
        li.classList.remove("arrastando"); li.style.transform = "";
        if (atual !== indice) { const [x] = ordem.splice(indice, 1); ordem.splice(atual, 0, x); salvarOrdem(); }
        pintar();
      };
      alca.addEventListener("pointermove", mover);
      alca.addEventListener("pointerup", soltar, { once: true });
      alca.addEventListener("pointercancel", soltar, { once: true });
    });
  }

  let tempo = null;
  function salvarOrdem() {
    clearTimeout(tempo);
    tempo = setTimeout(async () => {
      try { await api("PUT", "/api/fileiras", { fileiras: ordem.map((f) => ({ id: f.id, ligada: f.ligada })) }); await carregarTudo(); avisar("Ordem salva. A TV já mudou."); }
      catch (e) { avisar(e.message, true); }
    }, 350);
  }
  pintar();
  main.append(lista, el("button.btn.largo", { style: "margin-top:8px", onclick: async () => { const id = await janelaCategoria(); if (id) { avisar("Categoria criada. Agora coloque vídeos nela."); desenhar(); } } }, icone("mais"), "Nova categoria"));
}

function escolherDestaque() {
  const d = estado.dados;
  const opcoes = [
    ...d.series.map((s) => ({ chave: "s:" + s.id, titulo: s.titulo, capa: s.capa || (episodiosDe(s.id)[0] || {}).capa, tipo: "Série" })),
    ...d.videos.filter((v) => !v.serie && v.publicado).map((v) => ({ chave: "v:" + v.id, titulo: v.titulo, capa: v.capa, tipo: "Vídeo" })),
  ];
  abrirJanela("Escolha o destaque",
    el("p.dica", {}, "Ele aparece grande quando a TV abre. Com OK, a criança já começa a assistir."),
    el("div.grade", {}, opcoes.map((o) => el("div.capa", { onclick: async () => {
      try { await api("PUT", "/api/destaque", { chave: o.chave }); await carregarTudo(); avisar("Destaque trocado."); desenhar(); } catch (e) { avisar(e.message, true); }
    } }, el("div.img", {}, imagem(o.capa), el("span.selo", {}, o.tipo)), el("div.nome", {}, o.titulo)))));
}

// ------------------------------------------------------------------ perfis
function telaPerfis(main) {
  const d = estado.dados;
  main.append(el("h1", {}, "Perfis e tempo"), el("p.dica", {}, "Cada perfil tem o seu tempo por dia, o seu \"continuar assistindo\" e os seus favoritos. Nomes e fotos ficam só na TV."));
  const grade = el("div.perfis", {}, d.perfis.map((p) => el("div.perfil" + (p.ativo ? "" : ".desligado"), { onclick: () => editarPerfil(p), role: "button", tabindex: 0 },
    el("div.foto", {}, el("img", { src: img(p.foto), alt: "" })), el("b", {}, p.nome), el("small", {}, p.ativo ? resumoLimite(p) : "Desligado"))));
  if (d.perfis.length < 4) grade.append(el("div.perfil.novo", { onclick: () => editarPerfil(null), role: "button", tabindex: 0 }, el("div", {}, icone("mais"), el("div", {}, "Novo perfil"))));
  const tempo = el("div", {}, el("div.carregando", { style: "padding:10px" }, el("div.girando")));
  const brincar = el("div");
  main.append(grade, el("p.miuda", { style: "margin-top:12px" }, "Toque num perfil para mudar nome, foto e limite de tempo. Com só um perfil ligado, a TV pula a tela \"Quem vai assistir?\"."),
    el("h2", {}, "Hoje"), tempo, el("h2", {}, "Hora de brincar"), brincar);
  pintarTempo(tempo);
  pintarBrincar(brincar);
}

// ------------------------------------------------------------------ hora de brincar
/**
 * No fim de um desenho, depois de muito tempo seguido, a TV toca um vídeo do pai e mostra um pote
 * que se enche de vagalumes. Os vídeos vão do celular direto para a TV e ficam só nela.
 */
function pintarBrincar(caixa) {
  const b = estado.dados.brincar || { ligado: false, assistirMin: 30, brincarMin: 15, videos: [] };
  const naTv = new Set(estado.dados.paiNaTv || []);
  const erros = estado.dados.paiErro || {};
  const salvar = async (corpo) => {
    try { await api("PUT", "/api/brincar", corpo); await carregarTudo(); avisar("Pronto! Já vale na TV."); pintarBrincar(caixa); }
    catch (e) { avisar(e.message, true); }
  };
  const liga = interruptor("Ligada", "No fim de um desenho (nunca no meio), se ela já assistiu o tempo abaixo seguido, a TV pede uma pausa para brincar.", b.ligado);
  liga.querySelector("input").addEventListener("change", (e) => salvar({ ligado: e.target.checked }));
  const assistir = el("select.entrada", { onchange: () => salvar({ assistirMin: Number(assistir.value) }) }, [15, 20, 30, 45, 60, 90].map((m) => el("option", { value: m }, duracao(m))));
  assistir.value = String(b.assistirMin);
  const pausa = el("select.entrada", { onchange: () => salvar({ brincarMin: Number(pausa.value) }) }, [5, 10, 15, 20, 30].map((m) => el("option", { value: m }, duracao(m))));
  pausa.value = String(b.brincarMin);

  const lista = el("ul.vistos.pai", {}, b.videos.length ? b.videos.map((v) => el("li", {},
    el("span.sem", {}, icone(v.fim ? "check" : "play")),
    el("span.t", {}, el("small", {}, v.fim ? "No fim: pode voltar" : "No começo da pausa"), v.titulo,
      naTv.has(v.id) ? null : el("small.ruim", {}, "O arquivo não está nesta TV (veio do backup). Envie de novo."),
      erros[v.id] ? el("small.ruim", {}, "A TV não conseguiu tocar este vídeo. No iPhone: Ajustes → Câmera → Formatos → \"Mais compatível\" e desligue \"Vídeo HDR\". Grave de novo e mande este no lugar.") : null),
    el("b", {}, v.duracaoSeg ? v.duracaoSeg + " s" : ""),
    el("button.icone-btn", { "aria-label": "Mudar", onclick: () => editarVideoPai(v, caixa) }, icone("lapis")),
  )) : [el("li", {}, el("span.t", {}, "Nenhum vídeo ainda. Sem vídeo, a TV mostra só o pote."))]);

  const progresso = el("div.progresso", { hidden: true }, el("b"));
  trocar(caixa, el("div.caixa", {},
    liga,
    el("div.duas", { style: "margin-top:12px" },
      el("label.campo", {}, el("span", {}, "Depois de assistir"), assistir),
      el("label.campo", {}, el("span", {}, "Brincar por"), pausa)),
    el("h3", {}, "Seus vídeos"),
    el("p.miuda", { style: "margin:0 0 8px" }, "Até 1 minuto cada. No começo: a brincadeira (\"vai buscar 3 coisas vermelhas!\"). No fim: \"pode voltar!\". Ficam só na TV: não vão para a internet nem para o backup."),
    lista, progresso,
    el("div.botoes", {},
      el("button.btn.pequeno.forte", { onclick: () => enviarVideoPai(false, progresso, caixa) }, icone("mais"), "Do começo"),
      el("button.btn.pequeno", { onclick: () => enviarVideoPai(true, progresso, caixa) }, icone("mais"), "Do fim")),
    el("div.botoes", {},
      el("button.btn.largo", { onclick: async () => {
        try {
          await api("POST", "/api/brincar/testar");
          const temComeco = b.videos.some((v) => !v.fim && naTv.has(v.id));
          avisar(temComeco ? "Olhe a TV: primeiro o seu vídeo, depois o pote (o teste dura 1 minuto; Voltar sai)." : "Olhe a TV. Sem vídeo \"Do começo\", o teste mostra só o pote.");
          // Depois de alguns segundos, confere se a TV conseguiu tocar.
          setTimeout(async () => { await carregarTudo().catch(() => null); pintarBrincar(caixa); }, 8000);
        } catch (e) { avisar(e.message, true); }
      } }, icone("tv"), "Testar na TV agora")),
    el("p.miuda", { style: "margin:8px 0 0" }, "O Vagalume precisa estar aberto na TV para o teste aparecer.")));
}

/** Escolhe (ou grava) o vídeo no celular, confere a duração e manda para a TV com a barra de progresso. */
function enviarVideoPai(fim, progresso, caixa) {
  const entrada = el("input", { type: "file", accept: "video/*" });
  entrada.onchange = async () => {
    const arq = entrada.files && entrada.files[0];
    if (!arq) return;
    const seg = await new Promise((ok) => {
      const v = el("video", { preload: "metadata", muted: true });
      const url = URL.createObjectURL(arq);
      v.onloadedmetadata = () => { URL.revokeObjectURL(url); ok(isFinite(v.duration) ? v.duration : 0); };
      v.onerror = () => { URL.revokeObjectURL(url); ok(0); };
      v.src = url;
      setTimeout(() => ok(0), 8000);
    });
    if (seg > 75) return avisar("Esse vídeo tem " + Math.round(seg) + " segundos. Grave um de até 1 minuto.", true);
    const titulo = await pedirTexto(fim ? "Vídeo do fim" : "Vídeo do começo", "Nome (só para você achar depois)", fim ? "Pode voltar" : "Brincadeira");
    if (titulo === null || titulo === undefined) return;
    const barra = progresso.firstChild;
    progresso.hidden = false; barra.style.width = "0%";
    const q = "?titulo=" + encodeURIComponent(titulo || "") + "&fim=" + (fim ? 1 : 0) + "&duracao=" + Math.round(seg);
    const xhr = new XMLHttpRequest();
    xhr.open("POST", "/api/pai" + q);
    xhr.setRequestHeader("X-Vagalume", "1");
    xhr.setRequestHeader("Content-Type", arq.type || "video/mp4");
    xhr.upload.onprogress = (e) => { if (e.lengthComputable) barra.style.width = Math.round((e.loaded / e.total) * 100) + "%"; };
    xhr.onload = async () => {
      progresso.hidden = true;
      let r = {}; try { r = JSON.parse(xhr.responseText); } catch (e) { /* nada */ }
      if (xhr.status !== 200) return avisar(r.erro || "Não deu para enviar. Tente de novo.", true);
      await carregarTudo(); avisar("Vídeo guardado na TV!"); pintarBrincar(caixa);
    };
    xhr.onerror = () => { progresso.hidden = true; avisar("O envio parou. Confira o Wi-Fi e tente de novo.", true); };
    xhr.send(arq);
  };
  entrada.click();
}

function editarVideoPai(v, caixa) {
  const nome = el("input.entrada", { value: v.titulo, maxlength: 60 });
  const tipo = el("select.entrada", {}, el("option", { value: "0" }, "No começo da pausa (a brincadeira)"), el("option", { value: "1" }, "No fim (pode voltar)"));
  tipo.value = v.fim ? "1" : "0";
  abrirJanela("Vídeo do papai",
    el("label.campo", {}, el("span", {}, "Nome"), nome),
    el("label.campo", {}, el("span", {}, "Quando toca"), tipo),
    el("div.botoes", {},
      el("button.btn.perigo", { onclick: async () => {
        if (!(await confirmar("Apagar \"" + v.titulo + "\"?", "O vídeo sai da TV.", "Apagar", true))) return;
        try { await api("DELETE", "/api/pai/" + v.id); await carregarTudo(); fecharJanela(); avisar("Vídeo apagado."); pintarBrincar(caixa); } catch (e) { avisar(e.message, true); }
      } }, icone("lixo"), "Apagar"),
      el("button.btn.forte", { onclick: async () => {
        try { await api("PUT", "/api/pai/" + v.id, { titulo: nome.value, fim: tipo.value === "1" }); await carregarTudo(); fecharJanela(); avisar("Pronto!"); pintarBrincar(caixa); } catch (e) { avisar(e.message, true); }
      } }, "Salvar")));
}

// ------------------------------------------------------------------ tempo de tela
function hora(min) { return String(Math.floor(min / 60)).padStart(2, "0") + ":" + String(min % 60).padStart(2, "0"); }
function minDeHora(t) { const [h, m] = (t || "").split(":").map(Number); return Number.isFinite(h) && Number.isFinite(m) ? h * 60 + m : null; }
function duracao(min) { return min < 60 ? min + " min" : Math.floor(min / 60) + " h" + (min % 60 ? " " + (min % 60) + " min" : ""); }
function resumoLimite(p) {
  const partes = [p.limiteMin ? duracao(p.limiteMin) + " por dia" : "Sem limite"];
  if (p.inicioMin != null && p.fimMin != null) partes.push(hora(p.inicioMin) + "–" + hora(p.fimMin));
  return partes.join(" · ");
}
const DIAS = ["dom", "seg", "ter", "qua", "qui", "sex", "sáb"];
function nomeDia(iso, i) { if (i === 0) return "Hoje"; if (i === 1) return "Ontem"; return DIAS[new Date(iso + "T12:00:00").getDay()]; }
function situacaoTexto(t, p) {
  if (t.bloqueio === "TEMPO") return ["Acabou o tempo de hoje", "parou"];
  if (t.bloqueio === "CEDO") return ["Antes do horário (começa " + hora(p.inicioMin) + ")", "parou"];
  if (t.bloqueio === "TARDE") return ["Fora do horário (acabou " + hora(p.fimMin) + ")", "parou"];
  if (t.restanteMin == null) return ["Pode assistir · sem limite", "livre"];
  return ["Pode assistir · faltam " + duracao(t.restanteMin), t.restanteMin <= 10 ? "pouco" : "livre"];
}

async function darMais(perfilId, minutos) {
  try {
    await api("POST", "/api/tempo/" + perfilId, { minutos });
    avisar("+" + minutos + " min liberados na TV.");
    return true;
  } catch (e) { avisar(e.message, true); return false; }
}

async function pintarTempo(caixa) {
  let r;
  try { r = await api("GET", "/api/tempo"); } catch (e) { trocar(caixa, el("p.miuda", {}, e.message)); return; }
  const d = estado.dados;
  const cartoes = d.perfis.filter((p) => p.ativo).map((p) => {
    const t = r.perfis.find((x) => x.id === p.id);
    if (!t) return null;
    const [frase, tipo] = situacaoTexto(t, p);
    const limite = p.limiteMin ? p.limiteMin + t.extraMin : null;
    const fracao = limite ? Math.min(1, t.usadoMin / limite) : 0;
    const detalhe = el("div.dia-detalhe");
    const barras = el("div.semana", {}, t.historico.slice().reverse().map((dia, j) => {
      const i = t.historico.length - 1 - j;
      const maior = Math.max(60, p.limiteMin || 0, ...t.historico.map((x) => x.minutos));
      const b = el("button.dia" + (i === 0 ? ".sel" : ""), { onclick: () => { barras.querySelectorAll(".dia").forEach((x) => x.classList.remove("sel")); b.classList.add("sel"); pintarDia(detalhe, dia, i); } },
        el("span.valor", {}, dia.minutos ? String(dia.minutos) : ""),
        el("span.coluna", {}, el("i", { style: "height:" + Math.max(dia.minutos ? 4 : 0, Math.round((dia.minutos / maior) * 100)) + "%" })),
        el("span.nome", {}, nomeDia(dia.dia, i)));
      return b;
    }));
    pintarDia(detalhe, t.historico[0], 0);
    return el("div.caixa.tempo", {},
      el("div.tempo-topo", {},
        el("img.mini", { src: img(p.foto), alt: "" }),
        el("div", { style: "flex:1;min-width:0" }, el("b", {}, p.nome), el("div.estado." + tipo, {}, frase)),
        t.vagalumes ? el("span.vagalumes", { title: "Vagalumes ganhos na Hora de brincar" }, icone("brilho"), String(t.vagalumes)) : null),
      el("div.medidor", {}, el("i", { style: "width:" + Math.round(fracao * 100) + "%" })),
      el("p.miuda", { style: "margin:6px 0 0" }, "Assistiu " + duracao(t.usadoMin) + " hoje" + (limite ? " de " + duracao(limite) : "") + (t.extraMin ? " (com +" + t.extraMin + " min liberados)" : "")),
      el("div.botoes", { style: "margin-top:12px" },
        [15, 30].map((m) => el("button.btn.pequeno" + (tipo === "parou" && m === 15 ? ".forte" : ""), { onclick: async (ev) => { ev.target.disabled = true; if (await darMais(p.id, m)) pintarTempo(caixa); else ev.target.disabled = false; } }, "+" + m + " min")),
        el("button.btn.pequeno", { onclick: () => ajustarTempo(p) }, icone("relogio"), "Limite")),
      el("h3", {}, "Últimos 7 dias"), barras, detalhe);
  });
  trocar(caixa, cartoes, !r.relogioOk ? el("div.alerta.info", {}, icone("alerta"), el("span", {}, "O relógio da TV parece errado agora. O horário permitido só volta a valer quando a TV acertar a hora (ligada na internet).")) : null,
    el("p.miuda", {}, "Só conta o tempo com vídeo tocando. Os minutos ficam guardados na TV: desligar não zera o dia."));
}

function pintarDia(caixa, dia, i) {
  if (!dia.videos.length) { trocar(caixa, el("p.miuda", { style: "margin:8px 0 0" }, i === 0 ? "Nada assistido hoje ainda." : "Nada assistido neste dia.")); return; }
  trocar(caixa, el("ul.vistos", {}, dia.videos.map((v) => el("li", {},
    v.capa ? el("img", { src: img(v.capa), alt: "" }) : el("span.sem"),
    el("span.t", {}, v.serie ? el("small", {}, v.serie) : null, v.titulo),
    el("b", {}, duracao(v.minutos))))));
}

function ajustarTempo(p) {
  const comLimite = interruptor("Limite por dia", "Quando acabar, a TV mostra uma tela calma: \"amanhã tem mais\".", p.limiteMin != null);
  const minutos = el("select.entrada", {}, [15, 30, 45, 60, 90, 120, 150, 180, 240].map((m) => el("option", { value: m }, duracao(m))));
  minutos.value = String(p.limiteMin || 60);
  if (!minutos.value) minutos.append(el("option", { value: p.limiteMin, selected: true }, duracao(p.limiteMin)));
  const comHorario = interruptor("Horário permitido", "Fora dele a TV mostra \"hora de descansar\". Fuso de Brasília.", p.inicioMin != null);
  const inicio = el("input.entrada", { type: "time", value: hora(p.inicioMin ?? 480) });
  const fim = el("input.entrada", { type: "time", value: hora(p.fimMin ?? 1140) });
  const tolerancia = el("select.entrada", {}, [0, 5, 10, 15, 20, 30].map((m) => el("option", { value: m }, m ? "Até " + m + " min" : "Não deixa terminar")));
  tolerancia.value = String(p.toleranciaMin ?? 10);
  const blocoLimite = el("label.campo", {}, el("span", {}, "Minutos por dia"), minutos);
  const blocoHorario = el("div.duas", {}, el("label.campo", {}, el("span", {}, "Das"), inicio), el("label.campo", {}, el("span", {}, "Até"), fim));
  const mostrar = () => { blocoLimite.hidden = !comLimite.valor(); blocoHorario.hidden = !comHorario.valor(); };
  comLimite.addEventListener("change", mostrar); comHorario.addEventListener("change", mostrar); mostrar();
  const salvar = el("button.btn.forte", { onclick: async () => {
    const corpo = { limiteMin: comLimite.valor() ? Number(minutos.value) : null, toleranciaMin: Number(tolerancia.value) };
    if (comHorario.valor()) {
      const a = minDeHora(inicio.value), b = minDeHora(fim.value);
      if (a == null || b == null) return avisar("Escolha o começo e o fim do horário.", true);
      if (a >= b) return avisar("O fim do horário precisa ser depois do começo.", true);
      Object.assign(corpo, { inicioMin: a, fimMin: b });
    } else Object.assign(corpo, { inicioMin: null, fimMin: null });
    salvar.disabled = true;
    try { await api("PUT", "/api/perfis/" + p.id, corpo); await carregarTudo(); avisar("Tempo de " + p.nome + " salvo."); desenhar(); }
    catch (e) { avisar(e.message, true); salvar.disabled = false; }
  } }, icone("check"), "Salvar");
  abrirJanela("Tempo de " + p.nome,
    el("div.caixa", {}, comLimite, blocoLimite),
    el("div.caixa", {}, comHorario, blocoHorario),
    el("label.campo", {}, el("span", {}, "Se acabar no meio do vídeo, deixa terminar?"), tolerancia),
    el("p.miuda", {}, "Faltando 5 minutos, a TV avisa com uma lua e uma voz calma."),
    el("div.botoes", {}, salvar));
}

/** No alto da aba Vídeos: perfil que ficou sem tempo, com o botão de liberar à mão. */
async function avisoSemTempo(alvo) {
  let r;
  try { r = await api("GET", "/api/tempo"); } catch (e) { return; }
  const parados = r.perfis.filter((t) => t.bloqueio !== "NENHUM").map((t) => [t, estado.dados.perfis.find((p) => p.id === t.id && p.ativo)]).filter(([, p]) => p);
  trocar(alvo, parados.map(([t, p]) => el("div.alerta.info", {}, icone("lua"),
    el("span", { style: "flex:1" }, el("b", {}, p.nome + ": "), situacaoTexto(t, p)[0].toLowerCase() + "."),
    el("button.btn.pequeno", { onclick: async (ev) => { ev.target.disabled = true; if (await darMais(p.id, 15)) avisoSemTempo(alvo); } }, "+15 min"))));
}

function editarPerfil(p) {
  let foto = p ? p.foto : "";
  const fotoBox = el("div.perfil", { style: "cursor:default;background:none;border:0" }, el("div.foto", {}, foto ? el("img", { src: img(foto), alt: "" }) : null));
  const nome = el("input.entrada", { value: p ? p.nome : "", maxlength: 24, placeholder: "Nome ou apelido" });
  const ligado = interruptor("Ligado", "Perfis desligados não aparecem na TV.", p ? p.ativo : true);
  const salvar = el("button.btn.forte", { onclick: async () => {
    if (!nome.value.trim()) return avisar("Dê um nome para o perfil.", true);
    salvar.disabled = true;
    try {
      if (p) await api("PUT", "/api/perfis/" + p.id, { nome: nome.value, foto, ativo: ligado.valor() });
      else await api("POST", "/api/perfis", { nome: nome.value, foto });
      await carregarTudo(); avisar("Perfil salvo."); desenhar();
    } catch (e) { avisar(e.message, true); salvar.disabled = false; }
  } }, icone("check"), "Salvar");
  abrirJanela(p ? "Editar perfil" : "Novo perfil",
    fotoBox,
    el("div.botoes", { style: "margin-top:0;justify-content:center" }, el("button.btn.pequeno", { style: "flex:none", onclick: async () => {
      const r = await escolherFoto("perfil");
      if (r) { foto = r; trocar(fotoBox.querySelector(".foto"), el("img", { src: img(foto), alt: "" })); }
    } }, icone("foto"), "Escolher foto")),
    el("label.campo", {}, el("span", {}, "Nome"), nome),
    p ? el("div.caixa", {}, ligado) : null,
    p ? el("button.btn.largo", { style: "margin-top:4px", onclick: () => { fecharJanela(); ajustarTempo(p); } }, icone("relogio"), "Tempo por dia: " + resumoLimite(p)) : null,
    el("div.botoes", {},
      p ? el("button.btn.perigo", { "aria-label": "Apagar perfil", onclick: async () => {
        if (!(await confirmar("Apagar o perfil \"" + p.nome + "\"?", "O \"continuar assistindo\" e os favoritos dele se perdem.", "Apagar", true))) return;
        try { await api("DELETE", "/api/perfis/" + p.id); await carregarTudo(); avisar("Perfil apagado."); desenhar(); } catch (e) { avisar(e.message, true); }
      } }, icone("lixo")) : null,
      salvar));
}

// ------------------------------------------------------------------ mais
function telaMais(main) {
  const d = estado.dados;
  main.append(el("h1", {}, "Mais"));

  // Atualização
  const caixaAtualizar = el("div.caixa", {}, el("div.carregando", { style: "padding:10px" }, el("div.girando")));
  main.append(el("h2", {}, "Atualizar o app da TV"), caixaAtualizar);
  pintarAtualizacao(caixaAtualizar);

  // Backup
  const restaurar = el("input", { type: "file", accept: "application/json,.json", style: "display:none" });
  restaurar.onchange = async () => {
    const arq = restaurar.files[0];
    if (!arq) return;
    if (!(await confirmar("Restaurar este backup?", "Tudo o que está na TV agora (vídeos, séries, perfis, fileiras) será trocado pelo que está no arquivo.", "Restaurar", true))) return;
    try { const r = await api("POST", "/api/backup", arq, "application/json"); await carregarTudo(); avisar("Backup restaurado: " + r.videos + " vídeos."); desenhar(); }
    catch (e) { avisar(e.message, true); }
  };
  main.append(el("h2", {}, "Backup"),
    el("div.caixa", {},
      el("p.dica", {}, "Guarda num arquivo todos os vídeos, séries, perfis e fotos. Útil se trocar de TV ou reinstalar o app."),
      el("div.botoes", { style: "margin-top:0" },
        el("a.btn", { href: "/api/backup", download: "vagalume-backup.json" }, icone("baixar"), "Baixar"),
        el("button.btn", { onclick: () => restaurar.click() }, icone("subir"), "Restaurar")),
      restaurar));

  if (d.temTeste) main.append(el("h2", {}, "Vídeos de exemplo"), el("div.caixa", {}, el("p.dica", {}, "Os curtas da Blender que vieram com o app."), el("button.btn.perigo.largo", { onclick: apagarExemplos }, "Apagar exemplos")));

  // Diagnóstico (para mandar a quem conserta, se algo der errado na TV)
  const caixaDiag = el("div.caixa", {}, el("div.carregando", { style: "padding:10px" }, el("div.girando")));
  main.append(el("h2", {}, "Diagnóstico"), caixaDiag);
  pintarDiagnostico(caixaDiag);

  // Segurança
  main.append(el("h2", {}, "Segurança"),
    el("div.caixa", {},
      el("div.botoes", { style: "margin-top:0" },
        el("button.btn", { onclick: trocarPin }, "Trocar PIN"),
        el("button.btn", { onclick: async () => { await api("POST", "/api/sair"); estado.entrou = false; desenhar(); } }, "Sair")),
      el("p.miuda", { style: "margin:12px 0 0" }, "Este celular fica lembrado por 30 dias. O painel só funciona no Wi-Fi de casa, com o Vagalume aberto na TV.")));

  main.append(el("p.miuda", { style: "text-align:center;margin-top:28px" }, "Vagalume " + d.versao + " · sem anúncios, sem rastreadores · tudo fica na sua TV"));
}

async function pintarDiagnostico(caixa) {
  let d;
  try { d = await api("GET", "/api/diagnostico"); } catch (e) { trocar(caixa, el("p.dica", {}, e.message)); return; }
  const linha = (rotulo, valor) => el("div.diag", {}, el("span", {}, rotulo), el("b", {}, valor));
  const partes = [
    linha("Aparelho", d.aparelho || "—"),
    linha("Android", d.android || "—"),
    linha("Versão do app", d.versao || "—"),
    linha("Memória livre", d.memoriaLivreMb != null ? d.memoriaLivreMb + " de " + d.memoriaTotalMb + " MB" : "—"),
    linha("Espaço livre", d.espacoLivreMb != null ? d.espacoLivreMb + " MB" : "—"),
    linha("Internet da TV", d.internet == null ? "—" : d.internet ? "ok" : "sem internet"),
  ];
  if (d.ultimoErro) {
    const texto = el("textarea.entrada.erro", { readonly: true, rows: 6 });
    texto.value = d.ultimoErro;
    texto.addEventListener("focus", () => texto.select());
    partes.push(
      el("p.dica", { style: "margin:14px 0 6px" }, "O app teve um problema e abriu de novo sozinho. Toque no texto, copie e mande para quem cuida do app."),
      texto,
      el("div.botoes", {}, el("button.btn.pequeno", { onclick: async () => { await api("DELETE", "/api/diagnostico"); pintarDiagnostico(caixa); } }, "Limpar")));
  } else {
    partes.push(el("p.miuda", { style: "margin:12px 0 0" }, "Nenhum erro anotado. Tudo certo."));
  }
  trocar(caixa, ...partes);
}

async function pintarAtualizacao(caixa) {
  let a;
  try { a = await api("GET", "/api/atualizacao"); } catch (e) { trocar(caixa, el("p.dica", {}, e.message)); return; }
  const botoes = el("div.botoes");
  if (a.nova) {
    botoes.append(el("button.btn.forte.largo", { onclick: async () => {
      try {
        await api("POST", "/api/atualizacao");
        avisar("Baixando na TV...");
        const t = setInterval(async () => {
          const e = await api("GET", "/api/atualizacao").catch(() => null);
          if (!e) return;
          if (e.erro) { clearInterval(t); avisar(e.erro, true); pintarAtualizacao(caixa); }
          else if (!e.baixando) { clearInterval(t); trocar(caixa, el("div.alerta.info", {}, icone("tv"), "Olhe a TV: aparece a tela de instalação. Use o controle para apertar \"Instalar\". Depois o Vagalume abre sozinho (se não abrir, aperte \"Abrir\") e você recarrega esta página.")); }
          else caixa.querySelector(".progresso b") && (caixa.querySelector(".progresso b").style.width = e.progresso + "%");
        }, 1000);
        caixa.append(el("div.progresso", {}, el("b")));
      } catch (e) { caixa.append(el("div.alerta", {}, icone("alerta"), e.message)); }
    } }, icone("baixar"), "Atualizar a TV para a " + a.nova));
  } else {
    botoes.append(el("button.btn", { onclick: async () => { trocar(caixa, el("div.carregando", { style: "padding:10px" }, el("div.girando"))); await api("POST", "/api/atualizacao/verificar").catch(() => null);
      // Espera a TV terminar de procurar (o Stick pode demorar), no máximo 30 s.
      for (let i = 0; i < 30; i++) { await new Promise((ok) => setTimeout(ok, 1000)); const e = await api("GET", "/api/atualizacao").catch(() => null); if (e && !e.procurando) break; }
      pintarAtualizacao(caixa); } }, "Procurar agora"));
  }
  trocar(caixa, 
    el("p", { style: "margin:0 0 4px" }, a.nova ? el("b", { style: "color:var(--vagalume)" }, "Versão nova " + a.nova + " disponível!") : el("b", {}, "A TV está na versão " + a.atual)),
    a.nova ? el("p.dica", { style: "white-space:pre-wrap;max-height:160px;overflow:auto" }, (a.notas || "").replace(/[#*`]/g, "").trim())
      : a.falhaBusca ? el("div.alerta", {}, icone("alerta"), el("span", {}, "A TV não conseguiu procurar versão nova (" + a.falhaBusca + "). Tente de novo em alguns minutos. Se continuar, atualize uma vez pelo app Downloader com o endereço is.gd/vagalumetv."))
      : a.verificadoEm ? el("p.dica", {}, "É a mais nova (procurado às " + new Date(a.verificadoEm).toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" }) + ").")
      : el("p.dica", {}, "Ainda não procurou. Toque em Procurar agora."),
    a.nova && !a.podeInstalar ? el("div.alerta.info", {}, icone("alerta"), "Na primeira vez, a TV pede uma permissão: Configurações → Minha Fire TV → Opções do desenvolvedor → Instalar apps desconhecidos → Vagalume (Ligado).") : null,
    botoes);
}

function trocarPin() {
  const atual = el("input.entrada.pin", { type: "password", inputmode: "numeric", maxlength: 8, autocomplete: "current-password" });
  const novo = el("input.entrada.pin", { type: "password", inputmode: "numeric", maxlength: 8, autocomplete: "new-password" });
  abrirJanela("Trocar PIN",
    el("label.campo", {}, el("span", {}, "PIN atual"), atual),
    el("label.campo", {}, el("span", {}, "PIN novo (4 a 8 números)"), novo),
    el("div.botoes", {}, el("button.btn.forte.largo", { onclick: async () => {
      try { await api("PUT", "/api/pin", { atual: atual.value, novo: novo.value }); avisar("PIN trocado."); fecharJanela(); }
      catch (e) { avisar(e.message, true); }
    } }, "Trocar")));
}

// ------------------------------------------------------------------ começar
iniciar();
