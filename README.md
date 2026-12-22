# Vagalume

App de vídeo da família para Fire TV Stick. Cara de streaming de verdade, conteúdo escolhido pelos pais, feito para criança pequena que ainda não lê usar sozinha com o controle remoto.

- Roda inteiro na TV: sem nuvem, sem conta, sem anúncio próprio, sem rastreador.
- Os vídeos não ficam no app: são links (YouTube pelo player oficial, ou link direto de arquivo MP4).

> Fase atual: **4 — painel dos pais no celular**.

## Instalar no Fire TV Stick (sem computador)

Só na primeira vez:

1. Na Fire TV, abra a **Loja** (lupa) e instale o app **Downloader** (de AFTVnews). É grátis.
2. Vá em **Configurações → Minha Fire TV → Opções do desenvolvedor → Instalar apps desconhecidos** e ligue para o **Downloader**.
   - Se não aparecer "Opções do desenvolvedor": entre em **Configurações → Minha Fire TV → Sobre**, fique em cima do nome do aparelho e aperte **OK 7 vezes**. Depois volte uma tela.
3. Abra o **Downloader**, no campo de endereço digite o link de instalação e aperte **Go**:

   ```
   is.gd/vagalumetv
   ```

   Esse link curto leva sempre à versão mais nova. Endereço completo, se um dia o curto não funcionar:
   `https://github.com/guilhermeranulfo17/vagalume/releases/latest/download/vagalume.apk`
4. Quando terminar de baixar, escolha **Instalar** e depois **Abrir**. Pode apagar o arquivo baixado quando o Downloader perguntar.

O Vagalume aparece em **Seus apps e canais**. Para deixá-lo na tela inicial: em cima do ícone, aperte o botão de **menu (☰)** → **Mover**.

## Painel dos pais (no celular)

1. Com o Vagalume aberto na TV, aperte o botão **☰ (menu)** do controle. Aparece um QR code.
2. Com o celular **no mesmo Wi-Fi da TV**, aponte a câmera para o QR e abra o link.
3. Na primeira vez, crie um **PIN** (4 a 8 números). O celular fica lembrado por 30 dias.

No painel dá para:

- **Adicionar:** colar o link de um vídeo do **Google Drive** (compartilhado com "Qualquer pessoa com o link"; a TV toca direto do seu Drive), de um vídeo do YouTube (inclusive "não listado"), de uma **playlist inteira** (vira série) ou de um arquivo `.mp4`/`.m3u8` (https). Nome e capa vêm sozinhos, e o nome já vem **arrumado** (sem "episódio completo", "desenho animado", nome do canal, emoji...). Se o nome tiver cara de episódio ("Bluey | Ônibus"), a série e o número já vêm escolhidos. Se for filme (nome com "filme" ou 40 min ou mais), liga "É um filme" e o vídeo vai para a fileira **Filmes** (criada sozinha, com ícone de claquete). Tudo pode ser trocado antes de salvar.
- **Internet Archive (archive.org):** cole o link da página (`archive.org/details/...`). A TV acha os vídeos .mp4: um vídeo vira cadastro normal; vários viram uma série. O painel avisa se a página não diz que é domínio público. Só coloque o que for livre ou seu.
- **Áudio em inglês:** a TV pede ao YouTube o áudio em português. Se o vídeo tiver dublagem em português, ela é a que toca; se o vídeo só tiver inglês, não tem como trocar: procure uma versão dublada. Em arquivo (.mp4/.m3u8) com vários áudios, o português começa sozinho e dá para trocar na pausa.
- **Vídeos:** editar nome, capa, categorias, série e episódio, quem pode ver; esconder sem apagar; apagar. **Arrumar nomes** mostra o que dá para organizar no que já está na TV (nomes, episódio solto que é de uma série, filme fora da fileira Filmes) e só muda o que você deixar marcado.
- **Na TV:** escolher o destaque do topo e a ordem das fileiras (a TV mostra no máximo 5).
- **Tempo:** nome, foto, ligar/desligar cada perfil; limite por dia, horário permitido, quanto tempo foi usado hoje, **+15 / +30 min** e o que cada um assistiu nos últimos 7 dias. Os nomes e fotos ficam só na TV.
- **Mais:** atualizar o app, backup, apagar os vídeos de exemplo, trocar o PIN.

O painel só funciona dentro de casa (mesmo Wi-Fi), com a TV ligada. Não precisa estar com o Vagalume na tela: ele fica ligado por trás e liga sozinho quando a TV liga. Nada fica exposto na internet.

**Endereço para salvar no celular:** `http://vagalume.local:8765`. Ele não muda mesmo se o roteador trocar o número da TV. Se não abrir no seu celular, use o número que aparece embaixo do QR (ex.: `http://192.168.0.12:8765`) e, para ele não mudar, reserve o IP da TV no roteador ("reserva de DHCP" / "IP fixo").

### Esqueci o PIN

Aperte **☰** no controle da TV e leia o QR de novo. No celular, toque em **Esqueci o PIN** e crie outro.
O código do QR (também escrito na tela da TV) prova que você está na frente da TV. Ele vale 15 minutos e uma vez só.
Depois de 5 PINs errados seguidos, o painel espera um pouco antes de deixar tentar de novo.

### Backup e restauração

No painel: **Mais → Backup → Baixar** salva um arquivo `vagalume-backup.json` no celular (vídeos, séries, perfis, fotos e fileiras).
Para restaurar (TV nova ou app reinstalado): **Mais → Backup → Restaurar** e escolha o arquivo. O que está na TV é trocado pelo backup.

## Tempo de tela

- Cada perfil começa com **1 hora por dia** (muda no painel: **Tempo → Limite**). Só conta o tempo com vídeo tocando.
- **Horário permitido** (ex.: 8h às 19h, horário de Brasília) começa desligado; liga no mesmo lugar.
- Faltando **5 minutos**, a TV mostra uma lua no alto e fala "faltam cinco minutinhos".
- Se o tempo acabar no meio de um vídeo e faltar pouco (até 10 min, ajustável), o vídeo termina. Se faltar muito, para.
- Quando acaba, aparece uma tela calma: **"Acabou o tempo de hoje. Amanhã tem mais!"** (ou "Hora de descansar", fora do horário).
- **Dar mais tempo:** pelo celular (Tempo → +15 min, ou o aviso no alto da aba Vídeos) ou **na própria TV**: na tela calma, aperte **☰**, digite o PIN do painel com as setas e escolha +15, +30 ou +1 hora.
- O tempo fica gravado na TV: fechar o app ou desligar a TV não zera o dia. O dia vira à meia-noite de Brasília. Se o relógio da TV atrasar, o dia não volta para trás.
- O painel mostra, por perfil, os minutos de cada dia e o que foi assistido (últimos 7 dias; a TV guarda até 35).
- O app só controla o tempo **dentro do Vagalume**. Para a criança não abrir outros apps, use o controle dos pais da própria Fire TV (Configurações → Preferências → Controle dos pais), que pede o PIN da Amazon.
- O backup leva os limites de cada perfil, mas não o histórico de minutos.

## Hora de brincar

Depois de um tempo seguido de TV, a TV pede uma pausa para brincar. Nunca corta o desenho no meio: espera ele acabar.

1. No celular: **Tempo → Hora de brincar → Ligada**. Escolha **Depois de assistir** (ex.: 30 min) e **Brincar por** (ex.: 15 min).
2. Grave no celular vídeos curtos seus (**até 1 minuto**) e mande pelo painel:
   - **Do começo**: a brincadeira ("Oi, aqui é o papai! Vai buscar 3 coisas vermelhas!"). A TV sorteia um, sem repetir o último.
   - **Do fim** (opcional): "Pode voltar!".
3. Aperte **Testar na TV agora** para ver como fica (o teste dura 1 minuto e o Voltar sai).

Como funciona na TV: toca o seu vídeo, depois aparece um **pote que vai se enchendo de vagalumes** (sem números: ela não lê). Enquanto o pote não enche, a TV fica parada, mesmo fechando e abrindo o app. Quando enche: som alegre, "Pode voltar!" e ela ganha um vagalume para a coleção (aparece na tela e no painel). Para liberar antes: **☰** no controle e o PIN do painel (aí não ganha vagalume).

Ficar sem assistir pelo tempo da pausa (ex.: 15 min) já conta como descanso: o tempo seguido começa de novo.

**Privacidade:** os seus vídeos ficam **só na TV** (até 10, guardados fora do backup). Não vão para a internet, nem para o GitHub, nem para o arquivo de backup. Trocou de TV ou restaurou um backup? Mande os vídeos de novo.

## Atualizar

- **Pelo painel (o normal):** quando tiver versão nova, aparece em **Mais → Atualizar o app da TV**. Toque em **Atualizar** e confirme **Instalar** na TV com o controle.
  Na primeira vez a TV pede uma permissão: **Configurações → Minha Fire TV → Opções do desenvolvedor → Instalar apps desconhecidos → Vagalume: ligado**.
  Antes de instalar, o app confere se o arquivo foi assinado com a mesma chave (nada de versão falsa).
- **Pelo Downloader (reserva):** repita o passo 3 com o mesmo link.

Atualizar não apaga nada: vídeos, perfis e "continuar assistindo" ficam.

## Instalar pelo computador (reserva)

Precisa do [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) (comando `adb`).

1. Na TV: **Configurações → Minha Fire TV → Opções do desenvolvedor → Depuração ADB: ligada**.
2. Descubra o IP da TV em **Configurações → Minha Fire TV → Sobre → Rede**.
3. No computador (mesmo Wi-Fi):

   ```
   adb connect IP-DA-TV:5555
   adb install -r vagalume.apk
   ```

   Na primeira vez a TV pergunta se confia no computador: escolha **OK**.

## Voz e diagnóstico

- **Voz:** ao parar numa capa, a TV fala o nome do vídeo (para quem ainda não lê). Desliga no painel, em **Na TV → Voz**. Se o aparelho não tiver voz em português, fica em silêncio.
- **Se o app quebrar:** ele abre de novo sozinho e anota o erro. No painel, em **Mais → Diagnóstico**, aparece o erro para copiar e mandar a quem cuida do app, junto com memória e espaço livres da TV.

## Como funciona o controle

| Botão | No início | No vídeo |
|---|---|---|
| Setas | andam pelas capas (a capa em foco fica no primeiro lugar e a fileira anda); ← na primeira capa abre o **menu** (Início, Séries, Filmes, Favoritos); ↑ na primeira fileira vai para "Assistir" e o coração | ← volta 10 s, → avança 10 s. **Pausado:** ↓ chega nos botões **Próximo episódio** (série), **Legenda** (YouTube) e **Áudio** (arquivo com mais de um idioma), ←/→ escolhe, OK aciona, ↑ sai |
| OK | abre a capa | pausa / continua |
| ⏯ | abre a capa | pausa / continua |
| Voltar | volta uma tela; no meio das fileiras, sobe para o topo; no topo, abre o menu; com o menu aberto, sai do app | sai do vídeo (guarda onde parou) |
| ☰ (menu) | mostra o QR do painel dos pais | — |

## Para quem mexe no código

- Kotlin + Jetpack Compose, Media3 (ExoPlayer) e `android-youtube-player` (YouTube IFrame oficial numa WebView).
- Catálogo num arquivo JSON no próprio aparelho (`dados/Loja.kt`); progresso e favoritos em SharedPreferences.
- Painel: servidor NanoHTTPD dentro do app (porta 8765), página em `app/src/main/assets/painel/` (HTML/CSS/JS sem bibliotecas).
  Segurança em `painel/Seguranca.kt` e `painel/Painel.kt`; testes em `PainelTest.kt` (inclui "recusa sem PIN").
- Testar o painel no computador: `./gradlew :app:testDebugUnitTest --tests '*PainelDemo*' -PpainelDemo=/tmp/demo` e abra `http://127.0.0.1:8790/#c=` + o código em `/tmp/demo/codigo.txt`. Para parar: crie o arquivo `/tmp/demo/parar`.
- `minSdk 28` (Fire OS 7 / Android 9).
- Testes: `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true` — inclui fotos das telas em `app/build/telas/` e um teste que aperta 400 teclas aleatórias para garantir que o foco nunca some.
- Publicar versão: mude o número no arquivo `VERSAO` (e escreva o que mudou em `NOVIDADES.md`). Ao chegar no `main`, o GitHub Actions gera o `vagalume.apk` assinado e cria a Release `vX.Y.Z`.

### Chave de assinatura (uma vez só)

O APK é assinado com uma chave que **não fica no repositório**. Ela fica em dois *secrets* do GitHub
(**Settings → Secrets and variables → Actions → New repository secret**):

- `VAGALUME_KEYSTORE_BASE64`
- `VAGALUME_KEYSTORE_PASSWORD`

Guarde também uma cópia do arquivo `vagalume.jks` e da senha num lugar seguro (ex.: Google Drive pessoal).
Sem a mesma chave, uma versão nova não instala por cima da antiga.

## Créditos

Ver [CREDITOS.md](CREDITOS.md). Vídeos e imagens de teste: © Blender Foundation | studio.blender.org (Creative Commons Attribution).
