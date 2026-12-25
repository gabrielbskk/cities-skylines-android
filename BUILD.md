# Build do launcher — PC / Linux / macOS

Guia passo a passo para compilar o launcher Android do Cities: Skylines (nx2android port) num computador. Este guia é **separado** do relato do S23 (veja [`ANDROID.md`](ANDROID.md)) e segue a mesma linha do tutorial de porta da biblioteca do Switch: você leva os arquivos do jogo, configura o SDK, compila o launcher, empacota os dados e assina o APK.

---

## Pré-requisitos

| Ferramenta | Para quê | Como obter |
|------------|----------|------------|
| Android SDK (platform-tools + build-tools) | aapt2, zipalign, adb | Android Studio → SDK Manager, ou `commandline-tools` |
| `android.jar` (API 29+) | Compilação do Java | Dentro do SDK: `platforms/android-29/android.jar` |
| JDK 8 ou 11 | `javac` | Adoptium, Oracle, ou sistema |
| Python 3 | `build.py`, `pack.py`, `sign.py` | python.org / brew / apt |
| nx2android checkout | `sign.py` precisa de `nxnative/dm/android/apk/apksign.py` | `git clone https://github.com/shirai91/nx2android` |
| Chave de assinatura do port | `sign.py` assina o APK | `~/.config/nx2android/signing-key.json` (não publique) |
| APK base já assinado | `sign.py` nele extrai `libdmhost.so` e assets | `Cities-Fix.apk` (do seu port funcional) |
| Pasta de dados do jogo | `pack.py` cria o ZIP | `CitiesSkylinesNintendoSwitchEdition-data/` (saída do nx2android) |

---

## Variáveis de ambiente

Exporte antes de começar (ajuste os caminhos ao seu sistema):

```sh
# Android SDK
export ANDROID_HOME=$HOME/Library/Android/sdk        # macOS
export ANDROID_HOME=$HOME/Android/Sdk                # Linux
export ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk       # Windows (PowerShell: $env:ANDROID_HOME=...)

export ANDROID_JAR="$ANDROID_HOME/platforms/android-29/android.jar"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"  # ou a versão instalada

# nx2android (para sign.py)
export NX2ANDROID=$HOME/nx2android-src
export NX_SIGNING_KEY=$HOME/.config/nx2android/signing-key.json

# APK base do port (já assinado com a chave fixa)
export CITIES_HOST=$HOME/Cities-Fix.apk

# Pasta de dados completa do jogo (saída do nx2android)
export CITIES_DATA=$HOME/CitiesSkylinesNintendoSwitchEdition-data
```

Adicione estas linhas ao seu `~/.bashrc`, `~/.zshrc` ou equivalente para persistir.

---

## Passo 1 — Compilar o launcher (shell.apk + classes.dex)

Na pasta `launcher/` do repositório:

```sh
cd launcher
python3 build.py
```

O que `build.py` faz:
1. Compila o recurso `icon.xml` com `aapt2 compile`
2. Linka o `AndroidManifest.xml` com `aapt2 link` → `shell.apk`
3. Compila `ImportActivity.java` + `Pack.java` com `javac`
4. Transpila classes para DEX com `d8` → `dex/classes.dex`

Saída esperada: `launcher/shell.apk`, `launcher/dex/classes.dex`, `launcher/index.tsv`.

---

## Passo 2 — Empacotar os dados do jogo (ZIP)

O `pack.py` lê a pasta completa de dados do nx2android e produz `CitiesSkylines-data.zip` com um índice SHA-256 (`index.tsv`) embaralhado no APK na hora da assinatura.

```sh
python3 pack.py
```

Saída: `CitiesSkylines-data.zip` (~2.3 GB) na raiz do repositório.

> O `pack.py` valida que a pasta de dados contém os arquivos esperados (`RomFS/`, `mods/main.patched.bin`, `env.txt`, `nx2a-data.json`, `shaders.dmsv`, `nintendo_ext.ttf`). Defina `CITIES_DATA` se a pasta não estiver no padrão `~/CitiesSkylinesNintendoSwitchEdition-data`.

---

## Passo 3 — Assinar o APK final

O `sign.py` monta o APK final juntando o `shell.apk`, o `libdmhost.so` e assets do APK base, as classes DEX, o `index.tsv` e as licenças de terceiros, e assina com **APK Signature Scheme v2** usando a chave do port.

```sh
python3 sign.py
```

Saída: `CitiesSkylines.apk` (launcher assinado, ~5 MB).

Verifique a assinatura:

```sh
apksigner verify --print-certs CitiesSkylines.apk
```

O CN deve bater com a chave do port (`CN=nx2a probe` no nosso caso).

---

## Passo 4 — Testar localmente (opcional)

Antes de distribuir, valide que o importador aceita o ZIP e rejeita pacotes incompatíveis:

```sh
javac -d /tmp/testclasses launcher/Pack.java launcher/Check.java
java -cp /tmp/testclasses org.nx2a.t0100d8800b87c000.Check CitiesSkylines-data.zip /tmp/teststage
# Esperado: "SHA-256 OK: 4155"
#           "Wrong pack rejected: ..." (com um índice falso)
```

---

## Resumo dos comandos

```sh
export ANDROID_JAR=.../android.jar
export BUILD_TOOLS=.../build-tools/34.0.0
export NX2ANDROID=~/nx2android-src
export NX_SIGNING_KEY=~/.config/nx2android/signing-key.json
export CITIES_HOST=~/Cities-Fix.apk
export CITIES_DATA=~/CitiesSkylinesNintendoSwitchEdition-data

cd launcher
python3 build.py
cd ..
python3 pack.py
python3 sign.py
apksigner verify --print-certs CitiesSkylines.apk
```

Resultado final (para distribuir):
- `CitiesSkylines.apk` → Releases do GitHub
- `CitiesSkylines-data.zip` → Releases do GitHub (ou entrega separada)

---

## Por plataforma

### Linux
Instale o Android SDK via `commandline-tools` ou Android Studio. O `aapt2`, `d8`, `zipalign` ficam em `build-tools/<versão>/`. Java via `openjdk-11-jdk` ou Adoptium.

### macOS
Instale o Android Studio ou `commandline-tools`. Use `brew install openjdk@11` se necessário. Em Macs Apple Silicon, o SDK funciona normalmente (o launcher roda no dispositivo Android, não no Mac).

### Windows
Instale o Android Studio. Use PowerShell ou Git Bash. As variáveis de ambiente usam `%LOCALAPPDATA%\Android\Sdk`. Os caminhos no `build.py`/`sign.py` usam `pathlib`, funcionando em qualquer plataforma.

---

## Troubleshooting

| Problema | Solução |
|----------|---------|
| `Missing aapt2: set BUILD_TOOLS` | Aponte `BUILD_TOOLS` para a pasta `build-tools/<versão>/` do SDK |
| `bootstrap class path not set` | Aviso do javac com `--release 8`; não afeta o funcionamento |
| `sign.py: No such file apksign.py` | Confirme `NX2ANDROID` apontando para o checkout do nx2android |
| `CITIES_DATA: Set ... to a complete data directory` | Confirme que `CITIES_DATA` aponta para a pasta com `RomFS/`, `mods/`, etc. |
| APK não instala | Confirme que `CITIES_HOST` aponta para um APK já assinado com a mesma chave |

---

## Próximo: instalar no dispositivo

Veja [`ANDROID.md`](ANDROID.md) para instruções de instalação e uso no Android (incluindo o fluxo do S23 com APK e ZIP separados).
