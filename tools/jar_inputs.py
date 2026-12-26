"""Keep Java 8 base classes for Android; retain runtime data and notices."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys
work=Path(sys.argv[1])
for ix,jar in enumerate(map(Path,sys.argv[2:])):
    with ZipFile(jar) as z, ZipFile(work/f'lib{ix}.jar','w',compression=ZIP_DEFLATED) as o:
        for n in z.namelist():
            if n.endswith('/') or n.startswith('META-INF/versions/') or n=='module-info.class':continue
            if n.endswith('.class'): o.writestr(n,z.read(n)); continue
            if n.startswith('META-INF/LICENSE'): name='assets/licenses/'+jar.stem+'/'+Path(n).name
            elif n.startswith('META-INF/'):continue
            else:name=n
            p=work/'jar-res'/name; p.parent.mkdir(parents=True,exist_ok=True); p.write_bytes(z.read(n))
