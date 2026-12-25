# Suporte a update + DLC — Cities: Skylines (nx2android)

## Conclusão

**O pipeline do nx2android suporta porta de base game + update + DLC.** Na aba **Port** do nx2android, seleciona a pasta com os arquivos NSP/XCI/NSZ/XCZ (base game, atualização e DLCs) e clica em **Port**. O sistema de perfis do jogo suporta múltiplas versões e builds.

## Esta build do Cities

O ficheiro `nx2a-data.json` do pacote de dados atual mostra:

```json
{
  "title_id": "0100D8800B87C000",
  "name": "Cities: Skylines - Nintendo Switch Edition",
  "package": "org.nx2a.t0100d8800b87c000",
  "version": "v1",
  "display": "1.0.3",
  "language": "en-US",
  "dlc": [],
  "sysdata": []
}
```

- `"dlc": []` — nenhum DLC incluído neste pacote de dados
- `"version": "v1"` — versão base do jogo
- `"display": "1.0.3"` — versão de exibição (game v1.0.3)

**Portanto: esta build específica é apenas o jogo base.** Não há DLCs nem atualizações incluídas.

## Como portar uma versão com update/DLC

1. No nx2android, na aba **Port**, selecione a pasta contendo:
   - O NSP/XCI do jogo base
   - O NSP/XCI da atualização (update)
   - Os NSP/XCI dos DLCs (se houver)
2. Clique em **Port**. O porteiro gera uma nova pasta de dados com o conteúdo combinado.
3. Gere um novo índice com `pack.py`:
   ```sh
   python3 pack.py
   ```
   Isso produz um novo `CitiesSkylines-data.zip` e um novo `index.tsv`.
4. Reassine o APK com `sign.py` (o `index.tsv` é embaralhado no APK na assinatura).
5. Distribua o novo APK + ZIP. O importador verifica cada arquivo contra o novo índice SHA-256.

## Referências no nx2android

- `README.md` linha 90: "choose the folder with the game's NSP, XCI, NSZ or XCZ files (base game, update, DLC) and click **Port**"
- `nxnative/dm/games/README.md`: `build <ver> <display version> <module>=<build ID>…` — uma linha por versão do jogo (base, update)
- `nxnative/dm/games/README.md`: `shader_versions` — versões cuja união são as tabelas de shaders

## Observação sobre o S23

No Samsung S23, testamos a instalação limpa com o ZIP de dados do jogo base. A importação de update/DLC ainda não foi testada neste dispositivo, mas o mecanismo do importador (índice SHA-256 + extração seletiva) é genérico e funciona com qualquer conjunto de dados gerado pelo `pack.py`.
