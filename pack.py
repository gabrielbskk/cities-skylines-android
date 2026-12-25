from pathlib import Path
import hashlib, zipfile, os
base = Path(os.environ.get('CITIES_DATA',Path.home()/'CitiesSkylinesNintendoSwitchEdition-data'))
if not all((base/p).exists() for p in ('mods/main.patched.bin','RomFS','env.txt','nx2a-data.json','shaders.dmsv','nintendo_ext.ttf')):
    raise SystemExit('Set CITIES_DATA to a complete, clean data directory.')
out = Path('CitiesSkylines-data.zip')
with zipfile.ZipFile(out.with_suffix('.partial'), 'x') as z, open('index.tsv','w') as idx:
    for p in sorted(base.rglob('*'), key=lambda path:path.relative_to(base).parts):
        if not p.is_file(): continue
        name = p.relative_to(base).as_posix()
        if not (name.startswith(('RomFS/','mods/')) or name in ('env.txt','nx2a-data.json','nintendo_ext.ttf','shaders.dmsv')):
            raise SystemExit('Unexpected file in data directory: '+name)
        digest=hashlib.sha256()
        size=0
        with p.open('rb') as src, z.open(name,'w') as dest:
            while block:=src.read(262144):
                if name=='env.txt': block=block.replace(b'DM_LANG=pt-BR',b'DM_LANG=en-US')
                dest.write(block)
                digest.update(block)
                size+=len(block)
        print(digest.hexdigest(),size,name,sep='\t',file=idx)
    print(len(z.filelist),z.fp.tell())
out.with_suffix('.partial').rename(out)
