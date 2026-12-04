#!/usr/bin/env python3
"""One-time edit: adds the LITE and FULL editions (product flavours) to app/build.gradle.kts.

Run from android_plushie:  python3 tools/add_editions.py
Network: none. Touches only app/build.gradle.kts, and does nothing if the editions are already there.
Undo:  git checkout -- app/build.gradle.kts
"""
import pathlib, sys

p = pathlib.Path("app/build.gradle.kts")
s = p.read_text()
if 'create("lite")' in s:
    print("Editions already added. Nothing to do.")
    sys.exit(0)

anchor = "    buildTypes {"
if s.count(anchor) != 1:
    sys.exit("Couldn't find the buildTypes block exactly once. Nothing changed.")

block = '''    // Two editions, same app id and signing key, so either can replace the other and keep progress.
    //   lite: no notification access, no accessibility -> installs and updates from the browser.
    //   full: adds music controls (src/full/AndroidManifest.xml) -> installed over USB.
    flavorDimensions += "edition"
    productFlavors {
        create("lite") { dimension = "edition" }
        create("full") { dimension = "edition" }
    }

'''
p.write_text(s.replace(anchor, block + anchor))
print("Added lite and full editions to app/build.gradle.kts.")
