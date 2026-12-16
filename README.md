# Vagalume

App de vídeo da família para Fire TV Stick. Cara de streaming de verdade, conteúdo escolhido pelos pais, feito para criança pequena que ainda não lê usar sozinha com o controle remoto.

- Roda inteiro na TV: sem nuvem, sem conta, sem anúncio próprio, sem rastreador.
- Os vídeos não ficam no app: são links (YouTube pelo player oficial, ou link direto de arquivo MP4).

> Fase atual: **3 — app navegável na TV**, com vídeos de teste da Blender Foundation.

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

## Atualizar

Repita o passo 3 com o mesmo link: ele sempre baixa a versão mais nova, e o app é atualizado sem perder nada.
(Na fase 6 o próprio app vai avisar quando tiver versão nova.)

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

## Como funciona o controle

| Botão | No início | No vídeo |
|---|---|---|
| Setas | andam pelas capas; ← na primeira capa vai para a barra de ícones; ↑ no topo vai para "Assistir" | ← volta 10 s, → avança 10 s |
| OK | abre a capa | pausa / continua |
| ⏯ | abre a capa | pausa / continua |
| Voltar | volta uma tela | sai do vídeo (guarda onde parou) |

## Para quem mexe no código

- Kotlin + Jetpack Compose, Media3 (ExoPlayer) e `android-youtube-player` (YouTube IFrame oficial numa WebView).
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
