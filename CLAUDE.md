# CLAUDE.md — Streaming particular da família

Regras deste projeto. Valem pra qualquer sessão que trabalhe aqui.

## O projeto em uma frase

App de vídeo só da família, rodando num Fire TV Stick na sala, com cara de streaming grande, conteúdo infantil escolhido pelo pai (cadastrado por link), e um painel que abre no celular pelo Wi-Fi de casa, servido pela própria TV. Sem nuvem, sem custo.

## Como trabalhar com o dono do projeto

- **Português simples.** Ele não é programador de formação, mas já publicou app com GitHub, Supabase e Vercel. Explique o porquê das decisões em uma ou duas frases, sem jargão desnecessário.
- **Perguntas:** no máximo 5 por rodada de planejamento, **uma por vez**, sempre com a sua recomendação.
- **Fases:** trabalhe uma fase por vez. No fim de cada uma, pare, mostre funcionando e espere o ok antes de seguir.
- **Não comece a fase seguinte sem ok explícito.** Antes da fase 1 ser aprovada, a frase de liberação é "pode começar".
- **Seja direto:** se uma ideia for ruim, cara ou complicada demais, diga e sugira alternativa.
- **Dinheiro:** gasto zero ou perto disso. Antes de usar qualquer serviço pago, mostre o custo conferido no site oficial na data de hoje.
- **Tecnologia:** pode questionar a stack sugerida, explicando em uma frase por que a alternativa é melhor.

## Quem usa

| Perfil | Idade | Observação |
|---|---|---|
| Criança principal | pré-escolar | Usuária principal. **Não lê.** Usa o controle sozinha. |
| Criança menor | bebê | Perfil existe, mas começa **desligado**. |
| Pai (admin) | — | Administra pelo celular, no painel, no Wi-Fi de casa. |

## Arquitetura (decidida: tudo na TV)

Um único app Android no Fire Stick faz tudo:

1. **App da TV** — onde as crianças assistem.
2. **Painel dos pais** — página web servida **pelo próprio app**, aberta no celular pelo Wi-Fi de casa (QR code na TV + PIN). Mobile-first.
3. **Dados** — guardados **no próprio Stick** (banco local). Sem backend na nuvem, sem Supabase, sem Vercel, sem contas.

- Vídeos **não** ficam no app: só links (YouTube pelo player oficial, ou link direto de arquivo).
- Administração só funciona **dentro de casa** (mesma rede Wi-Fi). Aceito pelo dono.
- Backup: painel exporta/importa um arquivo com toda a configuração.

## Aparelho de destino (restrições duras)

- **Amazon Fire TV Stick HD (1ª geração, modelo de 2024)**, **Fire OS 7.7.1.8** (PS7718/5828), baseado no Android 9 → **API 28**. Confirmado pelo dono com foto da tela "Sobre" em 16/12/2026.
- Armazenamento interno: 5,35 GB no total, só **~1,45 GB livres**. O app tem que ser pequeno e o cache de imagens/vídeo limitado.
- Instalação sem loja: app **Downloader** (principal) ou **ADB via Wi-Fi** (reserva).
- **Sem Google Play Services.** Nada que dependa dele (Firebase Cloud Messaging, Google Sign-In, Play Integrity, Cast SDK etc.).
- Aparelho fraco, pouca memória: **fluidez vale mais que efeito bonito.** Imagens redimensionadas no tamanho certo, nada de blur pesado, animação curta e barata.
- **Só controle remoto:** setas, OK, voltar, play/pause. Nada de toque ou mouse.
- Teste de verdade é no Fire Stick físico, não só no emulador.

## Stack sugerida (pode ser questionada)

- **TV:** Kotlin nativo, Compose for TV, Media3 (ExoPlayer) pra link direto, YouTube IFrame API num WebView pra links do YouTube.
- **Painel:** servidor HTTP leve embutido no app + página web simples (sem framework pesado).
- **Dados:** banco local no aparelho (Room/SQLite).
- **Vídeos:** não hospedados pelo app. Links do YouTube (player oficial) ou links diretos de arquivo. Ver "Decisões registradas".

## Experiência na TV

### Visual
- Referência: estrutura e acabamento de streaming grande. Cinematográfico, imagem ocupando a tela, fundo escuro, pouca interface.
- Infantil pelo **conteúdo e simplicidade**, **não** por desenhinho, nuvem, cor berrante ou fonte de festinha.
- **Nome, logo, cores e ícones próprios.** Nunca copiar marca, logo, som de abertura ou telas da Netflix (ou de qualquer outro serviço).

### Telas
1. **Abertura:** animação da marca, no máximo 2 s.
2. **Quem vai assistir?** Fotos grandes. Se só um perfil estiver ligado, pula direto.
3. **Início:** destaque grande no topo (imagem de ponta a ponta + assistir); fileiras: Continuar assistindo, Favoritos, Novidades, categorias do pai. Capa em foco cresce de leve, ganha contorno claro e o fundo muda junto. Cada fileira lembra a última capa focada.
4. **Série:** episódios em capas grandes, já focado no próximo a assistir.
5. **Player:** tela cheia, retoma de onde parou, OK pausa, ←/→ = −10 s/+10 s, controles somem sozinhos.
6. **Fim do vídeo:** o próximo (episódio seguinte ou o mais parecido) começa sozinho depois de uma contagem de 10 s, com anel amarelo (pedido do dono, 16/12/2026; desligável no painel). "Ver de novo" + até 3 sugestões; setas cancelam a contagem.
7. **Acabou o tempo:** tela calma, sem susto, "amanhã tem mais".

### Regras pra quem não lê (inegociáveis)
- Tudo utilizável **só por imagem**. Texto é apoio.
- Ao parar numa capa, o app **fala o nome** do vídeo (desligável). Pode usar áudio gravado pelo pai no painel.
- **No máximo 5 fileiras** no início e **4 capas visíveis** por vez.
- Item focado **óbvio a 3 metros**.
- **Foco nunca some nem trava. Isso é bug grave**, trate como bloqueador.
- **Internet caiu:** imagem amigável + tentativa automática. **Nunca** mensagem técnica na tela.

## Controle dos pais

- Limite diário por perfil, padrão **60 min**.
- Horário permitido (ex.: 8h–19h), fuso **America/Sao_Paulo**.
- Aviso visual faltando 5 min.
- Tempo **gravado no aparelho** a cada poucos segundos: fechar/abrir o app ou reiniciar o Stick não zera.
- Relógio: usar a hora do sistema com fuso America/Sao_Paulo; considerar que o relógio pode estar errado logo após ligar (tratar com cuidado).
- Liberar +15 min pelo painel no celular (só no Wi-Fi de casa).
- Tolerância no fim do tempo: termina o vídeo se faltarem até **10 min** (ajustável).
- Configurações na TV protegidas por **PIN**.

## Painel dos pais

- Cadastrar vídeo **colando um link** (YouTube ou arquivo direto). Pra vídeo do YouTube, puxar título e capa automaticamente quando possível.
- Sem upload de vídeo nem conversão. Vídeos do próprio pai: link do **Google Drive** (decisão 59) ou YouTube; exceção: os curtos da Hora de brincar (decisão 41).
- Título, capa (a do link ou imagem enviada), áudio do título (arquivo gravado no celular), categoria, série, episódio.
- Escolher quais perfis veem cada vídeo.
- Arrastar pra ordenar fileiras; escolher destaque.
- Publicar/despublicar sem apagar.
- Histórico: o que cada um viu e minutos por dia.

## Conteúdo

- V1: **só vídeos escolhidos pelo pai**, cadastrados por link (os dele, no Google Drive ou no YouTube, ou de fontes legais).
- YouTube entra já na V1, **sempre pelo player oficial** (ver decisão 3).
- **Proibido** baixar vídeo de Netflix, YouTube ou qualquer streaming.
- Vídeos de teste: curtas abertos da Blender Foundation, **conferindo a licença de cada um** e registrando a atribuição.

## Segurança e privacidade

- Tudo privado. Nada sai da casa: dados só no Stick.
- Painel acessível só na rede local e **protegido por PIN**, com bloqueio temporário após várias tentativas erradas. Sem nada exposto à internet.
- Pareamento do celular por **QR code** mostrado na TV. Nunca digitar senha no controle.
- Nenhum segredo no código. Se surgir algum, só em arquivo fora do Git.
- Teste automatizado provando que o painel recusa acesso sem PIN.
- **Sem anúncio, sem rastreador, sem analytics de terceiros.**

## Fases

1. **Plano** — perguntas, arquitetura, tabelas, custo mensal estimado, riscos. Para e espera.
2. **Design** — 3 direções visuais pra tela de início, imagens 1920×1080. Dono escolhe. Para e espera.
3. **App navegável na TV** — início, perfis e player com vídeos de teste, instalado no Fire Stick. Para e espera.
4. **Painel** — cadastrar um vídeo pelo celular e ele aparecer na TV. Para e espera.
5. **Controle dos pais** — limite, horário, PIN, histórico. Para e espera.
5b. **Hora de brincar** — vídeos do pai, pausa com pote de vagalumes, coleção (decisões 40–41). Para e espera.
6. **Acabamento** — fala dos títulos, quedas de internet, desempenho, ícone.

## Critérios de pronto

- Do celular à TV: cadastra um vídeo e assiste sem mexer em código.
- A criança principal abre, escolhe e assiste sozinha, sem explicação.
- Navegação sem engasgo no **Fire Stick real**.
- 30 min de uso sem travar nem fechar.
- Limite do dia continua valendo após reiniciar o aparelho.
- README em português: instalar por ADB, atualizar o app, recuperar acesso (PIN esquecido) e restaurar backup.

## Status atual

- Fase 1 (Plano): **aprovada** ("pode começar", 16/12/2026).
- Fase 2 (Design): **aprovada** — B com a barra de ícones da C → `design/final-vagalume.png`.
- Fase 3 (App navegável): **aprovada** — v0.3.0 instalada e funcionando no Fire Stick do dono (16/12/2026), link curto `is.gd/vagalumetv`.
- Fase 4 (Painel): **aprovada** (o dono liberou a fase 5 com "Pode começar", 16/12/2026). Histórico: a v0.4.1 corrige vídeo novo escondido fora da tela; v0.4.2 capas do YouTube; v0.4.3 legenda no ↑/↓ e nome na tela; v0.4.4 assinatura no Android 9 (quem tem até a 0.4.3 atualiza uma vez pelo Downloader); v0.4.5 e v0.4.6 rodadas noturnas (desempenho, visual, fala dos títulos, internet caída, Voltar seguro, diagnóstico).
- Fase 5 (Controle dos pais): **aprovada** (16/12/2026). 0.5.3 nomes arrumados e filmes; 0.5.4 travamento, legenda/áudio na pausa, Internet Archive. A fase 5 entregou: limite por dia, horário, aviso de 5 min, tolerância, tela calma, PIN na TV para dar mais tempo, +15/+30 pelo painel, histórico de 7 dias e fileira "Você vai gostar".
- Fase 5b (Hora de brincar): **pronta na 0.6.0, esperando o ok do dono.**
- 0.7.0: Início no formato dos streamings grandes (menu lateral, seções Séries/Filmes/Favoritos), YouTube em H.264 e vídeos pelo Google Drive.
- Publicação: APK por GitHub Release (arquivo `VERSAO`; o Actions cria a Release sozinho, esta sessão não consegue enviar tags). Secrets da chave de assinatura criados pelo dono (16/12/2026). Vídeos de teste na Release `videos-teste`.

## Decisões registradas

1. **Aparelho:** Fire TV Stick HD 1ª geração, Fire OS 7.7.1.8 (Android 9). App da TV com `minSdk 28` (dá pra baixar depois se surgir outro aparelho).
2. **Custo zero.** O dono não quer pagar nada.
3. **Acervo grande:** filmes de ~1 h e muitas séries. Guardar vídeo na nuvem grátis não comporta (10 GB do R2 ≈ 11 filmes em 720p). **O app não hospeda vídeo: guarda links.**
   - **YouTube** pelo player oficial (IFrame API). Vale para canais oficiais e para vídeos do próprio dono subidos como "não listado". O YouTube armazena e converte, sem custo. Limitação aceita: pode aparecer anúncio em vídeo monetizado e alguns vídeos bloqueiam incorporação.
   - **Link direto de arquivo** (MP4/HLS), tocado no nosso player Media3: domínio público (Internet Archive), curtas da Blender etc.
   - Só conteúdo que o dono tem direito de usar. Nada pirata, nada de Netflix/Disney/etc.
   - Supabase Storage e R2 para vídeo: **descartados**.
4. **Tolerância no fim do tempo:** termina o vídeo se faltarem **até 10 min**. Ajustável no painel, por perfil.
5. **Sem Supabase, sem nuvem.** Dono não precisa administrar fora de casa. Tudo roda no Stick (ver "Arquitetura").
6. **Instalação com o mínimo de trabalho:** APK gerado automaticamente pelo GitHub (Actions) e publicado em Releases; dono instala pelo app **Downloader** da Fire TV. Depois da primeira instalação, o próprio app avisa e instala atualizações (com PIN). O computador do dono fica só de reserva (ADB pra investigar travamento). Isso exige repositório **público** (só código, sem dados pessoais) — informado ao dono no plano.

7. **Visual e nome:** **Vagalume**. Referência obrigatória: `design/final-vagalume.html` / `.png`.
   - Fundo azul-noite (#070B16 com gradientes navy), cor de destaque amarelo-vagalume **#FFE27A**, texto #F3F5FA. Fonte **Nunito** (900 títulos, 700–800 resto), embutida no app.
   - Logo: palavra "vagalume" em minúsculas + pontinho amarelo brilhante.
   - ~~Destaque do topo numa "janela" de cantos arredondados~~ → desde a 0.7.0 a arte vai de ponta a ponta (decisão 57).
   - **3 capas grandes por fileira** (16:9, cantos 24px), nome sobre a capa em baixo.
   - Foco: contorno amarelo 7px + brilho amarelo + capa cresce ~6%. As outras capas ficam um pouco apagadas.
   - ~~Barra de ícones por fileira, uma fileira por vez, destaque em janela arredondada~~ → trocado na 0.7.0 pelo formato da decisão 57 (pedido do dono). Cores, fonte, logo e foco continuam.
   - Margens seguras de TV: ~96px nas laterais, ~48px em cima/embaixo.

8. **Repositório público** `guilhermeranulfo17/vagalume`. Nada pessoal nele: nomes e fotos reais dos filhos ficam só na TV; no código, perfis de exemplo ("Perfil 1", "Perfil 2").
9. **Foco:** cada tela tem um único ponto de foco (`Modifier.controleRemoto`) e o item selecionado é estado desenhado. Isso garante que o foco nunca some. Não usar foco nativo por item.
10. **Tela fixa de 960x540 dp** (`TelaDeTV` ajusta a densidade): medidas em dp = pixels do desenho ÷ 2.
11. **compileSdk 37.2** (exigido pelo Coil 3.7), `targetSdk 36`, `minSdk 28`. Build local precisa de `dl.google.com` liberado (ambiente "vagalume").

12. **Dados num arquivo JSON** no aparelho (`Loja`), não Room: catálogo pequeno (centenas de itens), grava inteiro de forma atômica com cópia anterior. Menos dependências e mais simples de fazer backup.
13. **Painel:** NanoHTTPD na porta 8765 (tenta até 8770) enquanto o app estiver aberto. Botão ☰ do controle abre o QR (`http://IP:porta/#c=CÓDIGO`). Criar/trocar PIN esquecido exige o código do QR (15 min, uso único). PIN com PBKDF2, bloqueio progressivo após 5 erros, cookie HttpOnly SameSite=Strict de 30 dias, cabeçalho `X-Vagalume` obrigatório nas mudanças, só IPs da rede local e Host numérico.
14. **Playlist do YouTube** é lida no navegador do celular pela IFrame API oficial (`getPlaylist`), sem chave de API; nome e capa de cada vídeo pelo oEmbed (feito pela TV).
15. **Atualização:** a TV consulta a Release mais nova no GitHub (ao abrir e a cada 6 h); o pai instala pelo painel; o app confere a assinatura antes de abrir o instalador. Precisa da permissão "Instalar apps desconhecidos" para o Vagalume (uma vez).
16. **Áudio do título gravado pelo pai** fica para a fase 6, junto com a fala dos títulos (navegador em http não deixa gravar microfone; vai por arquivo).
17. Ambiente "vagalume" também libera `www.youtube.com`, `i.ytimg.com`, `s.ytimg.com` para testar o painel aqui.
18. **Vídeo novo pelo painel:** a TV vai sozinha até a capa dele (e sai da tela do QR). A fileira confere a rolagem quando a lista muda (a lista com chaves guardava a posição antiga e escondia o novo).
19. **Imagens da internet:** Coil 3 só abre https com `coil-network-okhttp`, registrado à mão no `newImageLoader` (teste `ImagemDaInternetTest`). Capa que não abre mostra `CapaSemImagem` com o nome.
20. **Nome na tela:** o dono pediu "Ranulfo TV" no lugar de "vagalume", só no visual. Fica como ajuste no painel (Na TV → Nome na tela), guardado na TV, para o sobrenome não ir para o repositório público. Nome do app no menu da Fire TV, painel e código continuam "Vagalume".
21. **Legenda:** começa sempre desligada (alguns vídeos ligavam sozinhos), pelo módulo `captions` da IFrame API. Desde a 0.5.4 fica num botão da **pausa** (↓ chega, ←/→ escolhe, OK troca); ↑/↓ com o vídeo tocando não mudam nada (o dono trocava sem querer).
22. **Qualidade do YouTube:** o player oficial incorporado escolhe a qualidade sozinho (internet + quadros perdidos); não existe jeito permitido de forçar 1080p. Baixar o vídeo para tocar no nosso player é proibido (regra do projeto). O app reduz o próprio trabalho durante o vídeo para não roubar fôlego do aparelho.
23. **Recomendações** ("algoritmo"): calculadas na própria TV a partir do que cada perfil assiste, sem pixel de rastreamento nem serviço de fora. Entram na fase 5, junto com o histórico.
24. **Assinatura no Android 9:** `getPackageArchiveInfo` só lê certificados com `GET_SIGNATURES` (conferido no código do Android 9); usar `GET_SIGNATURES or GET_SIGNING_CERTIFICATES` e ler `signingInfo ?: signatures` (`Atualizador.FLAGS_ASSINATURA`).
25. **Voz ("Alexa, abrir Vagalume"):** o nome do app no aparelho continua "Vagalume" (o dono achou melhor de falar). Com app instalado por fora da loja, a Alexa às vezes não abre; não há como o app garantir. Plano B: deixar o ícone na primeira posição da tela inicial.
26. **Fileiras na tela inicial da Fire TV** (como as que aparecem embaixo do Prime Video): as de cada app são só para apps da loja da Amazon. A fileira "Recomendado pelos seus apps" talvez aceite o Vagalume (não confirmado para app instalado por fora, e no Fire OS 7 pode nem aparecer). Fica como experimento na fase 6, sem promessa; dentro do app as fileiras já existem.
27. **Desempenho na TV:** `src/main/baseline-prof.txt` (perfil de compilação com o app, Compose e Coil); troca de fileira sem Crossfade; capa apagada por alpha (sem camada extra); pré-carregamento das imagens vizinhas (`Imagens.precarregar`, no tamanho exato em px); cache de imagens em 25% da memória; `TelaDeTV` sem `BoxWithConstraints`. Sem emulador acelerado aqui: medir no aparelho.
28. **Imagens grandes do YouTube:** destaque, fundo de série e carregamento do player tentam `maxresdefault` → `sddefault` → a original (`Imagens.opcoes(grande = true)`), lembrando as que não existem.
29. **Fala dos títulos:** `TextToSpeech` do aparelho em pt-BR (`sistema/Fala.kt`); só fala se houver voz em português; fala onde o foco para por 650 ms (`FalarAoParar`); para ao abrir o vídeo; ajuste `falar` no catálogo (painel: Na TV → Voz). Áudio gravado pelo pai continua para depois.
30. **Voltar no Início:** fora do topo, sobe para o destaque; no topo, sai. Evita a criança fechar o app sem querer.
31. **Pausa do YouTube:** a capa cobre a tela (o YouTube mostra miniaturas de outros vídeos na pausa).
32. **Internet:** `sistema/Conexao.kt` (callback da rede): aviso "Sem internet" no Início; ao voltar, imagens e player tentam de novo na hora.
33. **Diagnóstico:** `sistema/Diagnostico.kt` anota o erro em `filesDir/ultimo-erro.txt` e reabre o app (no máximo uma vez a cada 20 s); painel mostra em Mais → Diagnóstico (`GET/DELETE /api/diagnostico`, com PIN). Nada sai da TV sozinho.
34. **Tempo de tela:** conta só com vídeo tocando (`Contador` no player), grava a cada 5 s em `dados/Uso.kt` (SharedPreferences "uso", 35 dias). Regras puras em `dados/Tempo.kt`. Limite padrão 60 min ligado (arquivo antigo sem o campo = 60; nulo = sem limite); horário começa desligado; tolerância 10 min; fuso America/Sao_Paulo.
35. **Relógio errado:** o dia nunca volta para trás (guarda o último dia visto); com o relógio antes de 2026, o horário permitido não é cobrado, mas o limite do dia continua.
36. **Mais tempo:** soma minutos ao limite do dia **e** libera fora do horário pelo mesmo tempo (`Uso.darMais`). Pelo painel (`POST /api/tempo/{perfil}`, 5–240 min) ou na TV: ☰ na tela calma → teclado de PIN na tela (mesmo PIN do painel, `Seguranca.conferir`, sem abrir sessão de celular, erros contam para o bloqueio) → +15/+30/+60.
37. **Tela calma** (`ui/TelaDescanso.kt`): lua, estrelas paradas, "Acabou o tempo de hoje / Amanhã tem mais!", fala a frase. Substitui Início e Série quando bloqueado; no player aparece por cima com o vídeo pausado. A seleção de perfis continua livre.
38. **Recomendações** ("Você vai gostar", `Repositorio.paraVoce`): pontos por categoria e série do que o perfil assistiu nos últimos 14 dias (recente pesa mais: 0,85 por dia) e dos favoritos; sem repetir o que já começou ou terminou; entra logo abaixo do "Continuar" na ordem do pai. O fim do vídeo usa os mesmos gostos.
39. **Depois de atualizar:** o instalador fecha o app e o painel sai do ar. `sistema/AoAtualizar.kt` (MY_PACKAGE_REPLACED) abre o app de novo sozinho; no Android 9 o sistema permite. Vale a partir da 0.5.1.
40. **Hora de brincar** (ideia do dono, 16/12/2026; começa depois do ok da fase 5): no **fim de um desenho** (nunca no meio), se a criança assistiu tempo seguido (padrão 30 min de TV → 15 min de brincar, ajustável no painel), a TV toca um vídeo do pai (sorteado, sem repetir o último), mostra a atividade e um **pote que se enche de vagalumes** até acabar a pausa (sem números: ela não lê). TV bloqueada durante a pausa (só ☰ + PIN libera). No fim, som alegre e vídeo opcional "pode voltar". Cada pausa cumprida vira um vagalume na coleção da criança (prêmio por brincar, não por assistir).
41. **Vídeos do pai (escolha A):** enviados pelo painel e guardados **só na TV** (nunca no repositório nem na internet; podem ter o nome real da criança). Até 1 min cada e cerca de 10 vídeos (o Stick tem ~1,4 GB livres). O backup não leva esses vídeos (arquivo grande demais); avisar no painel.
42. **Painel sempre no ar:** `sistema/ServicoPainel.kt` é um serviço em primeiro plano (liga com o app e quando a TV liga, `AoLigarTv`) que segura o processador e o Wi-Fi acordados, para o celular achar a TV mesmo com o Vagalume fora da tela ou a TV no descanso. TV desligada da tomada continua sem painel.
43. **Endereço fixo `vagalume.local`:** `sistema/Mdns.kt` responde a esse nome na rede de casa (mDNS, como impressoras), então o atalho do celular não quebra quando o roteador troca o número da TV. O Host `vagalume.local` é aceito pelo painel. O QR continua com o número (funciona sempre). Se o mDNS falhar no aparelho, plano B: reservar o IP da TV no roteador.
44. **Próximo automático:** `autoplay` no catálogo (padrão ligado), contagem `CONTAGEM_SEG` = 10 s na `TelaFim`; não começa se o tempo de tela acabou.
45. **Nomes arrumados sem IA** (pedido do dono, 16/12/2026): regras na própria TV (`painel/Nomes.kt`), sem serviço de fora (IA custaria dinheiro e mandaria os dados para fora de casa). Tira enfeites do YouTube, acha série (uma que já existe, o canal ou o primeiro pedaço quando tem "episódio"), temporada/episódio e arruma TUDO MAIÚSCULO. `/api/link` devolve `titulo` arrumado, `original`, `serieSugerida`, `episodio`, `filmeNoNome`, `compilacao`. Na importação de playlist, o nome da série sai do nome do episódio.
46. **Filme:** nome com "filme"/"the movie", ou 40 min ou mais sem cara de série nem de compilação ("compilação", "1 hora de..."). A duração do YouTube vem do player oficial escondido no celular (`duracaoYoutube`); a TV também aprende ao tocar. Vai para a categoria "Filmes" (criada sozinha, ícone `claquete`).
47. **Arrumar nomes:** `POST /api/organizar` com `aplicar:false` só lista; com `aplicar:true` e as `chaves` marcadas, aplica recalculando sobre o catálogo do momento. Vídeos de exemplo ficam de fora. Vídeo solto com série que ainda não existe não perde o nome da série.
48. **Áudio em português:** a IFrame API oficial não tem como trocar o áudio. A TV diz ao YouTube que é em português: `hl=pt-BR` nos parâmetros do player (`comIdiomaPortugues`, a biblioteca não tem esse ajuste) e o idioma do app/navegador em pt-BR (`VagalumeApp`). Vídeo só em inglês: trocar por versão dublada. Arquivo (Media3): prefere áudio "pt" e troca na pausa.
49. **Travamento com muitos vídeos (0.5.4):** índices no `Catalogo` (por id e episódios por série), fileiras montadas fora da linha principal (`Repositorio.montarFileiras` + `TelaInicio` mostra as últimas enquanto isso), sugestões do fim em segundo plano, duração aprendida gravada em segundo plano, pedidos do painel com prioridade baixa (`Painel.PRIORIDADE`) e importação de playlist com 2 pedidos por vez.
50. **Internet Archive:** `archive.org/details/ID` → `InternetArchive` lê `archive.org/metadata/ID` (público, sem chave) e escolhe um .mp4 por vídeo (h.264 > MPEG4 > 512Kb). Um vídeo = cadastro normal; vários = `tipo: colecao` (série em lote, fonte ARQUIVO). Licença livre = publicdomain/creativecommons; senão o painel avisa. Outros sites de streaming continuam proibidos.
51. **Hora de brincar, como ficou (0.6.0):** regras em `dados/HoraDeBrincar.kt`; tempo seguido, pausa e coleção em `Uso` (chaves `bs`/`bu`/`bp`/`bv`/`bpai`), então a pausa continua depois de fechar o app ou reiniciar. Ficar `brincarMin` sem assistir zera o tempo seguido. A pausa nunca passa do tamanho dela (relógio voltando não prende a criança). Começa só no fim do vídeo (`TelaPlayer.aoBrincar`), antes do próximo automático. Tela em `ui/TelaBrincar.kt` (pote desenhado em Canvas, 10 quadros/s; som do sino sintetizado em `sistema/Som.kt`, sem arquivo de áudio).
52. **Vídeos do pai no painel:** `POST /api/pai?titulo=&fim=&duracao=` grava direto no disco (`noBackupFilesDir/pai`, nome `id.mp4|mov`, confere "ftyp"); limites: 150 MB, 75 s, 10 vídeos, 300 MB livres de folga. `PUT/DELETE /api/pai/{id}`, `PUT /api/brincar`, `POST /api/brincar/testar` (teste de 1 min, sem vagalume). O catálogo (e o backup) guarda só nome/tipo/duração; `paiNaTv` em `/api/tudo` diz quais arquivos existem.
53. **Busca de atualização (0.6.1):** a TV 0.5.1 do dono dizia "É a mais nova" com a 0.6.0 publicada (falha silenciosa ou painel desistindo em 2,5 s). Agora: API do GitHub e, se falhar, o endereço `github.com/…/releases/latest` (a versão vem no redirecionamento); motivo da falha (`falhaBusca`) e `procurando` no `/api/atualizacao`; o painel espera até 30 s e mostra o erro com o plano B (Downloader + is.gd/vagalumetv).
54. **Próximo episódio na pausa (0.6.2):** o dono procurou um botão para pular de episódio. Na pausa, quando o vídeo é de uma série e existe o seguinte, o primeiro botão é "Próximo episódio" (a primeira sugestão de `Repositorio.sugestoes` já é o episódio seguinte). Respeita o tempo de tela.
55. **Painel salvo como app no celular (PWA):** o dono abria pelo ícone e via o painel antigo. Desde a 0.6.3 o `index.html` sai com `painel.js?v=VERSÃO`, e o `painel.js` recarrega a página uma vez quando a TV responde outra versão (também ao voltar para o app).
56. **Vídeo do pai que não toca:** o Stick pode não abrir vídeo HDR/HEVC do iPhone. A TV anota o código do erro em `pai/ID.erro` (apaga quando toca) e segue para o pote; `/api/tudo` manda `paiErro` e o painel explica: iPhone → Ajustes → Câmera → Formatos → "Mais compatível" e desligar "Vídeo HDR".
57. **Início no formato dos streamings grandes (0.7.0, pedido do dono: "engenharia reversa da Netflix, hoje fica confuso").** Copia a *estrutura e a navegação*, nunca marca, logo, cor, som ou tela (regra do visual). Arte do item em foco de ponta a ponta no alto à direita, sumindo no fundo; nome, tipo (SÉRIE), duração/episódios e, só no topo, Assistir/♥ encostados nas fileiras. Fileiras empilhadas: a atual inteira e a de baixo aparecendo cortada (mostra que tem mais). A capa em foco fica no primeiro lugar e a fileira anda, menos perto do fim (nunca sobra buraco). As fileiras vão até a borda e passam atrás do menu. **Menu lateral** (← na primeira capa): ícones discretos; aberto, escurece a tela e mostra os nomes: perfil (se houver mais de um), Início, Séries, Filmes, Favoritos (só os que têm algo, `Repositorio.secoes`). Cada seção abre `TelaGrade`: todos os itens em grade de 4, com a arte do item em foco atrás; ← na primeira coluna volta. Voltar: meio das fileiras → topo → menu → sai do app (decisão 30 atualizada). Substitui a decisão 7 na parte da barra de ícones e da janela do destaque.
58. **YouTube travando em cena rápida (0.7.0):** `sistema/FormatoLeve.kt` injeta, pelo `androidx.webkit` (`addDocumentStartJavaScript`, só em youtube.com/youtube-nocookie.com), um script que diz ao player oficial que só H.264 até 30 quadros é suportado (como a extensão h264ify). O Stick decodifica H.264 no chip; AV1/VP9 e 60 quadros pesam. Não baixa nem mexe no vídeo. WebView sem esse recurso fica como antes. Conferido no Chromium; no Stick, conferir com o dono.
59. **Google Drive (0.7.0):** o dono não quer subir os filmes da família no YouTube (medo de ser marcado como de outra pessoa). Link `drive.google.com/file/d/ID` → arquivo tocado pelo Media3 em `drive.usercontent.google.com/download?id=ID&export=download&confirm=t` (pula o aviso de vírus dos arquivos grandes), capa `drive.google.com/thumbnail?id=ID`. O painel confere antes: arquivo aberto para "qualquer pessoa com o link" e formato que o Stick toca (.mp4/.mov/.mkv/.webm; .avi/.wmv/.mpg recusados com a dica do HandBrake). Link de pasta é recusado com explicação. O link fica só na TV (nunca no repositório). Limite conhecido: o Google pode segurar por um tempo arquivo baixado demais; para uso de casa não deve acontecer. **Conferido no Stick pelo dono (22/12/2026): toca sem travar e com qualidade boa.**
