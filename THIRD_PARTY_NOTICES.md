# Third-Party Notices

`MTR3-JCM-PIDS-Addon` (`jspids`) is licensed under the MIT License (see `LICENSE`).
The following third-party components and upstream projects are incorporated or referenced:

## 1. Joban Client Mod (JCM) 2.x
- **License**: MIT License
- **Copyright**: Copyright (c) 2026 AmberFrost, StrikeSNC, AozoraSky
- **Usage**: PIDS scripting API design, JSON component system, AmberUI layout concepts, and built-in JCM PIDS scripts/textures under `assets/jsblock/`.

## 2. Mozilla Rhino (`org.mozilla:rhino:1.7.15`)
- **License**: Mozilla Public License 2.0 (MPL-2.0)
- **Source**: https://github.com/mozilla/rhino
- **Usage**: Bundled and relocated to `com.jspids.lib.org.mozilla.*` as the JavaScript runtime for JCM 2.x-compatible PIDS scripts. The Rhino library itself remains governed by MPL-2.0 and is not relicensed under MIT.

## 3. Upstream Runtime Dependencies (Not Bundled)
- **Yomi's Minecraft Transit Railway (YMTR)** — required at runtime; no YMTR classes are bundled.
- **Yomi's Joban Client Mod (YJCM)** — required at runtime via compile-time stubs and Mixin hooks; no YJCM classes are bundled.
