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
- Troll achievements: "the guy" (XReap3r) and "hidden" (hidden),
  hidden on the named player's own game.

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

- **Stop hiding errors**: about 160 `catch (Exception ignored)` blocks swallow
  failures. Log them (once, at debug/warn level) so a Hypixel chat change
  doesn't silently break a feature.
- **Automated tests** for the chat parsing (`JackpotDetector`,
  `CrystalTracker`, `SafeMode.shouldBlock`, loot line pricing), run by the
  existing build workflow, so a Hypixel wording change is caught early.
- **Split further where it helps**: `Reap3rTabs` (~1,450 lines) could become
  one class per tab; `JackpotAnimation` (~1,260) and `Synth` (~900) are next.
- **Config versioning**: one `configVersion` number with numbered migration
  steps, instead of a separate flag per migration.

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
