#!/usr/bin/env python3
"""Collects the files the game reads into game.zip, and describes them in game.id."""
import hashlib, os, subprocess, sys, zipfile

out = sys.argv[1]
SKIP_EXT = {".bb", ".exe", ".dll", ".decls", ".ipf", ".zip", ".md", ".pdf"}
SKIP_DIR = ("Map Creator/", "android/")
STORED = {".ogg", ".jpg", ".png"}  # compressed already

names = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")
names = sorted(n for n in names if n and not n.startswith((".", *SKIP_DIR))
               and os.path.splitext(n)[1].lower() not in SKIP_EXT)
total, digest = 0, hashlib.sha256()
with zipfile.ZipFile(os.path.join(out, "game.zip"), "w") as z:
    for n in names:
        with open(n, "rb") as f:
            data = f.read()
        total += len(data)
        digest.update(n.encode() + b"\0" + hashlib.sha256(data).digest())
        stored = os.path.splitext(n)[1].lower() in STORED
        z.writestr(zipfile.ZipInfo(n), data, zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED)
with open(os.path.join(out, "game.id"), "w") as f:
    f.write("%s %d\n" % (digest.hexdigest()[:16], total))
print("%d files, %d MB" % (len(names), total >> 20))
