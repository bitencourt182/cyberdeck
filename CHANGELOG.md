# Histórico de versões

Só versões publicadas. Os números que faltam foram versões de teste, incluídas na publicação seguinte.

## Cyberdeck

### v0.38 (28/12/2026)
- Os modos da v0.37 estavam trocados. Deitado, a tela da VM ocupa o celular inteiro; em pé, ela ocupa todo o espaço acima do teclado.
- A trava de rotação do Android volta a valer.

### v0.37 (28/12/2026)
- Em pé, a tela da VM ocupa o celular inteiro, sem teclado. As letras continuam do mesmo tamanho.
- Deitado, a tela fica à esquerda e o teclado inteiro à direita, com as teclas quadradas na ordem do ABNT2.
- Ao virar o celular, a VM muda de resolução: o vídeo pausa por um instante e os programas continuam abertos. A rotação funciona mesmo com a trava do Android ligada.
- **Atualize a máquina:** rode de novo o script de instalação dela em `tools/guest`. Sem isso, a imagem continua quadrada, com faixas pretas.

### v0.36 (28/12/2026)
- Teclado em pé menos apertado: dez teclas por fileira, maiores, e espaço entre as fileiras que também aceita o toque.
- `´` e `~` foram para a fileira do Esc; `'`, `;`, Home e End, para `#+=`.

### v0.35 (28/12/2026)
- Teclado em pé com teclas quadradas: ocupa cerca de metade da altura de antes.

### v0.34 (28/12/2026)
- Teclado em pé na ordem do ABNT2: fileira de números sempre visível, `´` ao lado do P, `~` ao lado do Ç e pontuação depois do M.
- Acentos direto na tecla, que fica acesa até a letra. `#+=` abre os demais símbolos.

### v0.33 (28/12/2026)
- **Não instala por cima da v0.32:** a chave de assinatura mudou. Desinstale a anterior e refaça favoritos, senhas e pareamento.
- Em pé, a própria tela virou o touchpad, como já era deitado. O touchpad separado e os botões de clique saíram, e o teclado ficou maior.
- A roda de rolagem saiu dos dois modos: role com dois dedos na tela. Com ela saiu o clique do meio.
- Máquina virtual com Omarchy (Hyprland): `tools/guest/setup-omarchy.sh`.
- Instalador da máquina Linux para Debian 13 com XFCE: `tools/guest/setup-debian.sh`.

### v0.32 (26/12/2026)
- Código e APKs reunidos em um só repositório, `cyberdeck`.
- Todos os nomes trocados de PocketLink para Cyberdeck: pacote Android (`app.cyberdeck`), cifra, chave de assinatura, scripts e serviços da VM.
- **Instala como outro app:** é preciso refazer favoritos, senhas e pareamento, e migrar a VM com `tools/guest/migrate-from-pocketlink.sh`.

### v0.31 (26/12/2026)
- Modo horizontal: tela quadrada no centro, teclado dividido e a própria tela como touchpad.
- Toque longo para o botão direito e dois dedos para rolar.
- Girar o celular não refaz a conexão.

### v0.30 (26/12/2026)
- Tema All Black.

### v0.29 (26/12/2026)
- Botões com aparência própria para ação principal, navegação e exclusão.
- Títulos em bloco, molduras, réguas e marcas no touchpad.
- Correção: os botões encolhiam depois de fechar a janela de resolução.

### v0.27 (26/12/2026)
- Sete temas: Grafite, Fósforo, Brasa, Campanha, Oitentista, Neon e Tokyo Night.
- Ícone com as iniciais CD.

### v0.22 (26/12/2026)
- O PocketLink passa a se chamar Cyberdeck, com visual novo.
- Roda de rolagem no lugar do botão do meio; um toque nela ainda é o clique do meio.
- Diagnóstico do som da última sessão.

## PocketLink

### v0.19 (26/12/2026)
- Som do desktop no celular.

### v0.18 (26/12/2026)
- Resolução quadrada à escolha em cada favorito, de 480 a 2160.

### v0.17 (26/12/2026)
- Touchpad centralizado e maior; teclado numérico removido.

### v0.16 (26/12/2026)
- Teclado e touchpad na mesma tela, com visual de notebook aberto.

### v0.15 (26/12/2026)
- Desktop por Sunshine e Moonlight, com pareamento automático por SSH.
- VNC e RDP removidos. O desktop passa a exigir arm64.
- Código-fonte publicado sob a GPL-3.0.

### v0.13 (25/12/2026)
- Tela quadrada e teclado contínuo, sem TrackPoint.

### v0.11 (25/12/2026)
- Controles inspirados em notebooks ThinkPad, com três botões acima do touchpad.

### v0.9 (25/12/2026)
- Teclado ABNT2 compacto em camadas e tecla Super.

### v0.8 (25/12/2026)
- Teclado de três fileiras com teclas maiores e resposta tátil.

### v0.7 (25/12/2026)
- Botões esquerdo e direito no touchpad e teclado ABNT2.

### v0.6 (25/12/2026)
- Senhas salvas por favorito, cifradas no Android.

### v0.5 (25/12/2026)
- Ícone novo e botões com o mesmo estilo.

### v0.3 (25/12/2026)
- Não é mais preciso digitar a impressão digital do servidor.

### v0.2 (25/12/2026)
- Tela inicial com favoritos.

### v0.1 (25/12/2026)
- Primeira versão: terminal SSH, favoritos e desktop VNC.
