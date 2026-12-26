"""Loopback SSH guest for e2e-fixture.sh: password login, runs the requested command in a shell. Prints its key fingerprint."""
import asyncio, os, sys
import asyncssh
async def main():
    key = asyncssh.generate_private_key('ssh-ed25519')
    class Server(asyncssh.SSHServer):
        def begin_auth(self, user): return True
        def password_auth_supported(self): return True
        def validate_password(self, user, pw): return (user, pw) == ('fixture', 'fixture-only')
    async def run(process):
        print('exec', process.command, file=sys.stderr, flush=True)
        p = await asyncio.create_subprocess_shell(process.command, env={**os.environ, 'HOME': sys.argv[1]})
        process.exit(await p.wait())
    async with asyncssh.listen('127.0.0.1', 2222, server_factory=Server, server_host_keys=[key], process_factory=run):
        print(key.get_fingerprint(), flush=True); await asyncio.Event().wait()
asyncio.run(main())
