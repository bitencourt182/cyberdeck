# SSH e terminal

## Uso das classes

`new Ssh(host, porta, usuário, senha, identidade)` vale para uma única conexão. Chame `connect()` fora da thread principal. Só depois de autenticar crie `new TerminalView(activity, ssh)`, na thread principal. `close()` encerra tudo e pode ser chamado mais de uma vez.

Sem identidade conhecida, `connect()` lança `Ssh.UntrustedHost` com a chave encontrada e **não envia a senha**. Após a confirmação da pessoa, o app grava a chave e abre uma conexão nova com verificação estrita. Uma chave diferente da gravada falha antes da autenticação. A preferência é Ed25519, ECDSA P-256 e RSA com SHA-2.

O terminal é o xterm.js 6.0.0 com o complemento fit 0.11.0, em `assets/terminal/`. O WebView só carrega esses arquivos: qualquer outro endereço recebe um erro local. Os dados do servidor entram como bytes, nunca como HTML.

## Testes

Não usam a rede da casa, senhas nem um sshd instalado:

```sh
python3 tools/bootstrap.py
python -m pip install asyncssh==2.25.0 playwright==1.66.1   # num ambiente virtual
for k in ssh-ed25519 ecdsa-sha2-nistp256 ssh-rsa; do CYBERDECK_TEST_KEY=$k python tests/ssh/protocol.py || exit 1; done
python -m playwright install chromium                        # ou defina CHROME_PATH
python tests/ssh/terminal_ui.py
```

`protocol.py` cria um servidor local e exige zero tentativas de senha quando a identidade está errada. Também confere terminal, mudança de tamanho, entrada, saída e encerramento. `terminal_ui.py` abre a página real no Chromium com uma ponte simulada; não substitui o teste no Android.
