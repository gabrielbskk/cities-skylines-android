# Android / S23 — instruções específicas

Guia de instalação e uso do launcher no Android, com foco no fluxo que já validamos no Samsung S23. Para compilação do launcher no PC, veja [`BUILD.md`](BUILD.md).

---

## Modelo separado (APK + ZIP)

Como no S23, o jogo vem em duas partes entregues separadamente:

| Arquivo | Tamanho | Onde fica |
|---------|---------|-----------|
| `CitiesSkylines.apk` | ~5 MB | Launcher + importador |
| `CitiesSkylines-data.zip` | ~2.3 GB | Dados do jogo (RomFS, mods, shaders, fontes) |

---

## Instalação no dispositivo

1. **Instale o APK**
   ```sh
   adb install CitiesSkylines.apk
   # ou, com root:
   su -c "pm install -r CitiesSkylines.apk"
   ```

2. **Conceda permissões de armazenamento**
   O app precisa de `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` para ler o ZIP e gravar os dados.

3. **Abra o app**
   O launcher mostra "Checking game data…" e, como não há dados ainda, pede para selecionar o ZIP.

4. **Selecione o ZIP de dados**
   Use o seletor de arquivos do Android e escolha o `CitiesSkylines-data.zip`. O importador extrai e verifica cada arquivo contra o índice SHA-256.

5. **Inicie o jogo**
   Após a verificação, toque em **Start game**. O jogo nativo (`NativeActivity` com `libdmhost.so`) é iniciado.

---

## Configurações válidas no S23

| Ajuste | Valor | Como |
|--------|-------|------|
| Tela cheia (stretch) | `display=2` | Gravado em `settings.txt` pelo importador |
| Idioma | Inglês (padrão) | `env.txt` com `DM_LANG=en-US` |
| Orientação | Paisagem (sensor) | `screenOrientation="sensorLandscape"` no manifest |
| Min SDK | API 29 (Android 10) | `uses-sdk minSdkVersion="29"` |

---

## Atualização sem desinstalar

O APK usa o mesmo `package` (`org.nx2a.t0100d8800b87c000`) e a mesma chave de assinatura do port. Atualize com:

```sh
adb install -r CitiesSkylines.apk
```

Dados e saves já importados são mantidos. Novas instalações usam inglês e tela cheia.

---

## Suporte a update + DLC

O pipeline do **nx2android** suporta porta de **base game + update + DLC**. Esta build específica do Cities é apenas o jogo base (`dlc: []` em `nx2a-data.json`). Se você portar uma versão com update/DLC, gere um novo `index.tsv` com `pack.py` e um novo ZIP — o importador verifica automaticamente contra o novo índice.

---

## Local dos dados no dispositivo

```
/sdcard/Android/data/org.nx2a.t0100d8800b87c000/files/
├── RomFS/
├── mods/
├── shaders.dmsv
├── nintendo_ext.ttf
├── env.txt
├── nx2a-data.json
└── settings.txt   (criado pelo importador: display=2)
```

Saves ficam em `.../files/saves/`. Desinstalar o app pode apagá-los — faça backup antes.

---

## Aviso legal

Launcher e empacotador de terceiros. Não afiliado à Colossal Order, Paradox, Nintendo ou nx2android. Dump seus próprios arquivos de jogo e chaves a partir do seu próprio Switch.
