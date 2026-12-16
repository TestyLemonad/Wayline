# Publishing Wayline

## Modrinth project

- Project type: mod; name: Wayline; license: MIT.
- Summary: Client-side route navigation for Xaero's Minimap waypoints.
- Description: paste the contents of `MODRINTH.md` into the project description.
- Project icon: upload the root `icon.png` (the same image is bundled in the mod).
- Loader: Fabric. Client: required; server: unsupported (the mod is client-only).
- Link the source repository and issue tracker to the URLs in `fabric.mod.json`.

## Release checklist

1. Update `version.json` when preparing a new release. Review `gradle/versions.json` for the supported game versions and their pinned dependencies.
2. Build every target as described in `README.md`, or run the Build workflow manually. Test installation and navigation in-game with matching versions of Fabric API and Xaero's Minimap; also test World Map integration when installed.
3. For each Minecraft target, upload the corresponding `Wayline-<version>-fabric-<minecraft>.jar` as a separate Modrinth version, with Fabric and the matching Minecraft version selected. Do **not** upload the `-sources.jar` as the primary mod file. Set the appropriate release channel and changelog for the actual release.
4. Declare Fabric API as a required dependency. Declare Xaero's Minimap as a required dependency for the advertised waypoint functionality, and Xaero's World Map as optional. Install any dependencies required by those mods as well. Fabric metadata recommends the Xaero mods rather than enforcing them, so Wayline can still load without them.
5. Check the uploaded icon, description, dependencies, supported versions and downloadable files before publishing. GitHub Releases are created separately by the existing workflow when a `version.json` change is pushed to `main`; that workflow does not publish to Modrinth.
