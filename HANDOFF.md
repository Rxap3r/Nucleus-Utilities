# Handoff: where the project stands

Last updated 2026-12-24. Read CLAUDE.md first (rules, build, workflow);
this file is the current state on top of it. Update or trim it when the
state changes, so it never misleads.

## Branches and releases

- `dev` holds the newest work and is normally ahead of `main`; never
  sync it to `main` (CLAUDE.md rule). When this repository started
  (2026-12-22) both held the same commit, with the unreleased 3.1.1 work.
- 3.0.0 and 3.1.0 came out before this repository, so they have no tag,
  release page or PR here.
- **3.1.3 is released** (2026-12-23, PR 3); the release page, jar and notes
  were checked.
- **3.1.4 is in the works on `dev`**: see the next section. The last test
  build is commit 8d06d15 (run 51476959836). Its jar is still named 3.1.3:
  raise `version=` and date the CHANGELOG section at the release.
- Test builds for the owner are the CI artifact links:
  `https://github.com/Rxap3r/Nucleus-Utilities/actions/runs/<run>/artifacts/<id>`
  (get the id with
  `gh api repos/Rxap3r/Nucleus-Utilities/actions/runs/<run>/artifacts --jq '.artifacts[0].id'`).
  Artifact downloads are blocked in cloud sessions; just give the link.

## What 3.1.0 contains (all on dev, see CHANGELOG for details)

- Settings regrouped into 12 sections across 5 tabs, then a **Crystals**
  page with one tab per crystal (see "Settings layout" below).
- Run timer: starts at the first crystal pickup; survives warping out
  (setting "Leaving the Hollows": keep timing 1 min / pause 1 min / end);
  remembers crystals already held or placed across lobbies
  (`runs/CrystalMemory`); flags impossible runs.
- Coins per hour counts Scavenged tool farming time (measured, or the
  player's own set time) — the owner called this important.
- Divan chest locator: line from the crosshair and box through walls (on by
  default, the owner's rule decision), a sound when the chest is found
  (choice of sound or own .wav file, its own volume slider, plays on the first marker),
  hide the Metal Detector "You found..." and "PICK IT UP!" chat lines, metal detector mute with a 2 s grace.
- Quest NPC boxes through walls (own switch, on; the NPC boxes themselves
  stay off by default). Never lines to NPCs.
- Divan's Alloy wheel win shows the real item (from the inventory, else a
  netherite stand-in).
- Wheel power/luck rolls follow the drop; more varied border hovers.
- Lucky roll mini-game off by default for new installs (no migration).
- Profit: costs, all-time drops page, own prices; HUD editor fixes;
  shortcut commands (`/nut waypoints`, `alerts`, `wheel`, `sounds`,
  `timer`, `themes`, `achievements`).
- Guide: armadillo cheese for the Jungle Temple, written from the owner's
  own steps (two Autopet rules on rod cast, cast to clip through each of
  the wall's two blocks).
- Drops page Luck view (`runs/BundleOdds`, `DropsScreen.renderLuck`): got
  vs expected from the wiki's bundle weights; rolls per bundle Auto
  (measured after 20 runs, 20 until then) or picked.
- README has a History section: fork of Mado's mod, rebuilt under XReap3r.
  Keep that credit.

## Settings layout (current)

Sidebar order: Run (Run timer with the run sounds, Run History, HUD, Run settings:
leaving a lobby and SAFE MODE), Hollows (Crystals with a General tab for the quest NPCs, Waypoints), Jackpot wheel (Jackpot
wheel), Look & Extras (Themes, Extras), Achievements.
Choices with more than two options are drop-downs (owner's wish):
`SettingsTabs.dropdownButton` + `dropdownList`, one open at a time
(`openDropdown`). Right-click in the HUD editor opens that HUD's settings
(`MoveHudScreen.settingsOf`). "Hide HUDs in menus" and "Hide HUDs on the player list" (Tab held) wrap the info HUDs in
`NucleusClient.hiddenInMenus`.
Sounds live with their feature (owner's rule): wheel volume and sound
packs on the Jackpot wheel page, lucky roll volume with the mini-game,
"Ignore Minecraft volume sliders" and achievement volume in Extras
("Sounds of the whole mod"), each run step's own sound on its tab.

- Crystals (`FeaturesTab.buildCrystalsSection`): a row of five tabs, open
  one in `SettingsTabs.crystalTab` (0 Jade, 1 Amber, 2 Amethyst,
  3 Sapphire, 4 Topaz; names, areas, colours in `CRYSTAL_*`). Rows come
  from `buildJadeRows`, `buildAmberRows`, `buildTempleRows` (WaypointsTab),
  `buildSapphireRows`, `buildTopazRows`. Each ends with that crystal's
  run-step sound (`addTriggerRow`, now in `SettingsTabs`). Scroll is kept
  per crystal (`sectionKey` 20-24 of the Hollows tab).
- Shortcuts can name a crystal: `Shortcut(tab, section, crystal)`;
  `SettingsScreen.open(tab, section, crystal)`.
- Waypoints page holds custom waypoints plus how all waypoints look
  (through walls, dimming, labels, outline).
- Amber and Sapphire tabs are short; new features for those crystals go
  there.

## In 3.1.4 (on `dev`), not yet checked in game

Tests pass, and each was tried in a test world with made-up chat lines.

1. **Hotkeys**: all six are in `/nut` and in Minecraft's Controls under one
   name, each with a Clear button (`SettingsTabs.keyRow`,
   `HotkeyRowsTest`).
2. **Hide crystal messages in chat** (`hollows/CrystalChat`, off by
   default). Hypixel's wording for clicking a spot whose crystal is missing
   or already placed isn't confirmed: `NOT_YET` is a broad guess. When the
   real line is known, add it to `CrystalChatTest`.
   **Hide "can't break blocks" messages** (`ChatLines.isNoBreakLine`, off
   by default) is newer than the last test build. The wording is confirmed
   from a real chat line; its settings row has no screenshot yet.
   **"Give key" split** (id `key`, off by default) goes by the Door
   Guardian's chat line (`ChatLines.isKeyHandIn`); check that it ticks off
   in game. "Give egg" is off for new installs only
   (`SpeedrunStore.keepEggSplit`). Also newer than the last test build.
   **Time per tool set = the last full set** on the run timer, the middle
   one of the last 5 for coins per hour (`divan/ToolSetClock`,
   `SpeedrunStore.toolSetTimes`), the old average only until one is timed.
   Farming in the Jade split is saved with the run (`jadeFarmMs`) and taken
   off Jade's usual time. "Times with tools" is removed; check Run History's
   bottom buttons and its seven stat tiles ("TIME IN RUNS" is new) on a
   screenshot. Check it in
   game with tools farmed before and during a run, and the settings row
   ("Use last set") on a screenshot. Also newer than the last test build.
3. **First crystal's time** (`runs/FirstCrystal`, `RunRecord.firstMs`, on by
   default): the usual time from the newest 10 runs, after 3 of them.
   Only Amethyst's starting value (0:25) comes from the owner; the others
   are estimates the owner agreed to. A run that starts with Jade shows one
   chat line for the tool farming and Jade's own time
   (`FirstCrystal.addedLine`); newer than the last test build. Check that the best time starts
   fresh and comes back when the setting is off.
4. **Divan locator** (`DivanDetectorSolver.couldBeTreasure`): a Great
   Explorer chest nearby must not take the marker, and the real chest must
   still be marked when close.

Decided: the three temple waypoints stay as they are. Moving Waypoint 1
and adding a fourth was discussed; Waypoint 1 turned out to be reachable
from the entrance.

No Modrinth release: releases stay on GitHub (ROADMAP "Decided: no
Modrinth release").

## In 3.1.3, not yet checked in game

Checked on screenshots and with made-up chat lines only.

1. **Tool farming**: "Beforehand" adds the time per tool set at the Jade
   pickup; a run that starts with Jade starts with it (details below).
2. **Quick setup** (`/nut setup`, `settings/QuickSetupScreen`): the choices,
   and the cost of a run with live prices.
3. **"RNG meter synced" chat line** (`RngMeter.syncLine`).

## In 3.1.2, not yet checked in game

It was released with the tests passing but without a try in game, so start
here when something is reported. No screenshots were taken either.

1. **Run timer start** (`RunStart.ignorePickup`): a pickup line with a
   counter, "CRYSTAL FOUND (1/5)", now starts a run even within 30 s of
   the last one; lines without a counter are still ignored then. Reported
   as "Sapphire didn't start the timer, Amber did"; the 30 s rule is the
   likely cause, not proven from a log. If it happens again, look for
   "Speedrun: ignored a crystal pickup line" in latest.log. Also check
   that loot lines don't start a run again.
2. **Tool farming** (reworked in 3.1.3; `runToolTime`: before /
   during, default during): "before" adds the time per tool set at the Jade
   pickup, and a run that starts with Jade starts with it either way
   (`SpeedrunManager.onJade`, `farmedAtJade`). Played through with made-up
   chat lines, not on Hypixel. A run that starts with Jade already in hand
   from earlier adds nothing.
3. **"Give tool" is no split any more** (still in `NAMES` for old runs).
   Jade's average in `/nut stats` mixes old and new runs.
4. **No double counting of tools farmed during a run** (`toolsInRun`, seen
   from pickups while the timer runs).
5. **Bal timer on a kill you only see** (`BalWatch.goneInView`,
   `shrinking`): in Khazad-dum, within 40 blocks, in view in the last 3 s.
   Check that the minute still fits when only the vanishing was seen.
6. **Wheel**: lands on the best drop (`DropType.beats`) and shows that
   drop's own price (`DropPrices.amountOf`). Drops under 1M always show
   MAX LOSE; the owner is fine with that. Older spins in the wheel stats
   keep the bundle's value.
7. **Missing Pet widget message** only in the Crystal Hollows (`PetAlert`).
8. **Screenshot to take**: the wheel reveal ("2x Precious Pearl").

## In 3.1.1, not yet checked in game

1. **Sounds folder** (Look & Extras → Sounds of the whole mod, config
   `soundsFolder`): once set, every custom sound file row shows a
   drop-down of its .wav files (`SettingsTabs.soundFileRow`). Checked on
   screenshots; the folder picker window itself only works in game.
2. **Guide**: armadillo cheese now starts "at Waypoint 3" (owner's
   suggestion). Ask the owner whether WP3 is exactly the corner.

3. **Bal timer** (owner: "it only really works if I'm the only one in
   the lobby"): READY lasts 30 s after the countdown, then "unknown";
   out of sight the state line goes "unknown" once a death it saw is
   older than a respawn + 30 s. Owner said 15, 20 or 30 s; 30 picked,
   easy to change. Not checked on screen (HUD only shows in the Hollows).

4. **Bazaar price choice** (Run → Run settings → Bazaar prices, config
   `lootPriceMode` sellOffer/instaSell, `costPriceMode` instaBuy/buyOrder):
   loot at sell offer or the best buy order, run costs at insta-buy or
   the best buy order. Checked on screenshots; the buy-order prices only
   load with live bazaar data, so the numbers need checking in game.
5. **`/nut cost [runs]`** and the cost line under the run goal slider.
   Checked on screenshots with made-up prices and runs; real prices and
   Run History need checking in game.
6. **RNG meter tile in Run History and the sync reminder** (every 50
   runs without a menu sync). Tile checked on a screenshot with made-up
   data; the reminder only shows after real runs.
7. **Wheel themes** (Jackpot wheel → Look → Wheel theme, config
   `wheelTheme`, `jackpot/WheelSkin`). Checked on screenshots with
   Casino, Precursor, Nucleus and Khazad-dûm in a test world (themed fire
   seen on Nucleus and Precursor); needs a
   look in game on a real win and on a slow PC (the recolour runs once
   per theme on a background thread; its time is not measured yet).

## Code review (done for 3.1.1)

The review of 3.1.0..dev is done (2026-12-22). All fixes are on `dev`,
one commit per kind of change, each saying what changed and what was
removed. To undo one: `git revert <commit>`.

- `9fc4bf0` Fix free run costs and the wheel recolour freeze
- `9d5dfd1` Stop recounting achievements and re-sorting runs every frame
- `0ae42b5` Remove code that nothing uses
- `b8472f6` Remove 197 unused import lines
- `282d5fe` Write shared code once instead of copying it
- `17dd39e` Log the ten errors that were swallowed silently
- `700f1d7` Fix distorted 8-bit .wav sounds and the dye sound's freeze
- `0e3159a` Only watch the inventory for quest trades in the Crystal Hollows

Of the inherited code, this was read: everything that runs every tick,
the HUDs, the mixins, the sound output and the wheel's drawing. Not read
in full: the lucky roll mini-game (`rngdle`), the wheel's physics and
music, most of the achievements and the older parts of the settings
pages. Those were only scanned for unused code and swallowed errors.
Checked with the tests and one headless run (HUD box, themed wheel,
settings page). Not checked in game: the 8-bit .wav fix and the dye sound.

After the release (owner to decide, see ROADMAP "Code structure"):
moving files into clearer folders.

Other open points:

- The owner noticed nothing odd while testing a0225d1. The review's
  commits came after that build.
- Bad lobby alert on a rejoin: owner still has to check it.
- Ask the owner whether the settings need tidying after this batch
  (CLAUDE.md "Keep the settings tidy").

## Checked in game by the owner

2026-12-21, build 7e2f76d: RNG meter kept across restarts; the timer no
longer starts itself after a run (Hoppity egg lines and pickups right
after a finish are ignored; 3.1.2 loosened that, see above); own run cost prices in Run settings with the
Goblin Egg switch and "+ egg" labels; first crystal and tool farming time
in Run History (removed in 3.1.4).

2026-12-20, build 23fc00b: the 3D item pop-ups draw again (Divan's
Alloy shows on the wheel; real cause was 26.2's reversed depth in
`ItemPopup.render`), and "Hide NPC dialogue in chat" works.

2026-12-20: wrong pet alert after a warp/rejoin is fixed (owner
confirmed). Mod description shows in Mod Menu; not on Modrinth since NUT
isn't listed there (expected).

2026-12-20, build 8808c49: /nut stats spacing and alignment, new mod
icon, guide (loot section), lower settings title, hide-finds also hiding
"PICK IT UP!", chest found sound volume slider and own .wav, the Sound
button on each run step, metal detector mute grace, Crystals page (one
tab per crystal), RNG meter sync from the RNG menu, drops page Luck view,
Run settings page, run goal HUD (counts today's runs right), lobby day
HUD "Day N / 35", HUD page groups, wrong pet alert without the 5-crystal
wait. Earlier: chest box through walls, Browse... no longer freezes, the
chest sound and "You found" hiding.

Nothing can be tested on Hypixel from a cloud session.

Settings rule (owner's): one crystal's settings stay on its tab even when
they show on screen; the HUD page holds whole-run or lobby things.

## Open questions to the owner

- "Give egg": still a split. Should it go too, like "Give tool"?
- Per-trigger sounds (a different sound per run step): owner says keep
  it on the roadmap.
- Optional grey line on the HUD page pointing to the Bal and Terror
  stacks HUDs: owner wants to come back to it later.

## Ideas on the roadmap (not started)

- RNG meter tracker: built (`runs/RngMeter`). The owner confirmed the
  menu sync works. The owner keeps no drop selected while saving XP, so
  there's a goal drop (`CONFIG.rngGoal`, Run → HUD), a chat note once the
  stored XP is enough, and an own HUD (`runs/RngHud`, off by default).
  XP per run is measured between two syncs (`rngXpAtSync`,
  `rngXpPerRun`, 1,000-2,000 accepted) for shard boosts.
  Goal, chat note, HUD and the per-run measurement are untested in game.
- Tool set time: now farming time per 4 tools picked up
  (`toolFarmTools`, `toolFarmToolMs`); the old per-set count was wrong.
- Ongoing: after bigger changes, ask whether the settings need tidying.

## Session tips

- JDK in the cloud container: `/usr/lib/jvm/java-25-openjdk-amd64`. Some
  containers have no Java 25 at all: `apt-get install -y
  openjdk-25-jdk-headless` fixes it.
- The build needs maven.fabricmc.net and the Mojang hosts. The Default
  environment blocks them (HTTP 403): use an environment that allows them.
- Headless screenshots: the DevShots recipe in CLAUDE.md works. Scroll a
  settings page with `screen.mouseScrolled(width/2, height/2, 0, -N)`;
  open a crystal tab with `SettingsScreen.open(Tab.HOLLOWS, 0, crystal)`.
