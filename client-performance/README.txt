Ancient Builders - optional performance mods for Minecraft 1.21.1 + NeoForge

Recommended pinned releases (client-side unless noted):
- Sodium 0.8.15 NeoForge 1.21.1: rendering/FPS improvement
- ModernFix 5.29.1 NeoForge 1.21.1: memory/loading/general optimizations
- FerriteCore 7.0.3 NeoForge 1.21.1: memory optimizations
- ImmediatelyFast 1.6.15 NeoForge 1.21.1: GUI/immediate rendering

The PowerShell installer queries the pinned Modrinth version IDs, confirms the game version,
loader and release channel, downloads only the primary JAR, verifies SHA-512, and checks for
Embeddium/Rubidium before installing Sodium. It does not bundle third-party JARs in this project.

Run in PowerShell:
  powershell -ExecutionPolicy Bypass -File .\client-performance\install-performance-mods.ps1

Select the mods folder belonging to the exact NeoForge 1.21.1 launcher profile you use.
Do not install Sodium together with Embeddium or Rubidium. Back up the instance first.
For troubleshooting, try Sodium alone, then add the other optimizers one at a time.

8 GB RAM starting profile:
- Allocate 4 GB maximum heap to Minecraft (do not allocate almost all system memory).
- Render distance 6-8; simulation distance 4.
- Graphics Fast, particles Decreased, clouds Off, FPS cap 60.
- Keep background browsers/apps closed while first testing a new world.
