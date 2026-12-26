# Cyberdeck / Android

Antes chamado PocketLink. O pacote Android (`app.pocket`), os scripts e os serviços da VM mantêm o nome antigo para que as atualizações preservem os dados.
Cliente pessoal de terminal SSH e desktop por streaming para usar uma VM Linux pelo celular. Não instala serviços na VM e não administra o Proxmox. Interface em português.

## Primeiro acesso
1. Na VM, tenha SSH ativo e uma conta Linux comum autorizada a entrar por senha. Esta versão não importa chaves privadas. Se a sua VM só aceita chaves, não habilite senhas só para testar este APK; use uma conta e VM de teste ou aguarde suporte a chaves.
2. Não há campo para impressão digital. No primeiro acesso a um favorito novo, confira o endereço e escolha **Confiar e conectar** em uma rede confiável. A senha só é enviada depois que o app reconecta e verifica a mesma chave. Se a identidade mudar, o app bloqueia: confirme a mudança por um caminho confiável antes de recriar o favorito.
3. Ative o NetBird no Android (ou use seu Wi-Fi com rota para a VM). No app, informe o IP/nome da **VM**, porta SSH, usuário e senha. Não use o IP do host Proxmox a menos que ele seja realmente o destino desejado.
4. **Terminal:** toque em Abrir terminal SSH. Para retomar seu trabalho após uma desconexão, use `tmux new -A -s viagem` na VM, se tiver tmux instalado.

5. **Desktop · Streaming (beta):** mostra a tela da VM pelo Sunshine (resolução quadrada à escolha, 30 fps, H.264, som estéreo), com touchpad, três botões, teclado ABNT2 e Super. Na primeira vez o app pareia sozinho pelo SSH, usando `~/.local/bin/pocketlink-pair` na VM; depois conecta direto, sem SSH. Exige Android arm64 e acesso direto (NetBird ou LAN) às portas TCP 47984, 47989 e 48010 e UDP 47998 a 48000. A tela fecha ao sair do app; o que estava aberto na VM continua. Se a identidade do servidor mudar, o app bloqueia: confira a VM antes de usar **Esquecer pareamento do streaming**.
   Para Ç, til e circunflexo, rode `tools/guest-abnt2.sh` na sessão gráfica da VM antes de iniciar o Sunshine.

Os favoritos e as senhas SSH das versões anteriores são mantidos.

O streaming incorpora moonlight-common-c (GPL-3.0), ENet, nanors e OpenSSL; as licenças estão no APK em `assets/licenses/streaming`. Distribuir o APK exige oferecer o código-fonte correspondente.

## Código-fonte e licença
Este é o código correspondente ao APK de mesma versão em https://github.com/bitencourt182/pocketlink-releases. O app incorpora moonlight-common-c e é distribuído sob a GPL-3.0 (veja `LICENSE`).

Para compilar: copie `tools/moonlight/` para `~/.cache/pocketlink/native-moonlight/`, rode `build-stage.sh` lá (ele baixa as revisões fixadas em `PINS.txt`) e depois `./build.sh`. Detalhes em `tools/BUILD.md`.
