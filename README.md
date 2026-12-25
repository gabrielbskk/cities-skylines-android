# Cities: Skylines — Android Launcher

<div align="center">

![Cities: Skylines](https://img.shields.io/badge/Cities%20Skylines-Android-092E46?style=for-the-badge)
![Android 10+](https://img.shields.io/badge/Android-10%2B-4AD9C4?style=for-the-badge)
![ARM64](https://img.shields.io/badge/Arch-ARM64-FF8C00?style=for-the-badge)
![License: MIT](https://img.shields.io/badge/License-MIT-092E46?style=for-the-badge)

**Experimental launcher and data importer for the [nx2android](https://github.com/shirai91/nx2android) port of**
**Cities: Skylines – Nintendo Switch Edition (title ID `0100D8800B87C000`, game v1.0.3).**

</div>

---

## O que é isto

Este repositório contém apenas o **launcher Android** e o **importador de dados** — a tela que abre ao instalar o APK, baixa/selecciona o pacote de dados do jogo, verifica a integridade (SHA-256 de cada arquivo) e inicia o jogo nativo.

**Não inclui arquivos do jogo, nem chaves de assinatura.** Você precisa trazer:
1. O APK base do port (`Cities-Fix.apk` ou equivalente, já assinado com a chave fixa do port)
2. A pasta de dados completa (`CitiesSkylinesNintendoSwitchEdition-data/`, saída do `nx2android`)
3. A chave de assinatura privada do nx2android (não publique esta chave)

O resultado é um **APK separado** (launcher) e um **ZIP de dados separado** — igual ao modelo que já usamos no Samsung S23.

---

## Design inspirado no Cities

O ícone do app e a paleta de cores remetem à interface do próprio Cities: Skylines — azul profundo (`#092E46`), ciano (`#4AD9C4`) e laranja (`#FFB54C`) — com tela cheia por padrão e orientação paisagem.

---

## Modelo separado (APK + ZIP)

Como fizemos no S23, o jogo vem em duas partes:

| Arquivo | Tamanho | O que é |
|---------|---------|---------|
| `CitiesSkylines.apk` | ~5 MB | Launcher + importador (este repositório) |
| `CitiesSkylines-data.zip` | ~2.3 GB | Dados do jogo (RomFS, mods, shaders, fontes, env) |

Na primeira execução, o launcher pede para selecionar o ZIP. Cada arquivo é verificado contra um índice SHA-256 embaralhado no APK. Após a importação, basta tocar em **Start game**.

---

## Começo rápido (Android / S23)

Requisitos no dispositivo: Android 10+ (API 29), ARM64, armazenamento com ~2.4 GB livres.

1. Instale o `CitiesSkylines.apk` (permissões de armazenamento concedidas).
2. Abra o app — ele avisa que os dados ainda não estão instalados.
3. Selecione o `CitiesSkylines-data.zip`.
4. Aguarde a extração e verificação (~2.3 GB).
5. Toque em **Start game**.

Detalhes específicos do S23 e do Termux: [`ANDROID.md`](ANDROID.md).

---

## Build do launcher (PC / Linux / macOS)

O launcher se compila com as ferramentas padrão do Android SDK (aapt2, javac, d8, apksigner). O guia passo a passo para PC, Linux e macOS está em:

👉 [`BUILD.md`](BUILD.md)

Resumo:
```sh
# 1. Tenha o Android SDK (platform-tools + build-tools) e o ANDROID_JAR apontado
export ANDROID_JAR=/caminho/para/android.jar
export BUILD_TOOLS=/caminho/para/build-tools/3x.x.x

# 2. Na pasta launcher/, gere o shell.apk + classes.dex
python3 build.py

# 3. Empacote os dados do jogo em ZIP (usa a pasta completa do nx2android)
export CITIES_DATA=~/CitiesSkylinesNintendoSwitchEdition-data
python3 pack.py

# 4. Assine o APK final com a chave do port
export NX2ANDROID=~/nx2android-src
export NX_SIGNING_KEY=~/.config/nx2android/signing-key.json
export CITIES_HOST=../Cities-Fix.apk   # APK base já assinado
python3 sign.py

# Resultado: launcher/CitiesSkylines.apk + CitiesSkylines-data.zip
```

---

## Suporte a update + DLC

O pipeline do **nx2android** suporta porta de **base game + update + DLC** — na aba Port, seleciona a pasta com os arquivos NSP/XCI/NSZ/XCZ (base, atualização e DLCs) e clica em **Port**. O sistema de perfis do jogo suporta múltiplas versões/builds.

**Esta build específica do Cities é apenas o jogo base:** o ficheiro `nx2a-data.json` traz `"dlc": []` e `"version": "v1"`. Não há DLCs nem atualizações incluídos neste pacote de dados. Se você portar uma versão com update/DLC, gere um novo `index.tsv` e um novo ZIP com `pack.py` — o importador verifica automaticamente contra o novo índice.

---

## Estrutura do repositório

```
launcher/        Código do Android launcher + importador (Java, Python)
  AndroidManifest.xml
  ImportActivity.java   Tela de importação e iniciação do jogo
  Pack.java             Extração + verificação SHA-256 do ZIP de dados
  Check.java            Teste local do importador
  pack.py               Cria o ZIP de dados com índice SHA-256
  sign.py               Assina o APK final (v2) com a chave do port
  build.py              Compila shell.apk + classes.dex com ferramentas do SDK
  icon.xml              Ícone vetorial inspirado no Cities

BUILD.md              Tutorial de build para PC / Linux / macOS
ANDROID.md            Instruções específicas do S23 / Termux
docs/                 Documentação adicional (design, update/DLC)
LICENSE               MIT
```

---

## Aviso legal

Este projeto é um launcher e empacotador de terceiros. Não é afiliado à Colossal Order, Paradox Interactive, Nintendo ou ao projeto nx2android. Você precisa dumpados os seus próprios arquivos de jogo e chaves a partir do seu próprio Nintendo Switch; nada de jogo ou credenciais está incluído neste repositório.
