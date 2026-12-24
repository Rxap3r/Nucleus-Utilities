# NUT - Nucleus Utilities

| What you need | Version |
|---|---|
| **Minecraft** | **26.2** (Java Edition) |
| **Mod loader** | **Fabric** (not Forge or NeoForge) |
| **Fabric Loader** | 0.19.5 or newer |
| **Fabric API** | a version made for 26.2 (built with 0.161.2+26.2) |
| **Java** | 25 or newer (the Minecraft launcher ships it) |
| **Where it runs** | only on your own game (client-side) |

[Download the latest release](https://github.com/Rxap3r/Nucleus-Utilities/releases/latest)
and take the file named `NUT-mc26.2-<version>.jar`. Steps are under
[Install](#install).

A Fabric client mod for Hypixel SkyBlock Crystal Nucleus runs. The main
attraction is the **gambling wheel**: when your Nucleus loot bundle contains a
rare drop, a wheel spins and reveals what you got, with the real coin value of
that drop.

## Features

- **Gambling wheel** for rare drops (Divan's Alloy, Quick Claw, Jade Dye),
  plus a chance to spin on common bundle loot. Odds, speed, sound packs and
  wheel themes (its own, or following the menu theme) are all adjustable, and you can preview it any time. One-click odds
  presets (default, rare drops only, every drop), a short-reveal option, and
  the quick-spin key skips the wheel or the reveal.
- **Wheel stats**: every real spin is saved: total won, biggest win, spins
  per drop and the latest 200 spins (Jackpot wheel settings, or `/nut wheelstats`).
- **Profit tracking**: every bundle is priced from the Bazaar and auction BIN
  prices, and Run History shows your most profitable runs and bundle loot,
  total loot minus costs, a profit-per-day chart and weekly totals, and can
  export everything as a CSV file. A movable **profit HUD** in the Crystal
  Hollows shows this session's loot value, costs, profit, runs and profit per
  hour. The **drops page** (`/nut session`) adds up every drop for this
  session or all time, and lets you set your own price for an item. In Run
  settings you pick the bazaar price: loot at sell offer or sell instantly,
  run costs at instant-buy or buy order. Its
  **Luck** view puts your drops next to the bundle's official odds over the
  same runs (got, expected, how lucky, "1 in N runs") and shows your bundle
  value against an average bundle. The **RNG meter tracker** follows your
  Crystal Nucleus RNG meter (synced when you open Hypixel's RNG Meter menu,
  then +1,000 XP per run): selected drop, or a goal drop you save XP for
  without selecting it, with progress and runs left on the profit HUD, its
  own RNG meter HUD and in `/nut rng`. Coins
  per hour also count the time to farm each run's set of Scavenged tools
  (the middle one of your last 5 sets, or your own time); tools farmed during a run aren't added
  again, since that time is already in the run. With "Tool farming"
  on "Beforehand", your time per tool set goes on the run timer at the Jade
  Crystal; a run that starts with Jade always starts with that time.
  The first crystal's usual time is added too, since the timer starts at its
  pickup.
  A **run goal** HUD ("7 / 10 runs" with a bar) tracks a daily target.
- **Run checklist and guide** (press `J`, or `/nut checklist` and
  `/nut guide`): a live checklist of what a run needs from your inventory
  (Goblin Egg, robot parts or a Precursor Apparatus, Jungle Key, Mole pet)
  plus the recommended gear, and a full guide to fast runs: lobby choice,
  setting up tunnels and routes between the crystals, each crystal step by
  step, and killing Bal with Wither Cloak, Terminator and Terror armor.
  Put your own guide in `config/nucleus/guide.txt` to replace it.
- **Speedrun timer** with automatic splits, a splits HUD and full run history.
  It starts at the first crystal you pick up and ends on the 5th placement,
  then waits for the next run's first crystal (or start it by hand with
  `/nut start` or a key). Crystals you already have are skipped, and a run
  survives a warp out if you're back within a minute (setting).
- **Temple waypoints** (hotkey) for the jungle etherwarp and cheese, and
  custom waypoints per lobby that come back when you rejoin.
- **Bal timer**: counts down to Bal's respawn after a kill, yours or one you see happen in Khazad-dûm, then shows READY for 30 seconds and "unknown" after that, since someone else may have killed him.
- **Lobby day** display ("Day 17 / 35": lobbies lock on day 19 and shut
  down by day 35) that also says when the lobby is old, already visited,
  locked or closing, plus a warning on joining such a lobby.
- **Alerts** for the wrong pet or running low on tools, and a tools/hour
  tracker.
- Fun **achievements** to keep you on the grind.

The wheel itself always looks the same. The item icons on it use Hypixel's
own item models, so they show the real items when you accept Hypixel's
server resource pack, and plain paper without it (Quick Claw and Jade Dye are
heads and always look right).

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.19.5 or newer for
   **Minecraft 26.2**.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for 26.2 in your
   `mods` folder.
3. Put `NUT-mc26.2-<version>.jar` in your `mods` folder. Get it
   from the Releases page, or from the "Artifacts" of a build in the Actions
   tab for test builds.
4. Needs Java 25 (the Minecraft launcher ships it).

## Commands

| Command | What it does |
|---|---|
| `/nut` (or `/nut settings`) | Open the settings |
| `/nut setup` | Quick setup: when you farm tools, robot parts or apparatus, Goblin Egg and prices in one small window (also a button in the settings) |
| `/nut help` | List the commands in chat |
| `/nut runs` | Run History (every run, sortable) |
| `/nut stats` | All-time, recent and today's run stats in chat |
| `/nut lobby` | Runs in this lobby so far |
| `/nut checklist` | Pre-run checklist (also the `J` key) |
| `/nut guide` | Guide to fast Nucleus runs and routes |
| `/nut wheelstats` | Wheel Stats (spins, biggest win, latest spins) |
| `/nut rng` | Your Crystal Nucleus RNG meter: selected drop, XP, runs and hours left, current odds boost |
| `/nut cost [runs]` | What that many runs cost at today's prices, what to bring, and the expected loot, profit and time from your past runs (no number: what's left of today's run goal) |
| `/nut session` (or `/nut drops`) | Every drop this session or all time: amount, drop rate, value, luck vs. the official odds; set your own prices |
| `/nut profit reset` | Start a new session for the profit HUD |
| `/nut start` | Start (or restart) the run timer by hand |
| `/nut stop` | Cancel the current run |
| `/nut safe [on\|off]` | Toggle SAFE MODE (blocks every `/warp` except `/warp nucleus`); says whether it's now on or off |
| `/nut waypoints [on\|off]` | Open the waypoint settings, or show/hide all waypoints at once |
| `/nut alerts [on\|off]` | Open the HUD page (where the bad lobby alert is), or turn all alerts on/off at once |
| `/nut hud` | Move and resize the HUD elements (right-click one for its settings) |
| `/nut wheel` | Jackpot wheel settings |
| `/nut sounds` | The run sound (on the Run timer page) |
| `/nut timer` | Run timer settings |
| `/nut themes` | Menu themes and holiday effects |
| `/nut achievements` | Your achievements |
| `/nut sync` | Take your run count from Hypixel's achievement menu |
| `/nut debug` | What the mod sees right now (for bug reports) |
| `/nut debug unlockThemes` | Testing: open every menu theme until the game closes |
| `/nut debug alloy` | Testing: show how the Divan's Alloy wheel pop-up item draws, and play the pop-up |
| `/nut debug season <name\|auto>` | Testing: preview a seasonal look |

Hotkeys (change or clear them in `/nut` or in Controls, under "NUT - Nucleus
Utilities"): **G** places the temple waypoints, **H** a custom waypoint, **J**
opens the run checklist and guide. "Remove last custom waypoint", "Quick-spin
the wheel" and "Start run timer by hand" have no key by default. Quick-spin
jumps the wheel to its last second, and during the reveal it skips the rest.

## Development

- `dev` is where work happens; every push builds a test jar in the Actions
  tab. `main` only gets tested versions.
- Release: set `version=` in `gradle.properties`, add a matching
  `## <version>` section to CHANGELOG.md and merge into `main`. Then go to
  Actions → release → Run workflow on `main`. The workflow builds the jar,
  tags main with the version (e.g. `3.0.0`) and publishes the GitHub
  Release, using that CHANGELOG section as the notes.
- Build locally with `./gradlew build` (Java 25). The jar lands in
  `build/libs/`. The build also runs the tests (`./gradlew test` for just
  those); GitHub runs the same build on every push.
- Tests live in `src/test/java` and cover the chat parsers, loot pricing and
  settings migrations. When Hypixel changes a chat line, add the new wording
  as a test case first.
- Errors the mod recovers from go through `NucleusLog.ignored(ex)`, which
  logs once per code location. Use it instead of an empty `catch`.
- Settings changes that need a one-time fix for existing users: raise
  `CONFIG_VERSION` in `NucleusConfig` and add the next numbered step to
  `migrate()`.
- Code layout: one package per feature under `com.nucleus.client`:
  `hollows` (zone, lobby and crystal detection, alerts, NPC highlights, SAFE
  MODE), `runs` (run timer, Run History, profit and prices, checklist and
  guide), `bal`, `divan`, `waypoints`, `jackpot` (the wheel), `sound` (synth
  and audio output), `rngdle`, `achievements`, `settings` (the settings
  screen: section builders layered on `SettingsTabs`, put together per tab
  in `SettingsScreen`), `ui` (shared widgets, menu
  theme and title) and `mixin`. The entry point, commands, keybinds and chat
  helpers sit at the top. Saved settings and runs are in `com.nucleus`.
- Changes per version: [CHANGELOG.md](CHANGELOG.md). Ideas and planned
  changes: [ROADMAP.md](ROADMAP.md).

## Troubleshooting

If a feature stops working, look in `.minecraft/logs/latest.log` for lines
with "Recovered from an error at". They name the spot in the code that failed;
include them when reporting a bug.

## Hypixel rules

This mod only shows information and plays sounds. It never clicks, moves,
aims, sends chat or commands for you, and it doesn't change how your client
talks to the server. It never reveals what the game hides: no outlines or
lines through walls on players, mobs, NPCs or hidden loot.

- Waypoints can show through walls, because they mark spots you found or
  worked out yourself.
- The Divan chest locator works out the chest from the Metal Detector's
  distance readings (what the game tells you), like a waypoint. Its line from
  the crosshair and through-walls box are on by default; both can be turned
  off in Crystals → Jade. The locator itself is off by default. It plays a
  sound (your choice) once it has found the chest.
- Quest NPC highlights (Yolkar, Professor Robot, the Keepers, the Door
  Guardians) are off by default and have no lines. When on, their boxes
  show through walls, since every player knows where these NPCs stand; turn
  that off with "NPC boxes through walls".
- Temple waypoints are placed by hotkey by default. The automatic mode
  (detecting the Door Guardians) is off by default.
- "Mute metal detector" only stops the ding from playing in your own sound
  engine; server packets are handled normally.

Using any mod on Hypixel is at your own risk. See Hypixel's
[Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962/).

## History

NUT started in September 2026 as a fork of **Mado's Nucleus Utilities**
(CC0): temple waypoints, a Bal timer, the jackpot wheel, a basic run timer
and achievements, configured with `/madobrick`.

Since then it has been audited (no malware), rebuilt and grown into its own
mod under **XReap3r** ([Rxap3r](https://github.com/Rxap3r)). The main steps:

- **3.0.0** (2026-12-18): new name (NUT), Minecraft 26.2, rule-safe
  features, clearer settings with hover help, the run checklist and guide,
  profit tracking (profit HUD, drops page, your own prices, Run History
  summary and CSV export), wheel stats, themes and sound packs, the HUD
  editor, shortcut commands and holiday effects.
- **3.1.0** (2026-12-20): a run timer that starts at the first crystal and
  survives warping out, skips crystals you already have and flags
  impossible runs; coins per hour that counts tool farming; a clearer Divan
  chest locator (line, through walls, found sound); fairer wheel power,
  luck and border hovers; tidier settings in 12 sections, with a tab for
  each crystal.
- **3.1.1** (2026-12-22): wheel themes, a choice of bazaar prices, the cost
  of N runs, a folder for your own sounds, sharper text, and fixes for the
  RNG meter, the run timer and the item pop-ups.
- **3.1.2** (2026-12-22): the wheel lands on the best drop and shows its own
  price, the Bal timer starts on kills you only see, tool farming time can
  go on the run timer, and the timer catches a quick first crystal.
- **3.1.3** (2026-12-23): Quick setup (`/nut setup`), tool farming is two
  choices instead of three, and settings have the same name in every menu.
- **3.1.4** (2026-12-24): the timer adds your first crystal's usual time,
  tool farming goes by your last full set, a "Give key" split, "Time in
  runs" in Run History, switches to hide crystal and "can't break blocks"
  messages, every hotkey in the settings, and the Divan locator no longer
  marks other chests.

Every change since 3.0.0 is listed in [CHANGELOG.md](CHANGELOG.md), and the
full dated record is the repository's commit history.

## License

Licensed under the GNU Lesser General Public License v3.0 or later (see
`LICENSE`). The original fork was released under CC0. The Mines of Divan
metal-detector solver is ported from [SkyHanni](https://github.com/hannibal002/SkyHanni)
(LGPL) and [NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates)
(LGPL-3.0), which is why the mod as a whole is LGPL.
