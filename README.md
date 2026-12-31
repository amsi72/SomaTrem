<p align="center">
  <img src="assets/icon.png" width="120" alt="SomaTrem Logo" />
</p>

# SomaTrem

**SomaTrem** é um aplicativo Android **offline-first, gratuito, sem anúncios e sem telemetria** para controle de pontuação do jogo **Mexican Train (Dominó Mexicano)**.

Desenvolvido por **Amsi72** (`© 2026 Amsi72.`) • Compatível com Android **8.0 (API 26)** até **Android 15 (API 35)** em celulares e tablets (retrato e paisagem).

---

## Recursos

- **Cartela Clássica Completa:** rodadas do **Duplo 12 ao Duplo 0** com ícones vetoriais (`Canvas`), `Sub Total` (12..7) e `Game Total` automáticos.
- **2 a 12 Jogadores:** 8 por padrão, adição/remoção dinâmica, nome editável e **cor do trem** (12 cores típicas + seletor RGB livre).
- **Destaque do Líder e Rodada Atual:** menor pontuação destacada automaticamente.
- **Pontuação Manual + Câmera:** digitação rápida, atalho `0 (Bateu!)`, somas rápidas e captura via **CameraX** com revisão e ajuste (`+1`/`-1`).
- **Manual Rápido 100% Offline:** botão sempre visível no topo com abas `Início`, `Compra`, `Travamentos` e `Fim`.
- **Persistência Automática (Room):** salvamento imediato, histórico de partidas e pódio ao finalizar a rodada `0`.
- **3 Temas de Alto Contraste:** Cartela Clássica (Claro), Escuro e AMOLED.

---

## Configuração de Assinatura Persistente no GitHub Actions

Para que futuras atualizações instalem por cima da versão anterior sem desinstalar, cadastre uma única keystore persistente:

### 1. Gerar a Keystore (localmente)
```bash
keytool -genkeypair -v \
  -keystore somatrem-release.keystore \
  -alias somatrem \
  -keyalg RSA -keysize 2048 -validity 10000
```

### 2. Codificar em Base64
```bash
# Linux / macOS
base64 -w 0 somatrem-release.keystore > keystore.base64.txt
# (no macOS: base64 -i somatrem-release.keystore | tr -d '\n' > keystore.base64.txt)
```

### 3. Cadastrar os 4 Secrets no GitHub
Acesse **Settings → Secrets and variables → Actions → New repository secret** e crie:
- `KEYSTORE_BASE64`: conteúdo do arquivo `keystore.base64.txt` (sem quebras de linha).
- `KEYSTORE_PASSWORD`: senha da keystore.
- `KEY_ALIAS`: alias usado (`somatrem`).
- `KEY_PASSWORD`: senha da chave.

> **Importante:** nunca faça commit do arquivo `.keystore` no repositório (ele já está listado no `.gitignore`).

---

## Como Publicar um Release Público

O workflow `.github/workflows/release.yml` compila, testa, assina e publica o APK automaticamente quando uma **tag numérica limpa** (sem prefixo `v`) é enviada:

```bash
git add .
git commit -m "Release 1.0"
git tag 1.0
git push origin main --tags
```

O APK `SomaTrem-1.0.apk` será publicado em `https://github.com/amsi72/SomaTrem/releases`.

Para compilar localmente sem secrets (build de debug/release sem assinatura de produção):
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

---

## Calibrando ou Substituindo o `DominoTileScanner`

O scanner de pedras é desacoplado pela interface:
`app/src/main/java/com/somatrem/app/scanner/DominoTileScanner.kt`

A implementação padrão `LocalPipDominoScanner` funciona 100% offline usando análise de luminância e contagem de componentes conexos circulares (melhor resultado com pedras claras sobre superfície escura e iluminação uniforme).

Para substituir por **OpenCV**, **ML Kit**, **TFLite** ou API opcional:
1. Crie uma classe implementando `DominoTileScanner`:
   ```kotlin
   class MeuScannerCustomizado : DominoTileScanner {
       override suspend fun scan(bitmap: Bitmap): DominoScanResult { ... }
   }
   ```
2. Troque a instância em `SomaTremApp.kt` (`AppContainer.dominoTileScanner`).
