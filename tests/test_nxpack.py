#!/usr/bin/env python3
"""nxpack tests: round-trip, tamper, manifest and forbidden-ref checks.

Run: python3 -m unittest discover -s tests -v   (from ModuleKit root)
Uses 2048-bit keys for speed; nxpack defaults to 3072 like the
official modules.
"""
import importlib.util
import json
import os
import struct
import subprocess
import sys
import tempfile
import unittest
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NXPACK = os.path.join(ROOT, "nxpack")
spec = importlib.util.spec_from_loader("nxpack", loader=None)
nx = importlib.util.module_from_spec(spec)
exec(compile(open(NXPACK).read(), NXPACK, "exec"), nx.__dict__)


def fake_dex(extra=b""):
    # Minimal header satisfying nxpack/host size+magic checks, with
    # embedded strings for the forbidden-reference scan.
    return b"dex\n035\x00" + b"\x00" * 104 + extra


def png(w, h):
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + struct.pack(">I", 13) + b"IHDR" + ihdr + b"\x00" * 16


MANIFEST = {
    "id": "com.example.hello", "name": "Hello", "version": "1.0.0",
    "versionCode": 1, "contract": 1, "author": "Example",
    "entry": "com.example.hello.HelloModule",
    "description": "test", "accent": "#112233",
    "permissions": ["private-storage"], "slots": ["screen"],
}


def make_pkg(dirpath, manifest=None, dex=None, extra=None):
    os.makedirs(dirpath, exist_ok=True)
    with open(os.path.join(dirpath, "manifest.json"), "w") as f:
        json.dump(manifest or MANIFEST, f)
    with open(os.path.join(dirpath, "classes.dex"), "wb") as f:
        f.write(dex if dex is not None else fake_dex(
            b"Lcom/example/hello/HelloModule;"
            b"Lneel/nex/player/modules/host/NexModule;"
            b"Lneel/nex/player/modules/host/ModuleHost$Palette;"))
    for name, data in (extra or {}).items():
        full = os.path.join(dirpath, name)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "wb") as f:
            f.write(data)
    return dirpath


class NxpackTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.mkdtemp(prefix="nxpack-test-")
        cls.key = nx.generate_key(2048)
        n, e, d, p, q = cls.key
        cls.priv = os.path.join(cls.tmp, "author-private.pem")
        with open(cls.priv, "w") as f:
            f.write(nx.pkcs8_pem(n, e, d, p, q))

    def run_cli(self, *argv):
        return subprocess.run([sys.executable, NXPACK, *argv],
                              capture_output=True, text=True, cwd=self.tmp)

    def sign(self, pkg, out="hello-1.0.0.nx"):
        r = self.run_cli("sign", pkg, "--key", self.priv,
                         "--out", os.path.join(self.tmp, out))
        self.assertEqual(r.returncode, 0, r.stderr)
        return os.path.join(self.tmp, out)

    def test_sign_validate_inspect_roundtrip(self):
        pkg = make_pkg(os.path.join(self.tmp, "pkg1"),
                       extra={"icon.png": png(64, 64),
                              "assets/wallpaper.jpg": b"\xff\xd8fake"})
        nxfile = self.sign(pkg)
        r = self.run_cli("validate", nxfile)
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertIn("OK com.example.hello 1.0.0", r.stdout)
        r = self.run_cli("inspect", nxfile)
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertIn("fingerprint:", r.stdout)
        self.assertIn("assets/wallpaper.jpg", r.stdout)
        self.assertIn("signature: valid", r.stdout)

    def test_tamper_fails(self):
        pkg = make_pkg(os.path.join(self.tmp, "pkg2"))
        nxfile = self.sign(pkg, "tamper.nx")
        with zipfile.ZipFile(nxfile) as z:
            entries = {n: z.read(n) for n in z.namelist()}
        for victim in ("manifest.json", "classes.dex"):
            bad = dict(entries)
            data = bytearray(bad[victim])
            data[-1] ^= 0x01
            bad[victim] = bytes(data)
            path = os.path.join(self.tmp, "bad-%s.nx" % victim)
            with zipfile.ZipFile(path, "w") as z:
                for n, d in bad.items():
                    z.writestr(n, d)
            r = self.run_cli("validate", path)
            self.assertEqual(r.returncode, 1, victim)
            self.assertIn("tampered", r.stderr)

    def test_manifest_rejections(self):
        cases = [
            ({"contract": 2}, "contract"),
            ({"versionCode": 0}, "versionCode"),
            ({"id": "Bad Id!"}, "id"),
            ({"entry": "neel.nex.player.MainActivity"}, "entry"),
            ({"permissions": ["root"]}, "permissions"),
            ({"slots": ["player"]}, "slots"),
            ({"author": ""}, "author"),
            ({"accent": "red"}, "accent"),
        ]
        for patch, field in cases:
            m = dict(MANIFEST, **patch)
            with self.assertRaises(nx.Fail, msg=field) as cm:
                nx.validate_manifest(m)
            self.assertIn(field, str(cm.exception))

    def test_forbidden_dex_and_source(self):
        pkg = make_pkg(os.path.join(self.tmp, "pkg3"),
                       dex=fake_dex(b"Lneel/nex/player/ModuleLoader;"))
        r = self.run_cli("validate", pkg)
        self.assertEqual(r.returncode, 1)
        self.assertIn("ModuleLoader", r.stderr)

        src = os.path.join(self.tmp, "src1")
        os.makedirs(os.path.join(src, "com/example/hello"))
        with open(os.path.join(src, "manifest.json"), "w") as f:
            json.dump(MANIFEST, f)
        with open(os.path.join(src, "com/example/hello/HelloModule.java"), "w") as f:
            f.write("package com.example.hello;\n"
                    "import neel.nex.player.modules.host.NexModule;\n"
                    "import org.videolan.libvlc.LibVLC;\n")
        r = self.run_cli("validate", src)
        self.assertEqual(r.returncode, 1)
        self.assertIn("org.videolan", r.stderr)

    def test_keygen_and_generate_key_sign(self):
        pkg = make_pkg(os.path.join(self.tmp, "pkg4"))
        r = self.run_cli("sign", pkg, "--generate-key",
                         os.path.join(self.tmp, "gen"), "--bits", "2048",
                         "--out", os.path.join(self.tmp, "gen.nx"))
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertTrue(os.path.exists(os.path.join(self.tmp, "gen-private.pem")))
        r = self.run_cli("validate", os.path.join(self.tmp, "gen.nx"))
        self.assertEqual(r.returncode, 0, r.stderr)
        # Refuse to clobber an existing author key.
        r = self.run_cli("keygen", "--bits", "2048", "--out-prefix",
                         os.path.join(self.tmp, "gen"))
        self.assertEqual(r.returncode, 1)

    def test_size_and_entry_limits(self):
        pkg = make_pkg(os.path.join(self.tmp, "pkg5"),
                       extra={"icon.png": png(2048, 64)})
        r = self.run_cli("validate", pkg)
        self.assertEqual(r.returncode, 1)
        self.assertIn("icon.png", r.stderr)
        entries = {"manifest.json": json.dumps(MANIFEST).encode(),
                   "classes.dex": fake_dex(), "evil.sh": b"x"}
        with self.assertRaises(nx.Fail):
            nx.validate_entries(entries, require_signed=False)


if __name__ == "__main__":
    unittest.main()
