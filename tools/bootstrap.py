#!/usr/bin/env python3
"""Install pinned build inputs under a user cache; Linux x86_64, Python >=3.9."""
import concurrent.futures, hashlib, os, platform, shutil, stat, subprocess, tempfile, urllib.request, zipfile
from pathlib import Path

CACHE = Path(os.environ.get('POCKETLINK_CACHE', Path.home()/'.cache/pocketlink')).resolve()
GOOGLE = 'https://dl.google.com/android/repository/'
MAVEN = 'https://repo.maven.apache.org/maven2/'
PACKAGES = [
    (GOOGLE+'build-tools_r35_linux.zip','bd3a4966912eb8b30ed0d00b0cda6b6543b949d5ffe00bea54c04c81e1561d88','bt-35'),
    (GOOGLE+'platform-35_r02.zip','0988cacad01b38a18a47bac14a0695f246bc76c1b06c0eeb8eb0dc825ab0c8e0','api-35'),
    ('https://cdn.azul.com/zulu/bin/zulu17.70.201-ca-jdk17.0.21.1-linux_x64.tar.gz','2837aee74267e02106ee6006809bb0de23ccfa43bf5005621517194b79975695','jdk-17.0.21.1'),
    (MAVEN+'com/github/mwiede/jsch/2.28.10/jsch-2.28.10.jar','df69bf8c042e9335fdd11542eab6f27413105f4b9789c56f0ffaf5c72a2abc38',None),
    (MAVEN+'org/bouncycastle/bcprov-jdk18on/1.87/bcprov-jdk18on-1.87.jar','12d2d3dd82a9ec15e92ec7c7943ee64f6097c6dc12c07e984f1693b77565b9aa',None),
]

def digest(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for b in iter(lambda:f.read(1<<20),b''): h.update(b)
    return h.hexdigest()

def install(spec):
    url,sha,dest=spec; archive=CACHE/url.split('/')[-1]
    if dest and (CACHE/dest/'.ready').is_file(): return
    with tempfile.TemporaryDirectory(dir=CACHE) as tmp:
        tmp=Path(tmp)
        if not archive.exists() or digest(archive)!=sha:
            download=tmp/'download'; print('Downloading '+archive.name,flush=True)
            with urllib.request.urlopen(url,timeout=90) as r, download.open('wb') as w: shutil.copyfileobj(r,w)
            if digest(download)!=sha: raise RuntimeError('Digest mismatch: '+url)
            download.replace(archive)
        if not dest: return
        root=tmp/'root'; root.mkdir()
        if archive.suffix=='.gz': subprocess.run(['tar','-xzf',archive,'-C',root],check=True)
        else:
            with zipfile.ZipFile(archive) as z:
                z.extractall(root)
                for i in z.infolist():
                    if i.external_attr>>16 & stat.S_IXUSR: (root/i.filename).chmod(0o755)
        folder,=root.iterdir(); (folder/'.ready').touch(); folder.rename(CACHE/dest)

if __name__=='__main__':
    if platform.system()!='Linux' or platform.machine()!='x86_64': raise SystemExit('Requires x86_64 GNU/Linux')
    CACHE.mkdir(parents=True,exist_ok=True)
    import fcntl
    with (CACHE/'.bootstrap.lock').open('a') as lock:
        fcntl.flock(lock,fcntl.LOCK_EX)
        with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:list(pool.map(install,PACKAGES))
