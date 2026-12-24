# Project plan

Ideas and planned changes for NUT - Nucleus Utilities. Nothing here is
promised; it's a list to pick from. The mod's focus is the **gambling wheel**
and **profit tracking** for Crystal Nucleus runs, so those come first.

## Ground rules (apply to everything below)

- **Hypixel rules first.** Only show information and play sounds. No clicking,
  moving, aiming or sending chat/commands for the player, and nothing that
  changes how the client talks to the server. When in doubt, leave it out or
  keep it off by default.
- **Never reveal what the game hides.** Not allowed: ESP, meaning outlines or
  lines through walls on players, mobs, NPCs or hidden loot that the client
  knows about but the player can't see. Allowed: lines and through-wall
  outlines for a spot the player placed or worked out from what the game
  told them (waypoints, temple spots, the Divan chest worked out from the
  Metal Detector's distance readings), like every waypoint mod does.
  One exception (owner's decision): boxes, no lines, through walls on the
  fixed quest NPCs (Yolkar, Robot, Keepers, Door Guardians), whose spots
  every player knows. The NPC boxes themselves stay off by default. See Hypixel's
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
- [x] **Wheel themes**: the wheel's rim, pegs, glow and fire recoloured per
  menu theme, or picked on their own (Jackpot wheel → Look).
- [x] **Border hovers both ways** (`EdgePick`): slip over or roll back is
  a coin flip for every drop, near-miss borders preferred.
- [x] **Power and luck follow the drop** (`JackpotRolls`): rare drops roll
  Lucky or better, cheap ones never do.
- [x] **Luck vs. expected odds** (`BundleOdds`): a Luck view on the drops
  page, from the wiki's bundle weights and your rolls per bundle (measured
  or picked).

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

- [x] **Name label at the top edge**: shows below the element when there's
  no room above (inside its top edge if neither fits).
- [x] **Bottom edge**: elements go all the way down; a light outline marks
  the hotbar and the hearts/XP row. The Done button moved to the top right.

## Next up: profit tracking

Per-run profit, today's profit and average profit already show in chat and in
Run History. Building on that:

- [x] **Run checklist and guide** (`RunGuideScreen`, `J` key): required items,
  recommended gear and a full guide to fast runs and routes.
- [x] **Live profit HUD** (`ProfitHud`): session profit, runs and profit/hour
  in the Crystal Hollows, movable like the other HUDs; `/nut profit reset`.
- [x] **Show costs on the live profit HUD**: "Loot value" and "Costs (key +
  parts/apparatus)" lines above the profit, and in the setting's hover text.
- [x] **Apparatus or robot parts per run**: runs remember their hand-in;
  "Hand-in" in a run's details switches it and prices the cost again.
- [x] **Drops page** (`/nut session`, `DropsScreen`): This session / All
  time, runs, then per item: amount, drop rate, coins each and in total.
- [x] **Costs next to profit in Run History**: "loot - costs = profit"
  under the tiles.
- [x] **Daily/weekly summary**: Run History's Summary page, profit per day
  chart (14 days) and the last 4 weeks.
- [x] **CSV export** (`RunCsv`) from the Summary page into `nut-exports/`.
- [x] **Price source status** (`DropPrices.status`) on the drops and Summary
  pages.
- [x] **Custom item prices**: click an item on the drops page.
- [x] **Which bazaar price counts** (Run settings → Bazaar prices): loot at
  sell offer or sell instantly, run costs at instant-buy or buy order.

## Fixed: run timer could start far too late

Found while testing: a 5+ minute run was saved as about 30 seconds and
unlocked the fastest-run achievement. The timer started when the player
walked out of the `/warp nucleus` area, but only once the mod knew it was in
the Crystal Hollows (read from the sidebar a moment after the warp), so a
quick start was missed and the timer started later, often while placing.

- [x] **New start rule (owner's choice)**: the first crystal pickup starts
  the timer (`RunStart.pickup`: the "CRYSTAL FOUND (x/5)" line or title, or a
  "found ... crystal" line). It's the start, not a split; quest steps before
  it (Yolkar, a Keeper tool) are left out of the run.
- [x] **Back-to-back runs**: the 5th placement saves the run and the timer
  waits for the next first crystal.
- [x] Old best times are marked "old timer" in Run History and don't count
  for records (`timerRule` step on first load rebuilds the bests).
- [x] **Sanity check**: under 1 minute, or no split before "place" seen →
  saved as "incomplete": no best time, no achievements, a chat note.
- [x] **Manual start**: `/nut start` and an unbound hotkey.
- [x] **Remove a run** from Run History (click twice); bests rebuilt.
- [x] Unlocked achievements stay unlocked (owner's choice); **reset
  achievements** in the Achievements tab ("Reset all", click twice) and
  right-click twice to relock one. Hidden ones go back to hidden.
- [x] **Warp-out grace** (owner's request): "Leaving the Hollows" setting:
  keep timing or pause for 1 minute, or end at once. Back in time and the
  run goes on.
- [x] **Already-held crystals** (owner's request): `CrystalMemory` keeps
  crystals and quest steps across lobbies, so a run started later skips them.
- [x] **Tool farming in coins per hour** (owner's request): one set's
  farming time per run, measured or typed in by hand.
- [x] **Divan chest locator**: the line from the crosshair and the
  through-walls box are back (owner's decision, both on by default, each
  with a setting). The ground rule now says what is and isn't okay.
- [x] **Divan chest found sound** (owner's request), with a choice of sound.
- [x] **Hide Metal Detector finds in chat** (owner's request), off by default.
- [x] **Quest NPC boxes through walls** again (switch on by default; the
  NPC boxes themselves stay off by default). No lines.
- The "under 30 seconds" joke achievement still unlocks from such a run
  (it's the only way to get it); nothing else does.

## Done: tidy the settings screen

- [x] Regrouped into 12 sections across 5 colour-coded tabs (Run, Hollows,
  Wheel & Sounds, Look & Extras, Achievements), from the mock-up the owner
  approved. Every setting kept, config keys unchanged.
- [x] Shortcut commands point at the new sections (`SettingsShortcuts`).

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

- [x] Tests for the bundle-block rules (`BundleBlock`, out of
  `JackpotDetector`) and the `SpeedrunManager` split and start lines.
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

## Next up: mod icon and description (owner's idea)

- [x] **Real mod icon** (2026-12-20): an open chest with the five crystals
  spilling out (owner's pick from several drafts), 128x128 pixel art at
  `src/main/resources/assets/nucleus/icon.png`.
- [x] **Better description** (2026-12-20): now about Crystal Nucleus runs.
  The "authors" entry stays "Reap3r" (owner's choice). Still open: an
  "issues" link (possible now that the repo is public).
- [ ] **A page to click on.** A full page with text, pictures and links in
  the Modrinth app (and on modrinth.com) only exists for mods published on
  Modrinth; for a local jar the app only shows the name, icon and
  description above. Publishing is the owner's decision (Hypixel rules
  page, license, what to show).

## Done: cost of N runs (owner's idea)

"I want to do 100 runs: how much money do I need?"

- [x] **Work out what a number of runs costs**: the cost per run (the
  hand-in/key cost the profit HUD already prices, from live prices or the
  built-in ones) times the number of runs. Also show the expected loot and
  profit for the same number, from Run History's average.
- [x] **Where to ask**: `/nut cost 100` (`runs/CostOfRuns`; no number =
  what's left of today's run goal), and a live line under the run goal
  slider (HUD page → Run goal): "10 runs: 110.00M to buy".

## Done: hide NPC dialogue (owner's idea)

- [x] **"Hide NPC dialogue in chat"** (Crystals → General, off by
  default): hides "[NPC] ..." lines in the Crystal Hollows. The mod still
  reads them for splits and alerts; other server lines stay.
- [ ] Maybe later: one switch per NPC, if the owner wants some kept.

## Done: rethink the Bal timer (owner's idea)

The 1-minute respawn countdown only starts from the kill lines in your
own chat ("looks weak and tired", "retreats into the lava") or the Topaz
Crystal line. When someone else kills Bal and you don't get those lines,
it doesn't know he's respawning, so it's only right when you're alone in
the lobby. Options to look at:

- [x] Also start the countdown when the Bal detector (`BalWatch`) sees
  him die or vanish nearby, whoever killed him (only in plain view).
- [x] Show "unknown" instead of a wrong time when the mod couldn't see
  the kill (READY lasts 30 s after the countdown, then unknown).
- [ ] Or drop the countdown and lean on the Bal state line (spawning,
  spawned, despawned), which reads what's really there.
- [x] Kill lines only reach players near Bal (owner checked).

## Later: release on Modrinth (owner's idea, research first)

- [ ] **Find out how much work it is to publish the mod on Modrinth**, next
  to the GitHub releases. Questions to answer:
  - What the project page needs (description, icon, pictures, license) and
    what Modrinth's rules say about a mod like this one.
  - How the review works and how long it takes.
  - Which sounds, pictures and code from others are in the jar, and whether
    their licenses allow it there.
  - Whether the release workflow can upload each version by itself.
  - What becomes public with the page, and what upkeep it brings.
- It would also give the mod the full page in the Modrinth app (see "mod
  icon and description" above).

## Later: structure waypoints (owner's idea, explore first)

Part of the bigger goal: NUT as the one utility mod for Crystal Nucleus
runs. Named markers for the Hollows structures (Jungle Temple, Mines of
Divan, Goblin Queen's Den, Precursor City, Khazad-dum, ...), so players
don't need another mod for them.

- [x] **How Skyblocker does it (checked 2026-12-20 in its source).** Each
  Skyblocker player's game marks a structure when the scoreboard area
  shows its name, at the player's position, and sends {name, x y z} to
  Skyblocker's server (`wss://ws.hysky.de`), filed under the Hypixel
  server id of the lobby. Everyone in that lobby with Skyblocker gets the
  list when they join and new finds live. It also picks up coordinates
  posted in chat.
- [ ] **Using their shared data: only with permission.** Connecting needs a
  token from `hysky.de`, which asks for a login signed with the player's
  Minecraft profile key and the mod's name. Their code says the login is
  there to stop people freeloading off their service. There is no public
  API for other mods. So: no sending "skyblocker" as our name, and only
  ask the Skyblocker team (GitHub or Discord) if the owner wants it. It
  would also send the player's account id and lobby to an outside
  server, so it would be an opt-in setting.
- [ ] **Read Skyblocker's waypoints from inside the game (owner's pick for
  the minimap).** Checked 2026-12-20: Skyblocker keeps the structures it
  has (its own finds, chat and its server) in
  `CrystalsLocationsManager.activeWaypoints`, a map of name to waypoint;
  each waypoint has a public `pos` and `name`. The field isn't public and
  Skyblocker has no API for it, so NUT would read it by name
  (reflection), only when Skyblocker is installed, at most once a second,
  read-only. Never touches their server. If Skyblocker renames it in an
  update, NUT quietly falls back to its own finds (log once with
  `NucleusLog`). Its main branch targets Minecraft 26.3, so check the
  field in the Skyblocker version for 26.2. Off unless Skyblocker is
  there; a setting to turn it off.
- [ ] **Our own finds (works without any server).** Mark a structure when
  the player walks into it and the scoreboard/tab area shows its name;
  the Crystal Nucleus is always in the middle of the map. Optional: read
  "x y z" coordinates a party member posts in chat.
- [ ] **What it needs:** name labels over markers, a settings group on the
  Waypoints page (on/off, which structures, colours), saved per lobby
  like the other waypoints.
- Rules: never scan loaded blocks for structures the player hasn't found
  (that reveals what the game hides). Off by default, since Skyblocker
  users would see every marker twice.

## Later: Crystal Hollows minimap (owner's idea)

Goes with structure waypoints: if the markers come from NUT, the map
should too.

- [ ] A small HUD map of the Crystal Hollows (the area is always the same
  size, 0 to 1024 on X and Z): the four quarters, the Nucleus in the
  middle, your position and facing, and NUT's waypoints and found
  structures as named dots. Movable and scalable in Move GUI elements,
  hidden outside the Hollows, off by default.
- [ ] Optional bigger view on a key or command.
- Our own drawing, not another mod's picture (licences). Rules: only you
  and spots you placed or found; no other players, mobs or unfound loot
  on it.

## Ongoing: keep the settings tidy

Every new feature adds switches, and over time the settings page gets
cluttered. Whenever a bigger change or several features land at once, stop
and quickly discuss with the owner whether a section should be split,
regrouped or simplified. Done so far: Mines & NPCs and Jungle Temple became
the Crystals page (one tab per crystal) and a Quest NPCs page. Amber and
Sapphire tabs are still short; new features for those crystals go there.

## Code structure (after 3.1.1)

From the code review on 2026-12-22. Nothing here is broken; it keeps the
code easy to find things in. Best done right after a release, since moving
files makes earlier commits harder to undo.

- [ ] Split the `runs` package (over 20 files): prices, costs, profit and
  drop odds into `profit`, the RNG meter into its own package, and
  `ObjectiveSounds` and `SoundFolder` into `sound`.
- [ ] Split `FeaturesTab` (over 1,000 lines) by settings page, like
  `WaypointsTab` and `GamblingTab`.
- [ ] Move the chat summaries out of `SpeedrunManager` (about 1,000 lines), so it only
  runs the timer.
- [ ] Use imports instead of full class names inside the code (about 540
  places).

## Ideas (maybe)

- [x] **Guide: what adds Nucleus loot** (owner's idea, 2026-12-20): Miner's
  Blessing (HotM tier 8), High Roller, the Mole's Nucleic Veins, Bigger
  Box and its Echo shards, and Pity (Daemon Shard) for the RNG meter, from
  the wiki. A full "best Heart of the Mountain tree" page was
  drafted and dropped (owner, 2026-12-21: mostly perks that don't matter
  for runs); the guide has one line instead.

- [x] **RNG meter tracker** (owner's idea, `RngMeter`): synced from
  Hypixel's RNG Meter menu, then +1,000 Nucleus XP per run; profit HUD line
  and `/nut rng`. Also a Run History tile (RNG METER: %, drop, runs
  left) and a chat reminder every 50 runs without a menu sync (Run → HUD,
  on by default).

- [x] **Run goal for the day** ("10 runs today") with a small progress
  bar: `RunGoal`, HUD page → Run goal.
- More "share a lobby with X" achievements: add a line to
  `Achievements.LOBBY_PLAYER_ACHIEVEMENTS` plus an entry in `AchievementList`.

## Wishful thinking (experimental, may never happen)

Ideas the owner likes but isn't sure about. Nothing here is planned; check
with the owner before starting any of it.

- **3D map of the Crystal Hollows.** No terrain or tunnels (that would be
  x-ray). Only preset 3D models of the structures (Jungle Temple, Mines of
  Divan, the Nucleus, ...), each placed where a waypoint says that
  structure is, so it shows nothing the player hasn't found. A lot of
  rendering work; would build on the minimap and structure waypoints
  above.
