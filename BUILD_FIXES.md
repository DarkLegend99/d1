# Update notes

Integrated the prey capability, server-authoritative player capture/escape progression, first-person interior view, inside HUD, procedural 3D X-ray panel, Lamia/Naga/Gluttoness entities, spawn eggs, and Overworld biome modifier. Added prey synchronization and config values for escape progress and digestion settings.

Forge 1.20.1 compatibility cleanups include `MeshDefinition`/`PartDefinition` bake calls in `geom.builders`, `RenderHandEvent` from the client Forge event bus, `RenderLayer` for the belly layer, `BuiltInRegistries` for entity lookups, and clearing prey state before forced dismounts.

A GitHub Actions workflow is included. This environment has no network access to download Gradle/Forge dependencies, so a complete compile could not be run here; the first GitHub Actions run should be treated as the authoritative build check.

## Follow-up fix (Forge 1.20.1)

- Replaced the unavailable `EntityRenderDispatcher#getPackedLight(Entity, float)` call in `FirstPersonHandler` with `LightTexture.pack(...)` using the player position's block and sky light levels.
