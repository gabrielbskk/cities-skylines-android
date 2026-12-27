"""Pack game data into CitiesSkylines-data.zip.

The ZIP carries its own index.tsv as the first entry, so the launcher can
import any game version (base, base+update, base+update+DLC) into the same
APK. A local index.tsv is also written for sign.py's embedded fallback,
which only old packs without an in-ZIP index need.
"""
from pathlib import Path
import hashlib, zipfile, os

base = Path(os.environ.get('CITIES_DATA', Path.home() / 'CitiesSkylinesNintendoSwitchEdition-data'))
if not all((base / p).exists() for p in ('mods/main.patched.bin', 'RomFS', 'env.txt', 'nx2a-data.json', 'shaders.dmsv', 'nintendo_ext.ttf')):
    raise SystemExit('Set CITIES_DATA to a complete, clean data directory.')

def blocks(path, name):
    with path.open('rb') as src:
        while block := src.read(262144):
            if name == 'env.txt':
                block = block.replace(b'DM_LANG=pt-BR', b'DM_LANG=en-US')
            yield block

files = []
for p in sorted(base.rglob('*'), key=lambda path: path.relative_to(base).parts):
    if not p.is_file():
        continue
    name = p.relative_to(base).as_posix()
    if not (name.startswith(('RomFS/', 'mods/')) or name in ('env.txt', 'nx2a-data.json', 'nintendo_ext.ttf', 'shaders.dmsv')):
        raise SystemExit('Unexpected file in data directory: ' + name)
    digest = hashlib.sha256()
    size = 0
    for block in blocks(p, name):
        digest.update(block)
        size += len(block)
    files.append((digest.hexdigest(), size, name, p))

index = ''.join(f'{digest}\t{size}\t{name}\n' for digest, size, name, _ in files)
out = Path('CitiesSkylines-data.zip')
with zipfile.ZipFile(out.with_suffix('.partial'), 'x') as z:
    z.writestr('index.tsv', index)
    for digest, size, name, p in files:
        with z.open(name, 'w') as dest:
            for block in blocks(p, name):
                dest.write(block)
    print(len(z.filelist), z.fp.tell())
Path('index.tsv').write_text(index)
out.with_suffix('.partial').rename(out)
