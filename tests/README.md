# Testes

| Comando | O que verifica | Precisa de |
|---|---|---|
| `tests/run.sh` | Lógica em Java e regras do projeto; `tests/run.sh SkinCheck` roda só um | JDK do cache |
| `tests/ui/render.sh` | Telas, gestos, digitação e rotação no app real, com imagens | Robolectric (abaixo) |
| `tests/ssh/` | SSH contra um servidor local e a página do terminal | [ssh/README.md](ssh/README.md) |
| `tests/stream/` | Pareamento, vídeo, som e teclado contra um Sunshine | [stream/README.md](stream/README.md) |

Antes de lançar uma versão, rode pelo menos os dois primeiros.

## Telas

`tests/ui/render.sh` usa Robolectric com o tema, as fontes e os recursos do app. As imagens saem em `~/.cache/cyberdeck/ui-render/`. Os arquivos terminam em `.java.txt` para o `build.sh` não os compilar.

O script roda o Maven sem internet: ele espera o Maven 3.9.16 em `ui-render/apache-maven-3.9.16` e as dependências de `tests/ui/pom.xml` já baixadas em `ui-render/m2`. Para preparar, rode uma vez, em `tests/ui`, `mvn -Dmaven.repo.local=$HOME/.cache/cyberdeck/ui-render/m2 dependency:go-offline`; o Robolectric ainda baixa a imagem do Android na primeira execução com internet.

| Arquivo | Cobre |
|---|---|
| `DeckRender` | Teclado em todos os temas, tamanhos de tela e ícone |
| `ResolutionUi` | Tela inicial, favorito, temas, resolução e legibilidade dos botões |
| `SplitUi` | Gestos na tela nos dois modos; no horizontal, digitação, tamanho das teclas e rotação |
| `SpeakerUi` | Abertura e fechamento da saída de som |

## O que os testes não mostram

Nenhum deles roda num celular. Fluidez, som no alto-falante, conforto das teclas, teclado do Android e troca de rede só se confirmam no aparelho.
