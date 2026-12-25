#!/usr/bin/env python3
"""Relabel the unused 'External resolution' pause-menu row of libdmhost.so as 'Vulkan driver'.

The nx2android host (dm/android/gfx_vk_present.c) shows the row only when the activity class
defines public void openExternalCanvasMenu(), and GameActivity.java implements it as the Vulkan
driver picker (import a driver ZIP / use the system driver). Both labels and their NUL bytes are
replaced in place (the new strings are shorter), so the rest of the library is unchanged.
"""
import sys

# (original bytes including the terminating NUL, replacement)
PATCHES = [
    (b"External resolution\x00", b"Vulkan driver\x00"),
    ("外屏分辨率\x00".encode("utf-8"), "Vulkan 驱动\x00".encode("utf-8")),
]


def patch_host(data: bytes) -> bytes:
    out = bytearray(data)
    for old, new in PATCHES:
        if len(new) > len(old):
            raise ValueError("replacement is longer than the original string")
        if out.count(old) != 1:
            raise ValueError("expected exactly one %r in libdmhost.so, found %d" % (old, out.count(old)))
        i = out.index(old)
        out[i:i + len(old)] = new + b"\x00" * (len(old) - len(new))
    return bytes(out)


def main():
    args = sys.argv[1:]
    if len(args) == 2:
        src, dst = args
        data = open(src, "rb").read()
    else:
        sys.exit("usage: patch_host.py <libdmhost.so> <output.so>")
    patched = patch_host(data)
    with open(dst, "wb") as f:
        f.write(patched)
    print("patched %s -> %s (%d bytes changed)" % (src, dst, sum(1 for a, b in zip(data, patched) if a != b)))


if __name__ == "__main__":
    main()
