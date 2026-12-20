# Jardim das Descobertas

App educativo infantil em **Kotlin + Jetpack Compose** para Android (offline, gratuito, sem anúncios, narrado em português via `TextToSpeech`).

## Histórico e Backup

Antes da limpeza para manter apenas a versão Kotlin/Compose, o repositório comparou 6 implementações do mesmo app (WebView, Rust/egui, Qt 6/QML, Flutter/Skia, React Native e Kotlin/Compose) em um tablet Android 15 modesto (RK3562, Mali-G52, 3 GB RAM). A versão Kotlin venceu em memória (**41,8 MB PSS**) e tamanho de APK (**0,94 MB** com R8), abrindo em **1,62 s** com **58,8 fps** e acesso direto às APIs nativas do Android.

Todo o experimento, código das outras versões e dados de benchmark estão preservados na tag git **`archive-6-versoes`**:

```bash
git show archive-6-versoes:RELATORIO-6-VERSOES.md
git checkout archive-6-versoes   # apenas se quiser inspecionar as versões antigas
```

## Estrutura do Projeto

- `app/src/main/java/org/jardim/descobertas/kt/MainActivity.kt` — UI em Jetpack Compose, navegação, TTS pt-BR e persistência local.
- `app/src/main/java/org/jardim/descobertas/kt/Curriculum.kt` — definição dos 32 mini-jogos atuais, RNG determinístico (`mulberry32` + `FNV-1a`) e geração de perguntas.
- `app/src/main/java/org/jardim/descobertas/kt/Art.kt` — ilustrações vetoriais em SVG rasterizadas em `Bitmap` via AndroidSVG.
- `app/src/test/java/org/jardim/descobertas/kt/ParityTest.kt` — teste de paridade **96/96** contra `app/src/test/resources/js_reference.json`.
- `docs/materiais-2-a-5-anos.md` — dossiê pedagógico e curadoria gratuita (2 a 5 anos) com roadmap de novas atividades.
- `docs/catalogo-2-a-5-anos.json` — catálogo estruturado e validado de fontes/atividades gratuitas (2 a 5 anos).

## Como compilar, testar e instalar

Requer JDK 17 e Android SDK (`local.properties` apontando para `sdk.dir`).

```bash
# Testes unitários (paridade 96/96)
JAVA_HOME=~/.local/jdk/jdk-17.0.21.1+2 ./gradlew testDebugUnitTest

# Build de release (R8 + shrinkResources)
JAVA_HOME=~/.local/jdk/jdk-17.0.21.1+2 ./gradlew assembleRelease

# Instalar no tablet via ADB
adb install -r app/build/outputs/apk/release/app-release.apk
```

O pacote Android instalado é `org.jardim.descobertas.kt`.
