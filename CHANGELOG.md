# Changelog

## 3.0.0 (unreleased)

### For players
- **Minecraft 26.2** (Fabric Loader 0.19.5, Fabric API 0.161.2+26.2, Java 25).
- **New name**: Reap3r's Nucleus Utilities. Commands are now `/reap3r`, chat
  lines start with `[RNU]`. Old settings carry over.
- **Rule-safe**: NPC highlights and the Divan chest locator no longer draw
  through walls, the tracer lines are gone, temple auto-place is off by
  default (switched off once on update), and the metal detector mute only
  affects your own sound engine.
- **Testing commands moved**: `/reap3runlock` is now
  `/reap3rdebug unlockThemes`, `/reap3rseason` is now `/reap3rdebug season`.
- Achievement "the guy" now means sharing a lobby with XReap3r.
- When something inside the mod fails and it carries on, it now leaves one
  warning per spot in `latest.log` ("Recovered from an error at …") instead
  of failing silently. Handy for bug reports.

### Under the hood
- Licence: LGPL-3.0-or-later (parts come from SkyHanni and NEU).
- Mod metadata: client-only, links to this repository.
- Large files split along their sections without changing behaviour: Rngdle,
  the wheel (`JackpotAnimation`, `JackpotView`, `JackpotPreview`,
  `JackpotGeometry`, `JackpotWheel`, `JackpotItems`, `JackpotSounds`), its HUD,
  the menus, achievements, the synth (`Synth`, `SynthVoices`), and the settings
  screen (one class per tab).
- Settings file: one `configVersion` with numbered migration steps instead of
  a flag per migration.
- JUnit tests for the chat parsers, loot pricing and config migrations, run
  by every build (also on GitHub).
- GitHub Actions: builds on every push and pull request; tagging a version on
  `main` publishes a release.
- Removed `raw_assets/` (unused source images).
