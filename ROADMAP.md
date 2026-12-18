# Project plan

Ideas and planned changes for Reap3r's Nucleus Utilities. Nothing here is
promised; it's a list to pick from. The mod's focus is the **gambling wheel**
and **profit tracking** for Crystal Nucleus runs, so those come first.

## Ground rules (apply to everything below)

- **Hypixel rules first.** Only show information and play sounds. No clicking,
  moving, aiming or sending chat/commands for the player, nothing drawn
  through walls that reveals NPCs, mobs or loot, no tracer lines, and nothing
  that changes how the client talks to the server. When in doubt, leave it out
  or keep it off by default. See Hypixel's
  [Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962/).
- Work on `dev`; `main` only gets versions that were tested in-game.
- Keep saved data compatible: don't rename achievement ids or config keys
  without a fallback (see `reap3rEnabled` in `NucleusConfig` for the pattern).

## Done in 3.0.0

- Rule-safe: NPC highlights and the Divan chest locator no longer draw through
  walls, no tracer lines, temple auto-place off by default, detector mute moved
  to the local sound engine.
- Relicensed to LGPL-3.0-or-later (the Divan solver comes from SkyHanni/NEU).
- Ported to Minecraft 26.2.
- Renamed to Reap3r's Nucleus Utilities (`/reap3r`, `[RNU]`).
- Large files split along their sections (Rngdle, wheel, HUD, UI,
  achievements, settings screen).

## Next up: gambling wheel

- **Wheel stats page**: total spins, biggest win, best drop, spins per drop
  type, and luck vs. expected odds.
- **Spin log**: the last N spins with time, drop and payout, viewable in the
  menu.
- **More sound packs and wheel themes**, plus a volume preview per pack.
- **"Only big wins" preset** in the Gambling tab: one click to raise the odds
  numbers so the wheel only spins on valuable loot (today each item's 1-in-N
  odds are set one by one).
- **Skip/shorten option** for the reveal after the wheel stops, for
  back-to-back runs (Quick-spin only skips the wheel part).

## Next up: profit tracking

Per-run profit, today's profit and average profit already show in chat and in
Run History. Building on that:

- **Live profit HUD**: session profit and profit/hour on screen, movable like
  the other HUDs.
- **Daily/weekly summary** in Run History, with a small chart of profit per
  day.
- **CSV export** of run history (time, duration, splits, loot, value, cost,
  profit) for spreadsheets.
- **Price source status**: show when prices were last updated and whether
  live or built-in fallback prices are in use (`DropPrices` already caches
  and falls back).
- **Custom item prices**: let the player override a price (e.g. for items
  they keep instead of sell).

## Reliability and code quality

Done on dev after 3.0.0:

- [x] **Errors are logged, not hidden**: the 155 empty catch blocks now call
  `NucleusLog.ignored`, which writes one warning per code location to
  latest.log (stack trace at debug level).
- [x] **Automated tests** (JUnit, run by `gradlew build` and so by CI) for
  bundle loot and rare-drop lines, crystal pickup texts, SAFE MODE's warp
  rule, loot line pricing and the config migrations.
- [x] **Further splits**: one class per settings tab; `Synth` →
  `Synth` + `SynthVoices`; `JackpotAnimation` → `JackpotAnimation` +
  `JackpotView`, `JackpotPreview`, `JackpotGeometry`.
- [x] **Config versioning**: one `configVersion` with numbered migration
  steps in `NucleusConfig.migrate()`.

Next:

- More tests as features change: the bundle-block state machine in
  `JackpotDetector.onGameMessage`, `SpeedrunManager` chat lines.
- Look through latest.log after a few real runs: each "Recovered from an
  error" line is a spot to fix properly or to mark as expected.

## Minecraft versions

- 3.0.0 targets **26.2** only. Newer versions (26.3, 26.4) are already out;
  porting forward is mostly renames, but the HUD, render and screen APIs moved
  in 26.2 and may move again.
- To support several versions at once, use one branch per version or a
  multi-version build tool (e.g. Stonecutter) and build one jar per version.

## Housekeeping

- A `CHANGELOG.md`, filled in at each release (the release workflow can keep
  generating notes from commits as well).
- Decide whether `raw_assets/` (original art sources) should stay in the repo.
- Review the remaining non-Nucleus extras (Rngdle, seasons, menu themes) and
  keep, trim or make them optional.

## Ideas (maybe)

- Pre-run checklist: Jungle Key and Professor Robot parts in the inventory
  before you start.
- Session goals ("10 runs today") with a small progress bar.
- More "share a lobby with X" achievements: add a line to
  `Achievements.LOBBY_PLAYER_ACHIEVEMENTS` plus an entry in `AchievementList`.
