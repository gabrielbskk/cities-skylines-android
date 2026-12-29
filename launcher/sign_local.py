"""Assemble the final launcher APK and sign it with a local keystore (apksigner).

Same assembly as sign.py, but without the port's private key: the APK is signed
with cities-debug.keystore via the apksigner from the Android build-tools, so it
installs as a fresh app (a previous install with the port's signature must be
uninstalled first).
"""
import sys, os, zipfile
from pathlib import Path

nx = Path(os.environ.get('NX2ANDROID', Path.home() / 'nx2android-src')).resolve()
sys.path.insert(0, str(nx / 'nxnative/dm/android/apk'))
from apksign import build_zip

here = Path(__file__).resolve().parent
host = here / 'host-extract'

with zipfile.ZipFile(here / 'shell.apk') as shell:
    entries = [(p, shell.read(p), 4) for p in shell.namelist()]

# Native libraries of the port (libdmhost.so already carries the "Vulkan driver" relabel),
# page-aligned like sign.py does.
libs = ('libdmhost.so', 'libadrenotools.so', 'libhook_impl.so', 'libmain_hook.so',
        'libfile_redirect_hook.so', 'libgsl_alloc_hook.so')
for name in libs:
    entries.append(('lib/arm64-v8a/' + name, (host / 'lib/arm64-v8a' / name).read_bytes(), 16384))

# Host assets: overlay (on-screen gamepad), fonts, third-party notices.
# assets/index.tsv comes from the fresh data pack below, not from the host.
for p in sorted((host / 'assets').rglob('*')):
    if p.is_file() and p.name != 'index.tsv':
        entries.append((p.relative_to(host).as_posix(), p.read_bytes(), 4))

# Launcher classes (with SettingsActivity) and the fresh in-ZIP data index.
entries.append(('classes.dex', (here / 'dex/classes.dex').read_bytes(), 4))
entries.append(('assets/index.tsv', (here.parent / 'index.tsv').read_bytes(), 4))

zip_entries, cd, eocd = build_zip(entries)
(here / 'CitiesSkylines-unsigned.apk').write_bytes(zip_entries + cd + eocd)
print('unsigned APK:', len(zip_entries) + len(cd) + len(eocd), 'bytes,', len(entries), 'entries')
