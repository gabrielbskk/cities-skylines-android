import sys,json,zipfile
from pathlib import Path
sys.path.insert(0,'/root/nx2android-src/nxnative/dm/android/apk')
from apksign import build_zip,sign_v2
kj=json.load(open('/root/.config/nx2android/signing-key.json'))
crt=bytes.fromhex(kj.pop('cert'))
with zipfile.ZipFile('shell.apk') as shell,zipfile.ZipFile('../Cities-Fix.apk') as original:
    entries=[(p,shell.read(p),4) for p in shell.namelist()]
    entries.extend((p,original.read(p),16384 if p.startswith('lib/') else 4) for p in original.namelist() if p.startswith(('assets/','lib/')))
    entries.extend([('classes.dex',Path('dex/classes.dex').read_bytes(),4),('assets/index.tsv',Path('index.tsv').read_bytes(),4)])
Path('CitiesSkylines.apk').write_bytes(sign_v2(*build_zip(entries),{n:int(v) for n,v in kj.items()},crt))
