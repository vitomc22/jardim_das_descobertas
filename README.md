# Jardim das Descobertas

App educativo infantil (**2 a 5 anos**) em **Kotlin + Jetpack Compose** para Android — gratuito, offline, sem anúncios, com **voz neural feminina em português (`pt-BR-FranciscaNeural` em Ogg/Opus)** e notas musicais sintetizadas via `AudioTrack`.

## O que tem na versão `0.5.0`

**37 mini-jogos** distribuídos em **3 faixas etárias** (`2–3 anos`, `3–4 anos` e `4–5 anos`):

- **Coordenação motora (`motor`):** *Encaixe das formas* (arrastar e soltar com fallback por toque), *Quebra-cabeça* (2×2 / 3×2) e *Caminho pontilhado* (traçado pré-escrita no `Canvas`).
- **Sons e rimas (`fonologia`, sem exigir leitura):** *Sons do jardim* (memória musical estilo Genius), *Qual rima com...?* e *Mesmo som inicial* (com leitura oral das figuras).
- **Emoções (`socioemocional`):** *Como está o rostinho?* (5 expressões em SVG + micro-histórias narradas).
- **Lógica e pensamento computacional visual (`logic`):** *Caminho do coelho* (grid com setas `↑ ↓ ← →`, inspirado no Code.org Curso A), memória, sequências, torres, meias e mais.
- **Formas e espaço (`space`):** inclui *Cor e forma juntas* (classificação dupla), cores, sombras, tamanhos e posições.
- **Números (`math`):** contagem concreta **até 10** (somas, subtrações, escada e casinha dos dez).
- **Letras e histórias (`language`):** escuta e compreensão em 2–5 anos; jogos de letras restritos a **4–5 anos**.
- **Animações táteis em todos os jogos:** resposta de toque/seleção em botões e cartões, shake + flash coral em escolhas erradas, mola + selo `★` + explosão de partículas em acertos, flip 3D na memória, halo no dedo no traçado e pulinho do coelho no grid.
- **Cartão "Brincar fora da tela" (Pais):** ao final de sessões curtas, sugere uma brincadeira `offline_casa` ou leitura/PDF gratuito da mesma faixa etária, lendo `app/src/main/assets/catalogo-2-a-5-anos.json`.

## Histórico e Backup

Antes da limpeza para manter apenas a versão Kotlin/Compose, o repositório comparou 6 implementações do mesmo app (WebView, Rust/egui, Qt 6/QML, Flutter/Skia, React Native e Kotlin/Compose) em um tablet Android 15 modesto (RK3562, Mali-G52, 3 GB RAM). Todo o experimento e dados de benchmark estão preservados na tag git **`archive-6-versoes`**:

```bash
git show archive-6-versoes:RELATORIO-6-VERSOES.md
git checkout archive-6-versoes   # apenas se quiser inspecionar as versões antigas
```

## Estrutura do Projeto

- `app/src/main/java/org/jardim/descobertas/kt/MainActivity.kt` — UI principal, navegação, TTS pt-BR, cartão *Brincar fora da tela* e persistência local.
- `app/src/main/java/org/jardim/descobertas/kt/Curriculum.kt` — definição dos 37 mini-jogos (2–5 anos), RNG determinístico e geradores.
- `app/src/main/java/org/jardim/descobertas/kt/InteractiveGames.kt` — tabuleiros interativos (`DragFitBoard`, `PuzzleBoard`, `TraceBoard`, `ArrowsBoard`, `MusicBoard`).
- `app/src/main/java/org/jardim/descobertas/kt/Art.kt` — ilustrações vetoriais SVG e rostos emocionais rasterizados via AndroidSVG.
- `app/src/main/java/org/jardim/descobertas/kt/VoicePlayer.kt` — reprodução offline de clipes Ogg/Opus (`app/src/main/assets/voice/`) com fallback automático para a melhor voz local do Android TTS.
- `app/src/main/java/org/jardim/descobertas/kt/Animations.kt` — helpers de animação GPU (`rememberPressScale`, `rememberShake`, `rememberPopScale`, `CelebrationBurst`).
- `scripts/generate_voice.py` — gerador reprodutível dos clipes de voz em Ogg/Opus usando `edge-tts` (`pt-BR-FranciscaNeural`) + `ffmpeg`.
- `app/src/main/java/org/jardim/descobertas/kt/TonePlayer.kt` — sintetizador leve de notas pentatônicas via `AudioTrack`.
- `app/src/main/java/org/jardim/descobertas/kt/OfflineCatalog.kt` — leitura offline do catálogo 2–5 anos.
- `app/src/test/java/org/jardim/descobertas/kt/CurriculumTest.kt` — testes unitários cobrindo todos os 37 jogos, travas de idade, matemática ≤ 10 e solubilidade dos labirintos de setas.
- `docs/materiais-2-a-5-anos.md` e `docs/catalogo-2-a-5-anos.json` — dossiê pedagógico e curadoria gratuita (2 a 5 anos).

## Como compilar, testar e instalar

Requer JDK 17 e Android SDK (`local.properties` apontando para `sdk.dir`).

```bash
# Testes unitários (CurriculumTest)
JAVA_HOME=~/.local/jdk/jdk-17.0.21.1+2 ./gradlew testDebugUnitTest

# Build de release (R8 + shrinkResources)
JAVA_HOME=~/.local/jdk/jdk-17.0.21.1+2 ./gradlew assembleRelease

# Instalar no tablet via ADB
adb install -r app/build/outputs/apk/release/app-release.apk
```

O pacote Android instalado é `org.jardim.descobertas.kt`.
