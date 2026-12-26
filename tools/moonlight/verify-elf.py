import re
import subprocess
import sys
from pathlib import Path

readelf, artifact = sys.argv[1:]


def read(*args):
    return subprocess.check_output([readelf, *args, artifact], text=True)


def require(ok, message):
    if not ok:
        raise SystemExit(f"ELF check failed: {message}")


header = read('-h')
require(re.search(r'Class:\s+ELF64', header), 'not ELF64')
require(re.search(r'Machine:\s+AArch64', header), 'not AArch64')
require(re.search(r'Type:\s+DYN', header), 'not a shared ELF')
notes = read('-n')
android_note = re.search(r'NT_ANDROID_TYPE_IDENT\s*\n\s*description data:\s*([0-9a-f ]+)', notes)
require(android_note, 'missing Android toolchain note')
ident = bytes.fromhex(android_note.group(1))
require(len(ident) == 132 and int.from_bytes(ident[:4], 'little') == 26 and
        ident[4:68].split(b'\0', 1)[0] == b'r29' and
        ident[68:132].split(b'\0', 1)[0] == b'14206865', 'unexpected Android API or NDK note')
program = read('-lW')
loads = [row.split() for row in program.splitlines() if row.lstrip().startswith('LOAD ')]
require(loads, 'no PT_LOAD segments')
for fields in loads:
    offset, vaddr = (int(x, 16) for x in fields[1:3])
    alignment = int(fields[-1], 16)
    require(alignment >= 16384 and offset % 16384 == vaddr % 16384,
            f'PT_LOAD not 16 KiB compatible: {fields}')
require('INTERP' not in program, 'unexpected ELF interpreter')

dynamic = read('-dW')
require(re.findall(r'\(SONAME\).*\[(.*?)\]', dynamic) == [Path(artifact).name], 'incorrect SONAME')
needed = set(re.findall(r'\(NEEDED\).*\[(.*?)\]', dynamic))
require('libc.so' in needed and needed <= {'libc.so', 'libdl.so', 'libm.so'}, f'unexpected dependencies: {needed}')
require(not re.search(r'\((?:RUNPATH|RPATH|TEXTREL)\)', dynamic), 'unexpected runtime paths or text relocations')

symbols = set()
for line in read('--dyn-syms', '-W').splitlines():
    fields = line.split()
    if len(fields) >= 8 and fields[4] in {'GLOBAL', 'WEAK'} and fields[6] != 'UND':
        symbols.add(fields[7])
api = {'LiInitializeStreamConfiguration', 'LiInitializeServerInformation', 'LiInitializeVideoCallbacks',
       'LiStartConnection', 'LiStopConnection', 'LiInterruptConnection', 'LiSendMouseMoveEvent',
       'LiSendMouseButtonEvent', 'LiSendKeyboardEvent', 'LiGetStageName'}
require(api <= symbols, 'missing public API: ' + ', '.join(sorted(api - symbols)))
require(not any(s.startswith(('EVP_', 'OPENSSL_', 'CRYPTO_', 'enet_')) for s in symbols),
        'static dependency symbols leak into the dynamic exports')
print(f'PASS: ELF64 AArch64; SONAME {Path(artifact).name}; {len(loads)} PT_LOAD segments compatible with 16 KiB pages')
print('Android platform dependencies only: ' + ', '.join(sorted(needed)))
print(f'PASS: {len(api)} expected public API exports; OpenSSL and ENet linked privately')
