"""JDK, asyncssh. Uses fresh keys, synthetic creds and loopback listeners only."""
import asyncio, pathlib, tempfile, subprocess
import asyncssh

ROOT = pathlib.Path(__file__).resolve().parents[2]
HERE = pathlib.Path(__file__).resolve().parent

async def main():
    auth, ptys, resizes, dests, commands = [], [], [], [], []
    class Shell(asyncssh.SSHServerSession):
        def connection_made(self, chan): self.c = chan
        def pty_requested(self, term, size, modes):
            ptys.append((term, size[:2])); return True
        def shell_requested(self): return True
        def exec_requested(self, command):
            commands.append(command); return True
        def session_started(self):
            if not commands or self.c.get_command() is None: return
            self.c.write('x' * 200000) # output larger than the channel window must not stall the exit status
            if commands[-1] != 'hang': self.c.exit(7 if commands[-1] == 'exit 7' else 0)
        def terminal_size_changed(self, w, h, pw, ph): resizes.append((w, h))
        def data_received(self, data, dt): self.c.write('answer:' + data)
    class Server(asyncssh.SSHServer):
        def begin_auth(self, user): auth.append(user); return True
        def password_auth_supported(self): return True
        def validate_password(self, user, pw): return user == 'fixture' and pw == 'fixture-only'
        def session_requested(self): return Shell()
        def connection_requested(self, host, port, *src):
            dests.append((host,port)); return (host,port) == ('127.0.0.1', rport)
    async def banner(reader, writer):
        writer.write(b'RFB 003.008\n'); await writer.drain(); writer.close(); await writer.wait_closed()
    import os
    key = asyncssh.generate_private_key(os.environ.get('CYBERDECK_TEST_KEY','ssh-ed25519'))
    src = ROOT/'src/app/cyberdeck/Ssh.java'
    assert src.exists(), 'missing SSH module: cannot enforce pre-authentication pin'
    cache = pathlib.Path(os.environ.get('CYBERDECK_CACHE',pathlib.Path.home()/'.cache/cyberdeck'))
    jar = cache/'jsch-2.28.10.jar'; bc = cache/'bcprov-jdk18on-1.87.jar'
    assert jar.is_file() and bc.is_file(), 'run tools/bootstrap.py first'
    with tempfile.TemporaryDirectory() as classes:
        subprocess.run(['javac','--release','8','-cp',str(jar)+':'+str(bc),'-d',classes,str(src),*[str(ROOT/'src/app/cyberdeck'/n) for n in ('StreamPairing.java','StreamHost.java','StreamIdentity.java','StreamException.java')],str(HERE/'Probe.java')],check=True)
        async with await asyncio.start_server(banner,'127.0.0.1',0) as rfb:
            rport = rfb.sockets[0].getsockname()[1]
            async with asyncssh.listen('127.0.0.1',0,server_factory=Server,server_host_keys=[key],line_editor=False) as server:
                async def run(mode,pin,expected=None):
                    proc = await asyncio.create_subprocess_exec('java','-Djdk.util.jar.enableMultiRelease=false','-cp',classes+':'+str(jar)+':'+str(bc),'app.cyberdeck.Probe',mode,str(server.get_port()),pin,expected or str(rport))
                    try: assert await asyncio.wait_for(proc.wait(), 30) == 0
                    finally:
                        if proc.returncode is None: proc.kill(); await proc.wait()
                await run('discover','',key.get_fingerprint())
                assert not auth, 'unknown server received credentials before confirmation'
                await run('bad', asyncssh.generate_private_key('ecdsa-sha2-nistp256').get_fingerprint())
                assert not auth, 'server received authentication before pin verification'
                await run('good',key.get_fingerprint()); assert auth == ['fixture'], auth
                assert ptys == [('xterm-256color',(81,23))] and (97,31) in resizes, (ptys,resizes)
                assert commands == ['$HOME/.local/bin/cyberdeck-pair 0042 Cyberdeck-Fixture','exit 7','hang'], commands
                assert dests == [('127.0.0.1',rport)], dests
    print('PASS: mismatched pin before auth; password login; PTY, input/output and resize; exec exit status and deadline; SSH forwarding and teardown')

if __name__ == '__main__': asyncio.run(main())
