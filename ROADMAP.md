# Project plan

Ideas and planned changes for NUT - Nucleus Utilities. Nothing here is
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
- Renamed to NUT - Nucleus Utilities (one `/nut` command, `[NUT]`).
- Code sorted into one package per feature, with clearer class names.
- Large files split along their sections (Rngdle, wheel, HUD, UI,
  achievements, settings screen).

## Next up: gambling wheel

- [x] **Wheel stats page** (`WheelStatsScreen`): spins, total won, average,
  biggest win, edge spins, spins and coins per drop. Saved in
  `config/nucleus/wheel.json`.
- [x] **Spin log**: the latest 200 spins with time, drop and payout.
- [x] **Odds presets** in the Gambling tab: default, rare drops only, every
  drop.
- [x] **Short reveal** toggle, and the quick-spin key skips the reveal.
- [x] **More sound packs and wheel themes**, plus a volume preview per pack:
  Casino and Fairy Grotto (theme and pack each), a ▶ preview button per
  pack and a volume slider per pack.
- [x] **Power and luck follow the drop** (`JackpotRolls`): rare drops roll
  Lucky or better, cheap ones never do.
- Luck vs. expected odds on the stats page, once the real drop rates per
  bundle are known (needs bundle counts, not just spins).

## Next up: shortcut commands

Everything is reachable through `/nut settings`, but the things players use
all the time should have their own short command. The settings screen keeps
all of them too, so nobody loses the old path.

- [x] **`/nut waypoints`**: opens the waypoints section; `on`/`off` shows or
  hides every waypoint.
- [x] **`/nut alerts`**: opens the alerts section; `on`/`off` switches all.
- [x] **`/nut hud`**: opens the HUD editor.
- [x] **`/nut safe`** now says plainly whether SAFE MODE is on or off
  (`on`/`off` set it directly).
- [x] Other shortcuts: `/nut wheel`, `/nut sounds`, `/nut timer`,
  `/nut themes`, `/nut achievements`. All in `/nut help`; brigadier
  tab-completes them. Targets live in `SettingsShortcuts`.

## Next up: HUD editor polish

- **Name label at the top edge**: the label above each element (name and
  size) stops at the editor's title line and slides behind the element when
  it's dragged to the top. Put the label below the element when there's no
  room above.
- **Bottom edge**: elements stop about 40 pixels above the bottom (roughly the
  XP bar), to keep them off the hotbar. Let them go all the way down, maybe
  with a light outline of where the hotbar sits, so players can still avoid it.

## Next up: profit tracking

Per-run profit, today's profit and average profit already show in chat and in
Run History. Building on that:

- [x] **Run checklist and guide** (`RunGuideScreen`, `J` key): required items,
  recommended gear and a full guide to fast runs and routes.
- [x] **Live profit HUD** (`ProfitHud`): session profit, runs and profit/hour
  in the Crystal Hollows, movable like the other HUDs; `/nut profit reset`.
- **Show costs on the live profit HUD**: it only says "Session profit", so
  it isn't clear that the Jungle Key and robot parts (or apparatus) are
  already taken off. Add "Loot value" and "Costs (key + parts/apparatus)"
  lines above the profit line, and mention it in the setting's hover text.
- **Apparatus or robot parts per run**: each run already saves its cost
  when it ends, using the Run History switch as it was set then. Let the
  player change that for a past run in Run History (and recount its
  profit), so a run done with the switch set wrong can be fixed.
- **Drops page** (`/nut session`): Run History already lists each run's
  bundle loot. Add a page that adds up every drop, with a **This session /
  All time** switch. Shows the number of runs, then one row per item: how
  many dropped, drop rate (share of runs it dropped in), coin value per
  item and in total. Matches the profit HUD for the session view.
- **Costs next to profit in Run History**: the top tiles show total profit
  but not what it cost. Add total loot value and total costs (keys + robot
  parts/apparatus) beside the profit, so loot minus costs = profit is clear.
- **Daily/weekly summary** in Run History, with a small chart of profit per
  day.
- **CSV export** of run history (time, duration, splits, loot, value, cost,
  profit) for spreadsheets.
- **Price source status**: show when prices were last updated and whether
  live or built-in fallback prices are in use (`DropPrices` already caches
  and falls back).
- **Custom item prices**: let the player override a price (e.g. for items
  they keep instead of sell).

## Bug: run timer can start far too late

Found while testing: a 5+ minute run was saved as about 30 seconds and
unlocked the fastest-run achievement.

Why: the timer starts when the player walks *out* of the area where
`/warp nucleus` drops them (`SpeedrunManager` BOX_*), but only once the mod
knows it's in the Crystal Hollows. That check reads the sidebar and tab list
once a second, and they arrive a moment after the warp. Leave the warp spot
quickly and the start is missed; the timer then starts the next time the
player passes through that area, often while placing the crystals, and the
5th placement ends the run right after.

- **New start rule (owner's choice)**: the timer no longer starts at the
  warp spot, because players plan the route and get ready there first. It
  starts when the first crystal is collected (its pickup chat line). Quest
  steps before it, like Yolkar's, don't start it: too fragile to detect.
  That pickup counts as the start, not as a split.
- **Back-to-back runs**: when the 5th crystal is placed, the run is saved
  and the timer resets right away and waits (looting doesn't count) until
  the next run's first crystal. No need to leave and warp back in.
- Best times from the old start rule included the walk from the warp, so
  they aren't comparable: keep them, but mark them "old timer" in Run
  History and don't count them for new records.
- **Sanity check before saving**: a run where none of the splits before
  "place" were done (or that is impossibly short) is saved as "incomplete":
  no best time, no fast-run achievements, a chat note saying why.
- **Manual start**: a hotkey and `/nut start` start (or restart) the timer
  by hand, for anyone who wants to count from somewhere else.
- **Remove a run** from Run History, so a bad run can be deleted (and its
  best time recalculated).
- Achievements already unlocked by a bad run stay unlocked (owner's
  choice). Instead, add **reset achievements** to the Achievements tab: a
  button that relocks all of them, behind a "click again to confirm" step,
  and a way to relock a single one (e.g. right-click). Hidden ones go back
  to hidden.

## Last, after the features above: tidy the settings screen

The look stays (same style, themes and polish), but 14 sections across
Features, Waypoints, Gambling, Sounds, Speedruns and Achievements feel
like a lot, and some groupings are random (e.g. "Bal & HUD", "Misc",
Run History under Speedruns while profit lives in a HUD section).

- Regroup into fewer, clearly named sections by what the player is doing
  (e.g. Run, Mining & Hollows, HUD, Waypoints, Sounds & Wheel, Extras).
- Propose the new layout to the owner as a screenshot mock-up before
  building it; keep every setting reachable and the saved config keys.
- Fit the new shortcut commands (`/nut waypoints`, `/nut alerts`,
  `/nut hud`) to the new sections.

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

- [x] `CHANGELOG.md` added; fill it in at each release (the release workflow
  can keep generating notes from commits as well).
- [x] `raw_assets/` removed: none of it was used by the build.
- Review the remaining non-Nucleus extras (Rngdle, seasons, menu themes) and
  keep, trim or make them optional.

## Ideas (maybe)

- Session goals ("10 runs today") with a small progress bar.
- More "share a lobby with X" achievements: add a line to
  `Achievements.LOBBY_PLAYER_ACHIEVEMENTS` plus an entry in `AchievementList`.
