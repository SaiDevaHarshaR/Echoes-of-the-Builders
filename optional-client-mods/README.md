# Optional performance mods — Minecraft 1.21.1 / NeoForge

Your computer has 8 GB system RAM. The project therefore uses a low-memory simulation profile by default and offers an optional client optimization installer.

Run this from the project root on Windows PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\client-performance\install-performance-mods.ps1
```

The script asks for the exact `mods` folder used by your NeoForge 1.21.1 launcher profile. It queries Modrinth's version API, downloads the primary file for each pinned release, and verifies SHA-512 when supplied.

Pinned releases selected for this project:

| Mod | Release | Role | Side |
|---|---|---|---|
| Sodium | 0.8.15 for NeoForge 1.21.1 | Rendering/FPS | Client |
| ModernFix | 5.29.1 for NeoForge 1.21.1 | Memory/loading/fixes | Client + server |
| FerriteCore | 7.0.3 for NeoForge 1.21.1 | Memory usage | Client + server |
| ImmediatelyFast | 1.6.15 for NeoForge 1.21.1 | GUI/immediate rendering | Client |

Official release pages:
- Sodium: https://modrinth.com/mod/sodium/version/mc1.21.1-0.8.15-neoforge
- ModernFix: https://modrinth.com/mod/modernfix/version/5.29.1%2Bmc1.21.1
- FerriteCore: https://modrinth.com/mod/ferrite-core/version/7.0.3-neoforge
- ImmediatelyFast: https://modrinth.com/mod/immediatelyfast/version/EJzmEPZV

Important:
- Sodium is client-side. It is compatible with this project's selected Minecraft 1.21.1 + NeoForge toolchain.
- Do **not** install Sodium and Embeddium together. Do not install Rubidium alongside either renderer.
- If there are crashes or rendering glitches, first test with Sodium alone; add ModernFix and FerriteCore, then ImmediatelyFast one at a time.
- Do not install client-only mods on a dedicated server. In single-player, the client folder is the relevant `mods` directory.
- This project ZIP does not bundle third-party JARs. The install script downloads the selected files directly from Modrinth at the user's request.
