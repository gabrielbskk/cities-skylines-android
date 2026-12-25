import sys,json,zipfile,os
from pathlib import Path
nx=Path(os.environ.get('NX2ANDROID',Path.home()/'nx2android-src')).resolve()
sys.path.insert(0,str(nx/'nxnative/dm/android/apk'))
from apksign import build_zip,sign_v2
kj=json.loads(Path(os.environ.get('NX_SIGNING_KEY',Path.home()/'.config/nx2android/signing-key.json')).read_text())
crt=bytes.fromhex(kj.pop('cert'))
with zipfile.ZipFile('shell.apk') as shell,zipfile.ZipFile(os.environ.get('CITIES_HOST','../../Cities-Fix.apk')) as original:
    entries=[(p,shell.read(p),4) for p in shell.namelist()]
    entries.append(('lib/arm64-v8a/libdmhost.so',original.read('lib/arm64-v8a/libdmhost.so'),16384))
    entries.extend((p,original.read(p),4) for p in original.namelist() if p.startswith(('assets/overlay/','assets/font/')))
    entries.append(('assets/notices/nxnative.txt',(nx/'nxnative/LICENSE').read_bytes(),4))
    for notice in ('libvpx/LICENSE','bcdec/LICENSE','stb_vorbis/LICENSE','zstd/LICENSE','vulkan-headers/LICENSE.md'):
        entries.append(('assets/notices/'+notice,(nx/'nxnative/dm/third_party'/notice).read_bytes(),4))
    entries.extend([('classes.dex',Path('dex/classes.dex').read_bytes(),4),('assets/index.tsv',Path('index.tsv').read_bytes(),4)])
Path('CitiesSkylines.apk').write_bytes(sign_v2(*build_zip(entries),{n:int(v) for n,v in kj.items()},crt))
