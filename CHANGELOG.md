# Changelog

## 1.2.1
- Added a cinematic overlay for the configured Devour mobs, with a timed camera composition, captions and optional sound cues.
- Added a separate animation state factory to prevent shared-state aliasing between the x-ray panel and cinematic.
- Added dissolve motes and a soft dissolve-stage highlight.
- Reused the x-ray mob renderer from the cinematic instead of adding a duplicate renderer.
- Added cinematic mob selection, duration and sound settings.
- Added a server-to-client cinematic start packet and Space/R skip controls.
- Finalized production JARs through ForgeGradle's reobfJar task.

## 1.2.0
- Added five-stage player capture sequence: GRAB, MOUTH, THROAT, STOMACH and SPIT.
- Added server-authoritative struggle input, tap bursts and phase-specific escape thresholds.
- Added first-person body/belly rendering and configurable forward belly projection.
- Reworked the x-ray preview with procedural anatomy and rendered mob models.
- Added prey motion, peristalsis, belly deformation cues and ambient stomach sounds.
- Added jaw and throat-bulge animation to swallower models.
- Added x-ray rotation keybinds and updated Russian/English translations.
- Replaced lamia, naga and gluttoness textures with revised 64x64 assets.

## 1.1.2
- Previous source release.
