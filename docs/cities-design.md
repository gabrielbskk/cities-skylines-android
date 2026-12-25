# Design — inspiração visual do Cities: Skylines

## Paleta de cores

Extraída do ícone do launcher (`launcher/icon.xml`) e da interface do jogo:

| Cor | Hex | Uso |
|-----|-----|-----|
| Azul profundo | `#092E46` | Fundo do launcher, painéis, texto secundário |
| Ciano / turquesa | `#4AD9C4` | Destaques, ícones, barras de progresso |
| Laranja | `#FFB54C` | Acentos, botões de ação, elementos de UI |
| Branco | `#FFFFFF` | Texto principal, traços, contraste |

## Ícone do launcher

Vetorial (`launcher/icon.xml`, 108×108 dp), inspirado na identidade visual do Cities: Skylines:
- Fundo azul profundo
- Blocos ciano lembrando zoneamento de cidade
- Linha branca traçada como estrada
- Círculo laranja como sol/localização

## Tela de importação

- Fundo: azul profundo (`#092E46`)
- Título: branco, 28 sp, centralizado
- Barra de progresso: estilo nativo do Android, ciano ao preencher
- Botão: texto branco, fundo ciano/laranja
- Orientação: paisagem (sensor)
- Tela cheia: `Theme.Material.NoActionBar.Fullscreen`

## Por que este design

O usuário pediu uma "cara nova, única e inspirada no próprio cities". O launcher mantém a identidade visual do jogo para que, ao abrir o app, o jogador já reconheça a marca Cities antes mesmo de iniciar o jogo nativo.

## Arquivos relacionados

- `launcher/icon.xml` — ícone vetorial
- `launcher/AndroidManifest.xml` — tema fullscreen, orientação paisagem
- `launcher/ImportActivity.java` — cores e layout da tela de importação
- `README.md` — página principal com as cores da marca (badges)
