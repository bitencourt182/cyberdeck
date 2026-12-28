# Preparar a máquina Linux

O terminal SSH funciona com qualquer Linux que aceite login por senha. Este guia é para o **desktop remoto**.

Para uma máquina virtual com Omarchy, veja [Omarchy com Hyprland](#omarchy-com-hyprland). Os outros dois caminhos são para um container LXC sem placa de vídeo e sem tela: **Debian 13 com XFCE**, num comando só, ou **Arch Linux com i3**, passo a passo. Em outra distribuição, use os scripts como referência.

## O que a máquina precisa ter

**Só para o terminal SSH:** servidor SSH ativo, com login por senha liberado para o seu usuário (`PasswordAuthentication yes`), e a porta dele acessível pelo celular. O `tmux` é opcional, para retomar o trabalho depois de uma queda.

**Para o desktop remoto**, além do SSH acima:

| Precisa de | Detalhe | No Debian, o script resolve? |
|---|---|---|
| Sistema | Debian 13 amd64 com systemd, ou Arch Linux | Não: crie a máquina antes |
| Recursos | 4 núcleos e 4 GB de RAM é a configuração testada. O vídeo é codificado pelo processador | Não |
| Internet | Para baixar os pacotes e o Sunshine na instalação | Não |
| Rede | Celular e máquina na mesma LAN ou VPN, com as [portas](#portas) liberadas no firewall | Não |
| Usuário comum com senha | Dono do desktop. O favorito do app usa **este** usuário, não o root | Cria o usuário; a senha é com você (`passwd`) |
| Tela virtual | Xvfb em `:1`, de 2160×2160, com `xauth`, `xrandr`, `xdpyinfo` e `xprop` | Sim |
| Ambiente gráfico em X11 | XFCE no Debian, i3 no Arch. O Omarchy é a exceção: usa Hyprland, em Wayland | Sim |
| Sunshine | Versão testada: 2026.914.233613, com captura X11 e H.264 por software | Sim |
| Python 3 | Usado pelo `cyberdeck-pair` e para iniciar a tela | Sim |
| Auxiliares | `cyberdeck-pair`, `cyberdeck-resolution` e `cyberdeck-abnt2` em `~/.local/bin` do usuário, executáveis. O app procura o primeiro exatamente ali | Sim |
| Credencial do Sunshine | Criada por `cyberdeck-pair --init`; sem ela o pareamento falha | Sim |
| Som | PulseAudio (ou `pipewire-pulse`, no Arch) com a saída virtual `cyberdeck` como padrão | Sim |
| Teclado e idioma | `setxkbmap`, `xmodmap` e um idioma UTF-8, como `pt_BR.UTF-8` | Sim |

No Arch, cada item é instalado à mão, seguindo as seções **Antes de começar** e **Instalação**.

**Não precisa** de placa de vídeo, monitor, `/dev/uinput` nem container privilegiado. Os testes foram feitos em container LXC, não em máquina virtual completa. Nesse caso, confira se o usuário do desktop não tem acesso a `/dev/uinput`: com ele, o Sunshine pode criar teclado e mouse que a tela virtual não enxerga.

Depois de instalar, use [Conferir se está tudo certo](#conferir-se-está-tudo-certo).

## Debian 13 com XFCE

Num container novo (testado no Proxmox: sem privilégios, `nesting=1`, 4 núcleos, 4 GB de RAM), como root, na pasta do projeto:

```sh
CYBERDECK_USER=maria bash tools/guest/setup-debian.sh
passwd maria
```

O script cria o usuário, instala XFCE, Firefox, som e Sunshine, cria a credencial do painel e só então abre o streaming para a rede. Depois é só criar o favorito no app. Pode ser repetido: fecha os programas abertos no desktop, mas mantém os pareamentos. Mudanças feitas à mão em `sunshine.conf` e em `cyberdeck-desktop` são refeitas.

As seções **Conferir se está tudo certo**, **Portas**, **Teclado ABNT2** e **Manutenção** valem para os dois caminhos; **Antes de começar** e **Instalação** são só do Arch.

## Omarchy com Hyprland

Numa **máquina virtual** com Omarchy 4 (testado no Proxmox: vídeo `virtio`, 6 núcleos, 6 GB de RAM, sem GPU), com a sessão gráfica aberta, como root, na pasta do projeto:

```sh
CYBERDECK_USER=maria bash tools/guest/setup-omarchy.sh
```

O app mostra o próprio Hyprland. O script instala o Sunshine, cria a credencial, a saída de som e o mapa de teclado, libera as portas no `ufw` e desliga o bloqueio automático de tela. Pode ser repetido.

- Aqui não há Xvfb nem `cyberdeck-abnt2`: o Sunshine **precisa** de `/dev/uinput`, e o mapa em `~/.config/cyberdeck-stream/teclado.xkb` vale só para o teclado dele.
- O Sunshine é um serviço do usuário: `systemctl --user status cyberdeck-sunshine`. As demais seções deste guia descrevem os caminhos com X11.
- O Omarchy criptografa o disco e pede a senha ao ligar. Para religar sem ninguém por perto, use **Setup > Security > Passwordless Login**; quem tiver acesso ao disco da máquina virtual passa a poder lê-lo.

## Como funciona

| Peça | Função |
|---|---|
| `cyberdeck-desktop.service` | Tela virtual (Xvfb, `:1`) de até 2160×2160 com o ambiente gráfico |
| `cyberdeck-sunshine.service` | Sunshine: captura a tela, codifica em H.264 pelo processador e recebe teclado e mouse |
| `cyberdeck-resolution` | Muda o tamanho da tela; o Sunshine o executa a cada conexão |
| `cyberdeck-abnt2` | Prepara o layout brasileiro |
| `cyberdeck-pair` | Aprova o pareamento que o app pede por SSH |
| saída de som `cyberdeck` | Placa de som virtual do PulseAudio |

Não é preciso GPU, `/dev/uinput` nem container privilegiado: sem uinput, o Sunshine usa XTest, que é o que funciona com o Xvfb.

## Antes de começar

Ajuste nos scripts de `tools/guest/`:
- o usuário, que aparece como `usuario` no repositório público;
- o nome da máquina: `setup-stream.sh` e `setup-audio.sh` só rodam se o hostname for `archlinux`.

Pacotes usados: `python`, `xorg-xauth`, `xorg-xdpyinfo`, `xorg-xprop`, `xorg-xrandr`, `xorg-setxkbmap`, `xorg-xmodmap`, `dbus` e um ambiente gráfico (`i3-wm` por padrão).

Em `~/.local/opt/sunshine-ct129/` devem existir:
- `squashfs-root/`: o AppImage oficial do [Sunshine](https://github.com/LizardByte/Sunshine/releases), conferido pelo SHA-256 e extraído com `--appimage-extract`. Versão testada: 2026.914.233613;
- `xvfb/usr/bin/Xvfb`: o Xvfb extraído do pacote `xorg-server-xvfb`, ou um link para o Xvfb do sistema.

## Instalação

**1. Auxiliares**, como o usuário do desktop, na pasta do projeto:

```sh
install -Dm755 tools/guest/cyberdeck-resolution ~/.local/bin/cyberdeck-resolution
install -Dm755 tools/guest/cyberdeck-pair       ~/.local/bin/cyberdeck-pair
install -Dm755 tools/guest-abnt2.sh              ~/.local/bin/cyberdeck-abnt2
```

**2. Desktop e Sunshine**, como root:

```sh
bash tools/guest/setup-stream.sh
systemctl enable cyberdeck-desktop cyberdeck-sunshine
```

O Sunshine começa atendendo só dentro da própria máquina.

**3. Credencial do painel**, como o usuário do desktop:

```sh
~/.local/bin/cyberdeck-pair --init
```

Ela é aleatória e fica só na máquina, em `~/.config/cyberdeck-stream/admin.json`.

**4. Abrir para a rede**, só depois do passo 3. Em `~/.config/cyberdeck-stream/sunshine.conf`, troque `bind_address = 127.0.0.1` por `bind_address = 0.0.0.0` e, como root, rode `systemctl restart cyberdeck-sunshine`. O painel administrativo continua restrito à própria máquina.

**5. Som**, como root, sem ninguém conectado:

```sh
bash tools/guest/setup-audio.sh
```

Feche e abra de novo os programas que já estavam rodando, como o navegador.

## Conferir se está tudo certo

Entre por SSH **com o usuário do favorito** (não por `su`) e rode:

| Comando | Resultado esperado |
|---|---|
| `systemctl is-active cyberdeck-desktop cyberdeck-sunshine` | `active` duas vezes |
| `ls -l ~/.local/bin/cyberdeck-{pair,resolution,abnt2}` | Os três arquivos, com permissão de execução (`x`) |
| `ls -l ~/.config/cyberdeck-stream/admin.json` | O arquivo existe |
| `ss -Hltn \| grep -E '47984\|47989'` | As duas portas em `0.0.0.0`. Se aparecer `127.0.0.1`, o Sunshine ainda não foi aberto para a rede |
| `DISPLAY=:1 xrandr \| head -1` | `current` com `1080 x 1080` antes da primeira conexão; depois, o tamanho muda conforme o celular |
| `DISPLAY=:1 xmodmap -pke \| grep 'keycode 191 '` | Uma linha com `ccedilla` |
| `pactl get-default-sink` | `cyberdeck` |
| `locale \| grep LANG=` | Um idioma terminado em `UTF-8` |

Se tudo bater e o app não conectar, o problema costuma estar na VPN ou no firewall: confira as [portas](#portas).

## Migrar uma instalação antiga

Para uma máquina montada quando o projeto se chamava PocketLink. Ajuste o usuário no script, como nos outros, e rode como root, na pasta do projeto:

```sh
bash tools/guest/migrate-from-pocketlink.sh
```

**Isso fecha todos os programas abertos no desktop.** A credencial do Sunshine e os aparelhos pareados são mantidos, e uma cópia dos arquivos antigos fica em `/root/pocketlink-backup`. O app até a v0.31 não consegue mais fazer um pareamento novo depois disso, então migre junto com a troca do app.

## Portas

O celular precisa alcançar estas portas pela LAN ou VPN. **Não as redirecione no roteador.**

| Uso | Portas |
|---|---|
| SSH | TCP 22 |
| Streaming | TCP 47984, 47989 e 48010; UDP 47998 a 48000 |

## Trocar o ambiente gráfico

`setup-stream.sh` usa o i3. Para outro, instale-o e mude a última linha de `~/.local/bin/cyberdeck-desktop`:

```sh
dbus-run-session -- i3                       # padrão
dbus-run-session -- /usr/bin/mate-session    # MATE
```

Depois rode `systemctl restart cyberdeck-desktop`. **Isso fecha todos os programas abertos no desktop.**

## Teclado ABNT2

Sem uinput, o Sunshine não alcança as teclas Ç, til e circunflexo. O `cyberdeck-abnt2` cria atalhos internos (F13 a F18) para elas e precisa rodar **antes** do Sunshine; o serviço do desktop já faz isso. Se o ambiente gráfico trocar o layout depois, os acentos param: deixe o layout dele em português do Brasil e reinicie o Sunshine.

Os programas também precisam de um idioma UTF-8, como `pt_BR.UTF-8`.

## Manutenção

```sh
systemctl status cyberdeck-desktop cyberdeck-sunshine
journalctl -u cyberdeck-sunshine -n 50
```

| Ação | O que acontece |
|---|---|
| `systemctl restart cyberdeck-sunshine` | Derruba o streaming; os programas ficam abertos |
| `systemctl restart cyberdeck-desktop` | **Fecha tudo** e reinicia os dois serviços |

**Vídeo com um único quadro e `Could not get image reply` no log:** o tamanho anunciado pela tela virtual não bate com o real. Rode `cyberdeck-resolution 1080` dentro da sessão gráfica e reinicie o Sunshine.

**Celular novo:** só pareie de novo pelo app. Para remover um antigo, use a lista de clientes no painel do Sunshine.
