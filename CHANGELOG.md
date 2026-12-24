# Changelog

## 3.1.4 (2026-12-24)

### For players
- **The Divan chest locator no longer locks onto other chests.** Any chest
  within 5 blocks counted as the treasure, like a Great Explorer chest you
  mined free, and it stayed marked. Now the detector's distance has to fit
  the chest, and a wrong one is dropped at the next reading.
- **Every hotkey is in the settings and in Minecraft's Controls**, with the
  same name in both. New in the settings: "Start run timer by hand" (Run →
  Run timer) and "Run checklist and guide" (Run → Run settings).
- **Time for the first crystal** (new, on by default; Run → Run timer, "Add
  time for the first crystal"). The timer starts when you pick up your first
  crystal, so the time that crystal took was missing. Now it's added: your
  usual time for it, from your newest 10 runs where it wasn't first. Until
  you have 3 of those it's 0:25 for Amethyst and Sapphire, 0:30 for Amber
  and Topaz, and 0:20 for Jade on top of the tool farming. A run that
  starts with Jade says both in one chat line, with the total. Tools
  you farm during a run are timed and taken off Jade's usual time.
- **Best times start fresh with it**, because these runs are longer: runs
  with and without the added time are only compared with their own kind.
  Older runs stay in Run History, and switching the setting off brings the
  old bests back. Achievements still go by the run without the added time.
- **Hide crystal messages in chat** (new, off by default; Hollows →
  Crystals → General): hides the "CRYSTAL FOUND (x/5)" box, "You placed
  the ... Crystal!", "Keep exploring the Crystal Hollows...", the line for a
  crystal you haven't found or already placed, and the mod's own "Crystals
  placed x/5". The loot bundle always shows, and the timer still counts.
- **Hide "can't break blocks" messages** (new, off by default; Hollows →
  Crystals → General): hides "A magical force surrounding this area
  prevents you from breaking blocks!", like in the Nucleus or at the
  Jungle Temple.
- **"Give key" split** (new, off by default; Run → Run timer): ticks off
  when the Door Guardian takes your Jungle Key, so the Amethyst split shows
  your time inside the temple.
- **The "Give egg" split is off by default for new players.** If you
  already use the mod, it stays the way you had it.
- **The time per tool set is your last full set now**, not an all-time
  average, so it follows you as you get faster. It counts your time in the
  Mines of Divan up to the fourth tool, during a run too. A time you typed
  in yourself still comes first; "Use last set" clears it. Coins per hour
  uses the middle one of your last 5 sets, so one odd set doesn't move it.
- **"Times with tools" is gone** (Run timer and Run History). "Tool
  farming" does its job: "Beforehand" puts that time on the timer, and
  tools farmed during a run are in the time already.
- **One best time when you farm during the run.** A run that starts with
  Jade no longer shows a separate "Best with farming" then; "Beforehand"
  still has it.
- **"Time in runs"** (new, in Run History next to the average time, and in
  `/nut stats`): the time of every saved run added up, like "50h 12m".
- **The run guide uses the new name "Robot hand-in"** for that setting.
- **Clear button next to every hotkey in the settings**: one click and no
  key does it anymore. An empty hotkey says "not set".
- **Hotkey buttons show "> press a key <" while they wait for a key.** The
  waypoint ones didn't.
- **"Remove waypoints" on the Amethyst tab only removes the temple
  waypoints.** It was called "Clear" and also deleted your own waypoints.
  "Set now" next to it is now "Place now".

### Code
- `SettingsTabs.keyRow` builds every hotkey row; `listeningFor` replaces
  the four separate flags and key handlers. Names come from the lang file.
- `DivanDetectorSolver.couldBeTreasure` checks a nearby chest block against
  the newest reading.
- `runs/FirstCrystal` works out the added time (`RunRecord.firstMs`);
  `SpeedrunStore.comparable` says which runs share the best times.
- `hollows/CrystalChat` decides which lines are crystal messages; the found
  block is told from the loot bundle by its border colour.
- `divan/ToolSetClock` times each full tool set; `SpeedrunStore` keeps the
  last five (`toolSetTimes`). `RunRecord.jadeFarmMs` holds the farming in a
  run's Jade split. `runTimesWithTools` is removed.
- The `key` split goes by `ChatLines.isKeyHandIn`; `keepEggSplit` keeps
  "Give egg" on for older saves. `ChatLines.isNoBreakLine` finds the
  "can't break blocks" line.
- `HotkeyRowsTest`: every hotkey is registered, named and has a row.

## 3.1.3 (2026-12-23)

### For players
- **Quick setup** (new, `/nut setup` or the button at the bottom of the
  settings): the core settings in one small window. Pick when you farm
  your tools (beforehand or during the run), what you
  give Professor Robot (six parts or a Precursor Apparatus), whether you
  buy the Goblin Egg, and which prices count. It shows what one run costs
  you with those choices. They're the same settings as on the full pages.
- **Tool farming: two choices instead of three** (Run → Run timer, or
  Quick setup). "Beforehand" adds your time per tool set to the timer when
  you pick up the Jade Crystal. "During the run" adds nothing, because
  that time is on the timer already. If Jade is your first crystal, the
  timer starts with your time per tool set either way. "Time I just
  farmed" and "My time per tool set" are now "Beforehand"; "Don't add any"
  is now "During the run". Tools farmed during a run no longer count
  twice.
- **The same setting has the same name in every menu**: "Robot hand-in"
  (it had three names), "Goblin Egg", "Pay run costs at", "Value loot at",
  "Tool farming", "Time per tool set" and "Times with tools" (was "Add
  tool farming to run times").
- **The split list on the Run timer page has its own heading.**
- **The "RNG meter synced" chat line says what its numbers mean**, e.g.
  "Divan's Alloy 17% stored • 751 runs left". The percentage is the XP you
  have stored; the runs left also count your extra XP per run.

### Code
- `runToolTime` is "before" or "during" (config version 5 moves the old
  values); `SpeedrunManager.onJade` adds the time, and
  `RunRecord.farmedAtJade` says it came mid-run. `ToolPool` no longer
  measures time.
- `settings/SettingNames`: names of settings shown in more than one menu.
- `settings/QuickSetupScreen`: writes the existing config fields, no new
  ones.
- `RngMeter.syncLine` writes that chat line; the HUDs keep the short
  `hudLine`.

## 3.1.2 (2026-12-22)

### For players
- **The README and every release page now start with what you need**:
  Minecraft version, mod loader (Fabric), Fabric Loader, Fabric API and
  Java. The release title names the Minecraft version too.
- **The jackpot wheel always lands on the best drop of the bundle.** With
  two wheel drops in one bundle, the last one listed won, so a Divan
  Fragment could hide a Quick Claw. The order is Jade Dye, Divan's Alloy,
  Quick Claw, Precious Pearl, Jaderald, Flawless Gemstone, Gemstone
  Mixture, Divan Fragment.
- **The run timer starts even when the next crystal comes quickly.** It
  ignored every pickup in the 30 seconds after a run, so a fast Sapphire
  was skipped and the timer only started at the second crystal. The real
  "CRYSTAL FOUND (1/5)" message now always counts.
- **Crystals named on a separate chat line are remembered**, so a run
  started later doesn't wait for a crystal you already have.
- **The Bal timer also starts when someone else kills Bal.** If you're in
  Khazad-dûm and see him die or vanish, the countdown starts even without
  the kill message in your chat. He has to be in view, within 40 blocks.
- **The wheel shows what the drop itself is worth.** It used to show the
  value of the whole loot bundle under the drop's name, which looked like
  that drop's price. With more than one of it, the name says how many
  ("2x Precious Pearl") and the coins count all of them. The whole
  bundle's value is still in Run History and the profit HUD.
- **Achievements:** "the guy" (share a lobby with XReap3r) is now called
  "The GOAT"; if you had it, you keep it. "Is that... him?" is gone.
- **The "no Pet tab widget found" message only shows in the Crystal
  Hollows.** It could show on other islands too, or while the tab list
  was still loading. Now the mod has to be sure you're in the Hollows and
  the widget has to be missing for 5 seconds.
- **Farming tools during the run now counts right.** That time is on the
  run timer already, but coins per hour and "Add tool farming to run
  times" still added a whole tool set on top. The mod now sees which tools
  you pick up while the timer runs and only adds time for the ones you
  farmed beforehand. No setting needed, and mixing both works. Extra tools
  from one run count for the next. The finish line says how many of the
  four were farmed during runs. Runs from before this version keep the
  full set.
- **"Give tool" is no longer a split.** Handing in the Scavenged tools
  isn't timed any more, only getting the Jade Crystal is. The timer could
  sit on "Give tool" at the start of a run. Older runs still list it, and
  Jade's average in `/nut stats` mixes old and new runs.
- **Tool farming on the timer** (new, Run → Run timer; nothing is added by
  default): the timer starts at the first crystal with your tool farming
  time already on it. Choose "Time I just farmed" (measured right before
  the run) or "My time per tool set" (from the Mines of Divan settings).
  Runs like that are marked "with farming" in Run History, list the
  farming time, and have their own best time.

### Code
- `ToolPool` tracks farmed tools and time until a run uses them (tested);
  `RunRecord.farmedMs` is the part put on the timer, `farmedIsSetTime`
  says it was the set time. Config `runToolTime` (version 4).
- `RunRecord.toolsInRun` (0 to 4) and `preparedMs`; `Scavenger.takeRunTools`
  hands a finished run its tools; `RunProfit.toolMsPerRun(runs)` scales the
  set time by the share farmed beforehand.
- The release workflow fills that table from `gradle.properties`.

## 3.1.1 (2026-12-22)

### For players
- **The RNG meter remembers where it was after you restart the game.**
  Its stored XP, selected drop and measured XP per run were saved but
  never read back, so after every login you had to open the RNG Meter
  menu again. Open it once and the mod keeps counting from there.
- **Coins per hour keeps your measured tool farming time after a
  restart** (same bug: it was saved but never read back).
- **The 3D item pop-ups show again** (wheel wins and the dye
  celebration). Since the Minecraft 26.2 update they drew nothing at all:
  26.2 changed how depth works, and the pop-up still prepared the screen
  the old way. This is why the Divan's Alloy win had no pop-up.
- **The pop-up also checks that the item really shows** before drawing
  it. If a model would draw as nothing, it uses the item's inventory
  look, or else a stand-in ingot named Divan's Alloy. New testing command
  `/nut debug alloy` shows how the Alloy item draws and plays the pop-up.
- **The run timer no longer starts again right after a run.** A chat line
  around the loot looked like a crystal pickup and started the next run
  at once. Pickup lines in the 30 seconds after a run ends, or right next
  to bundle loot, are now ignored, so the timer waits for the next run's
  real first crystal.
- **Guide: the armadillo cheese starts at Waypoint 3**, which lands on
  the same spot in every lobby.
- **Guide: Heart of the Mountain.** One line under Miner's Blessing: no
  other perk adds loot; mining speed and the Mole perk only help on the
  setup run and on Jade.
- **Your own run cost prices** (Run → Run settings → Run costs, next to
  the "I hand in a Precursor Apparatus" switch): the Jungle Key,
  the six robot parts (one box for all six) and the Precursor Apparatus
  each get a price box. Leave it empty to use the bazaar price (shown in
  the box), or type what you really paid (a buy order, or bought when it
  was cheaper): 2.5m, 750k or 2,500,000. New runs use it; past runs keep
  their cost.
- **Choose which bazaar price counts** (new, Run → Run settings →
  Bazaar prices). "Value loot at": *Sell offer* (what listing it earns,
  as before) or *Sell instantly* (the best buy order, what selling right
  away earns). "Pay run costs at": *Instant-buy* (as before) or *Buy
  order* (cheaper, if you order and wait). Profit, coins per hour, Run
  History and the wheel follow them. Auction items keep the lowest BIN,
  your own prices still win, and nothing changes until you pick
  something else. New runs use it; past runs keep their values.
- **What do N runs cost?** (new) `/nut cost 100` says what 100 runs cost
  at today's prices (your own prices first, the Goblin Egg when it
  counts), what to bring (100 Jungle Keys, 100 of each robot part...),
  and the expected loot, profit and time from your past runs. `/nut cost`
  alone uses what's left of today's run goal. The run goal (HUD page)
  shows the cost of your goal under its slider.
- **Wheel themes** (new, Jackpot wheel → Look → Wheel theme): the
  wheel's rim, pegs, glow and background take a theme's colours, e.g.
  cyan for Precursor Remnants, lava orange for Khazad-dûm, silver with
  one peg per crystal colour for Nucleus. The fire on a fast spin
  matches too: blue for Precursor, pink for Fairy Grotto, green for
  Goblin, gold for Divan, all five crystal colours for Nucleus (the rest
  keep the classic orange). It follows your menu theme by
  default, or pick any theme you have unlocked on its own. The slices
  keep their colours, so every drop still looks the same. Space keeps
  the classic gold.
- **RNG meter tile in Run History** (new): next to the other tiles, how
  far your goal or selected drop is (31%), its name and the runs left;
  READY once you have enough XP.
- **Sharper text in the mod's screens.** Text that was shrunk or grown to
  fit (Run History and Wheel Stats tiles, the drops page footer, the
  achievement tier tags) and the settings screen's zoom on wide screens
  are now drawn on whole screen pixels, so letters and digits no longer
  run into each other. A narrow tile shows a shorter note ("688 runs
  left"). The settings zoom is 1.25x on GUI scale 4, 1.33x on 3, and off
  on 2, where no in-between size is sharp.
- **HUD sizes snap to sharp steps.** Scrolling over a HUD in Move GUI
  elements now steps between sizes that draw on whole pixels (GUI scale
  3: 1.0x, 1.33x, 1.67x...; scale 4: 1.0x, 1.25x, 1.5x...). A size you
  set before shows at the nearest sharp one; 1.0x and 2.0x don't change.
- **RNG meter sync reminder** (new, Run → HUD, "Remind me to sync the RNG
  meter", on): after every 50 runs without opening Hypixel's RNG Meter
  menu, chat reminds you to open it once so the count stays exact.
- **Count the Goblin Egg** (new, off by default, same place): takes King
  Yolkar's Goblin Egg off each run's profit, at the bazaar price or your
  own, everywhere: the profit HUD, Run History, coins per hour and the
  CSV, whose cost labels then say "+ egg". New runs remember whether it
  counted; runs from before the switch follow it. Leave it off if you get
  your eggs in the Goblin Queen's Den.
- **Hide NPC dialogue in chat** (new, off by default, Crystals →
  General): hides the NPCs' talk while you're in the Crystal Hollows
  (King Yolkar, the Goblin Queen, the Keepers...). The mod still reads it
  for splits and alerts; lines that aren't NPC talk stay.
- **Sounds folder** (new, Look & Extras → Sounds of the whole mod): pick a
  folder with your own .wav files ("Folder..." or type its path). Every
  "Custom sound file" row (run sound, chest found sound, each run step)
  then shows a drop-down of the sounds in it instead of the path box.
  Browse... still picks any single file. Empty folder setting: works as
  before.
- **The timer no longer starts from Hoppity's Hunt.** "You found a
  chocolate ... egg in between Jade and Sapphire Crystals!" names crystals,
  so it started a new run about a minute after the last one. Egg lines
  are no crystal pickups any more.
- **Run History shows the first crystal.** The splits now start with the
  crystal you began with, at 0:00.0 (start); before they began with the
  second one. The CSV export lists it too. Older runs didn't save it, so
  only new runs show it.
- **Add tool farming to run times** (new, off by default, Run → Run
  settings, under "Show splits on screen"): adds one tool set's farming
  time to each run's time: your "Time per tool set" (Mines of Divan
  settings, "Tool farming time"), or your measured average when it's
  empty. Each run saves the set time it had when it finished, so if your
  sets get slower later, only the newer runs get the longer time. Runs
  from before get today's set time once. The finish message shows both
  times; Run History has a "+ Tool farming" / "Run only" button, and a
  run's page shows "run X + tools Y" and a "Tool farming (one set)" line
  in the splits. Best times always count the run alone.
- **Bal timer and Bal state no longer guess forever.** The timer only
  knows about kills you see, so after its countdown it shows READY for
  30 seconds, then "unknown" (someone else may have killed him). Out of
  sight, the Bal state line shows "spawned" for those 30 seconds and a
  death it saw only until he could be back; after that "unknown" too.
  Near Bal it still shows what's really there (spawning, spawned,
  despawned, ded).
- Run History buttons: "Back to list" is now "Back" on a run's page, the
  apparatus toggle reads "Apparatus instead of parts" to make room.
- **Runs no longer count as free when prices weren't loaded yet.** Such a
  run was saved with a cost of 0, so its profit was too high. It's now
  priced later, and runs already saved that way are corrected.
- **Your own 8-bit .wav sounds no longer come out distorted.** Normal
  16-bit files sound the same as before.
- **Fewer hiccups:** the wheel's theme colours and the dye sound are
  prepared in the background instead of stopping the game for a moment.
  Menus and Run History do less work on every frame.
- **Picking a menu theme colours the wheel right away**, so the first
  spin after it doesn't start with the gold wheel.

### Code notes
- **Code review before the release:** one commit per kind of change, so
  each can be undone on its own. Unused code and 197 unused imports are
  gone; code that was copied around (HUD boxes, HUD sizes, price
  requests, sound decoding) now exists once; ten silently swallowed
  errors are logged; quest trades are only watched in the Hollows.
- `jackpot/WheelSkin` recolours the gold of `wheel.png` (rim, dividers,
  hub and pegs) once per theme on a background thread and registers it as
  a `DynamicTexture`; `JackpotWheelFx` blits `WheelSkin.texture()`, which
  falls back to the original until the copy is ready. `recolor` keeps the
  gold's shading and how much it was blended with the slice beside it
  (tested in `WheelSkinTest`). New config key `wheelTheme` ("" = follow
  the menu theme); `WheelSkin.fire()` gives the flame, glow, ember and
  heat-tint colours per theme (classic orange kept exactly as before,
  tested); `MenuTheme.wheelTheme()` drops a locked choice back to
  the menu theme. The drop-down is `GamblingTab.buildWheelThemeRows`.
- `RngMeter.tile` (Run History's sixth tile) and `RngMeter.remindNow`
  (every `REMIND_EVERY` = 50 runs since the last sync, from `onBundle`),
  both tested in `RngMeterTest`. New config key `rngSyncReminder`.
  `ui/PixelScale` (`nearest`, `fit`, `floor`, `snap`, tested in
  `PixelScaleTest`) keeps scaled text on whole screen pixels; fractional
  scales made the pixel font overlap. Used by Run History, Wheel Stats,
  the drops page, the achievement tags and `AchievementsTab.pickZoom`.
  Every info HUD draws at `PixelScale.nearest(its scale)`, and
  `MoveHudScreen` steps sizes with `PixelScale.step`. Animations (wheel,
  celebrations, item pop-ups, pet drop) don't use it.
- `runs/CostOfRuns`: `plan` (pure maths, tested in `CostOfRunsTest`),
  `lines` for the command, `goalLine` for the settings line
  (`FeaturesTab.runGoalCostY`, drawn in `SettingsScreen.drawTabOverlay`).
- `DropPrices` keeps the best bazaar buy order per item (`sell_summary[0]`,
  saved under `_orders` in `nucleus-prices.json`, which older versions
  skip). `marketPrice` (loot) follows `CONFIG.lootPriceMode`,
  `costMarketPrice` (run costs) follows `CONFIG.costPriceMode`; both fall
  back to the normal price when there's no buy order (`pick`, tested).
  New config keys only, defaults match the old behaviour, no migration.
- `SpeedrunStore.copyCounters` reads the tool farming and RNG meter
  fields in `load()`; tested in `SpeedrunStoreTest`.
- `ItemPopup.render` clears depth to 0, like vanilla's 3D HUD pass in
  26.2 (reversed depth); it cleared to 1, so nothing passed the test.
- `RunStart.tooSoon` (tested) gates automatic starts; the line that
  starts a run, or an ignored one, is written to latest.log.
- `ItemPopup.pickShown` picks what to draw once per pop (item-frame view,
  inventory view, stand-in, vanilla base), using the model's bounding
  box; it logs one line when it falls back.
- `DropPrices.costOf` (tested) adds up the run cost; own prices live in
  `customPrices` (new key `ROBOT_PARTS` for the six parts together),
  `costGoblinEgg` is a new config key (off for everyone, no migration).
  The egg is kept out of `runCost`: `RunRecord.goblinEgg`/`eggCost` and
  `RunProfit.cost`/`withEgg`/`costParts` (tested) add and name it.
  `GOBLIN_EGG` joined the cost ids. Box labels: `SettingsTabs.boxLabels`.
- `ChatLines.isHollowsNpcTalk` (tested) picks the "[NPC] ..." lines that
  `hideNpcDialogue` hides in the same chat hook as the detector finds,
  after `dispatchGameMessage` has read them.
- `SettingsTabs.soundFileRow` builds every custom sound file row (path
  box or drop-down, plus Browse...). `runs/SoundFolder` lists the folder's
  .wav files (tested in `SoundFolderTest`); new config key `soundsFolder`
  (empty for everyone, no migration).
- `BalTimer.READY_HOLD_MILLIS` (30 s) and `BalWatch.decide` (pure,
  tested in `BalWatchTest`) put an end on what's known out of sight.
- `RunStart.pickup` skips Hoppity lines ("hoppity", "chocolate", " egg");
  tested with the owner's log line in `RunStartTest`.
- `RunRecord` gained `startCrystal` and `toolSetMs` (-1 = none) and
  `shownMs(withToolFarming)`. `finishRun` saves `RunProfit.toolSetMs()`;
  `SpeedrunStore.fillToolSetTimes` gives older runs today's once (when Run
  History opens). Both tested. New config key `runTimesWithTools` (off
  for everyone, no migration). `RunCsv` writes the start crystal first.

## 3.1.0 (2026-12-20)

### For players
- **Wrong pet alert no longer fires with the Mole out after a warp**: the
  mod read the tab list in a random order, so the line under "Pet:" could
  be something else (after a rejoin it read the "Info" column title as
  your pet). It now reads the tab in the order it's shown on screen, and
  column titles or the next widget's header are never taken for a pet.
- **New mod icon**: an open treasure chest with the five crystals spilling
  out, in place of the Fabric template's placeholder.
- **Guide: "More loot per run" rewritten** with everything that adds
  bundle rolls (Miner's Blessing, High Roller, Mole, Bigger Box and its
  Echo shards) and the Daemon Shard's faster RNG meter. The lobby line now
  says lobbies lock on day 19 and shut down by day 35.
- **New mod description** in launchers and Mod Menu, about Crystal
  Nucleus runs instead of the gambling wheel.
- **The lobby day HUD tells you how long the lobby has left and when it's
  a bad one**: it reads "Day 17 / 35" (lobbies shut down by day 35), and
  a third line shows the whole time you're there when the lobby is old
  (orange, from day 15), one you were already in, locked (day 19: no new
  players, and it closes once under 4 players are left) or closing (red).
- **Run goal for the day** (new, off by default): set how many runs you
  want today (HUD page → Run goal, 1 to 50, default 10). A small HUD in
  the Crystal Hollows shows "7 / 10 runs" with a bar, and chat cheers
  once you reach it. It counts every run saved since midnight, like the
  Today part of `/nut stats`. Move it with Move GUI elements.
- **`/nut stats` values line up exactly**: the gap after each label is
  measured to the pixel, and the column is as wide as your longest split
  name, so long names no longer push their times out of line.
- **Wrong pet alert moved to the HUD page**, next to the bad lobby alert
  (group "Lobby and alerts"): it shows on the Alerts HUD and covers the
  Nucleus as well as the Mines. The low tools alert stays on the Jade tab.
- **Wrong pet alert works in the Mines again**: it no longer waits until
  you hold all 5 crystals, so it warns while you farm tools in the Mines
  of Divan as well as in the Nucleus (after 3 seconds, so you can swap).
- The settings title sits a few pixels lower, clear of the holiday
  lights; in the narrow layout the tab row moved down with it.
- **"Alerts & safety" is now "Run settings"**: it holds what happens
  when you leave a lobby (the Leaving the Hollows rule and the lobby
  summary, moved from the Run timer page) and SAFE MODE. The bad lobby
  alert moved to the HUD page next to Lobby age HUD, since it shows on
  screen. The HUD page is grouped into Lobby, Profit and RNG meter, and
  All HUDs. `/nut alerts` and right-clicking the Alerts HUD open the HUD
  page. Your settings are unchanged.
- **Browse... for custom sounds no longer freezes the game.** The file
  picker now opens in its own window while the game keeps running, so
  Hypixel no longer sees a frozen client (which could send you to limbo).
  A chat line tells you it opened; Alt+Tab to it if it's behind the game.
  Only one picker opens at a time.
- **`/nut stats` is easier to read**: the stats come in groups (Times,
  Today, Profit, Splits) with a blank line between them, and the numbers
  line up in one column.
- **RNG meter tracker**: the mod now follows your Crystal Nucleus RNG
  meter. Open Hypixel's RNG Meter menu once (Heart of the Mountain → RNG
  Meter → Crystal Nucleus) and it reads your stored Nucleus XP and selected
  drop; after that each finished run adds 1,000 XP, and getting the
  selected drop starts it from 0. A new line on the profit HUD shows it
  ("RNG: Divan's Alloy 31% • 688 runs"; switch "RNG meter on the profit
  HUD" in HUD). `/nut rng` gives the full readout: XP, runs left, about how
  many hours of runs that is at your pace, and how much likelier the drop
  is right now (the meter makes it up to 3x likelier). Hypixel shows the
  meter only in that menu (no chat line, no tab widget), so opening it now
  and then keeps the count exact.
- **Tool set time fixed**: the measured time per Scavenged tool set
  counted a "set" whenever you held all four kinds again, so tools left
  over from earlier made a set look about a minute long. It now counts
  farming time per four tools picked up (one run's worth), saved for good.
  It starts measuring again with this version; the box shows it as
  "Measured: 5m 12s (123 tools)".
- **RNG goal**: track a drop without selecting it in Hypixel's menu, so you
  can save up XP while still getting it normally. Pick it with "RNG goal"
  in Run → HUD (click: next, Shift-click: back; "Selected drop" follows the
  menu as before). The mod says in chat once you have enough XP, so you
  can select it then and get it from the next bundle.
- **RNG meter keeps up with boosts**: a shard or anything else that fills
  the meter faster is measured: when you open the RNG Meter menu again
  after some runs, the mod works out how much XP each run really added
  (like 1,100 for a 10% faster meter) and counts with that from then on.
  It says so in chat, and `/nut rng` shows it.
- **RNG meter HUD**: its own HUD (off by default, "RNG meter HUD" in
  Run → HUD) with the drop or goal, XP, percent, runs left and about how
  many hours. Move it with Move GUI elements.
- **Luck vs. the official odds**: the drops page (`/nut session`) has a new
  **Luck** button. For every item it shows how many you got, how many the
  bundle's official odds give over the same runs, your luck (2x = twice as
  many as average) and the odds ("1 in 1,063 runs" for Divan's Alloy). Items
  you haven't got yet are listed too, rarest first. The top line compares
  what your bundles were worth with the same number of average bundles. The
  odds depend on your rolls per bundle (Miner's Blessing, High Roller and
  the Mole add rolls): Auto works it out from your own bundles after 20
  runs, or pick 17 to 20.65 yourself. Flawed gems, Treasurite and the free
  Fine gems get no row, because chat adds their stacks together.
- **Tidier settings, with a page for each crystal**: 15 sections became 12,
  grouped by what you're doing and coloured by group. Run (Run timer, Run
  History, HUD, Run settings), Hollows (Crystals, Quest NPCs,
  Waypoints), Wheel & Sounds (Jackpot wheel, Sounds), Look & Extras
  (Themes, Extras) and Achievements. The new **Crystals** page has a tab
  for each crystal with everything that belongs to it: Jade (Divan chest
  locator, Metal Detector, tool farming, Mole and low tools alerts), Amber
  (King Yolkar), Amethyst (temple waypoints), Sapphire (apparatus or robot
  parts) and Topaz (Bal timer, Bal state, Terror stacks). Each tab also has
  that crystal's run-step sounds. How waypoints look (through walls,
  dimming, labels, outline) now sits on the Waypoints page, since it
  applies to custom waypoints too. Nothing was removed and your settings
  are kept. The shortcut commands open the new places (`/nut waypoints`
  opens the Amethyst tab).
- **Guide: the armadillo cheese** for the Jungle Temple parkour is in the
  Amethyst part of the run guide.
- **Run timer fixed: it starts at your first crystal.** The timer used to
  start when you walked out of the `/warp nucleus` spot, but only once the
  mod knew it was in the Crystal Hollows, which can lag a second behind the
  warp. Leave quickly and the start was missed, so a 5-minute run could be
  saved as 30 seconds. Now the timer starts the moment you pick up the first
  crystal of the run, so planning at the warp spot doesn't count. That
  first crystal is the start, not a split.
- **Warping out no longer throws the run away.** New setting "Leaving the
  Hollows" (Run timer section): keep timing for 1 minute (default), pause
  for 1 minute, or end the run right away like before. Come back to the
  Crystal Hollows within the minute and the run goes on; the HUD counts
  down meanwhile ("Back to the Hollows in 42s").
- **The timer knows the crystals you already have.** Hypixel keeps your
  crystals when you change lobby, and now the mod remembers them too: a run
  started after a warp skips crystals you already hold or placed (and the
  egg and tool steps that go with Amber and Jade), and crystals placed
  earlier count toward the five. Chat says what was skipped. Crystals found
  before the game was started can't be known; their splits tick off when
  you place them.
- **Coins per hour now counts tool farming.** Every run uses one set of
  Scavenged tools for the Jade Crystal, and farming it takes time too, even
  when you do it before your runs. Run History's COINS / HOUR tile, the
  profit HUD and `/nut runs` now add one set's farming time to every run
  (the tile says how much). The time is measured in the Mines of Divan
  outside runs and kept across lobbies and restarts, or type your own
  ("4:30") in Crystals → Jade → "Tool farming in coins per hour". The profit
  HUD doesn't count farming twice if you farmed during its session. You can
  switch it off there too.
- **Divan chest locator is easier to find from afar**: a line from your
  crosshair to the chest, and the chest's box, line and label show through
  blocks. Both are on by default, with their own switches in Crystals → Jade
  ("Line to the chest", "Show chest through walls"). The chest is worked out
  from the Metal Detector's readings, so it's like a waypoint.
- **Sound when the Divan chest is found**: as soon as the locator marks the
  chest it plays a sound, once per treasure (note block pling by default). Pick any Minecraft
  sound in Crystals → Jade, with a Preview button; switch it off there too.
- **"Mute metal detector" no longer lets a ding slip through** right after
  you switch items, open a chest or warp: the mute now holds for 2 seconds
  after the detector was last in your hand. The mod's own sounds (like the
  chest found pling) are never muted by it.
- **Hide Metal Detector finds in chat**: new switch in Crystals → Jade (off by
  default) that hides the "You found ... with your Metal Detector!" lines.
  The locator, sounds and stats still see them. It also hides the
  "PICK IT UP!" line that comes with each find.
- **Chest found sound has its own volume**: a "Chest found volume" slider
  under its Preview button (0–200 %, starts at 80 %), so you can make it
  louder or quieter without touching the other sounds.
- **Waypoints page regrouped** into "Place and remove", "Show", "Share
  with friends" and "Look of all waypoints", with clearer names ("Place
  hotkey", "Place one here") and hover text that says what each one is for.
- **Quest NPCs moved to a "General" tab** on the Crystals page (first of
  the tabs, for settings that cover all crystals), so the Hollows tab no
  longer has a page with one switch. "NPC boxes through walls" and
  "Forget NPC spots" only show while "Highlight quest NPCs" is on.
- **Drop-down lists instead of clicking through**: settings with several
  choices now open a list under the button and you pick one: RNG goal,
  holiday effects, test spin drop, what happens when you leave the Hollows,
  the Divan chest colour and every waypoint colour.
- **Hide HUDs in menus**: new switch in Run → HUD (off by default). While
  your inventory, a chest or any other menu is open, the mod's HUDs step
  aside so they don't cover other mods' menu overlays. Chat keeps them,
  and the jackpot wheel still plays.
- **Hide HUDs on the player list**: another switch next to it (off by
  default) hides the mod's HUDs while you hold Tab, so the player list and
  scoreboard aren't covered.
- **Right-click a HUD in Move GUI elements** to open its settings page
  (for example the Bal timer opens Crystals → Topaz).
- **Sound settings moved to where they belong**: there's no separate
  Sounds page any more. The Jackpot wheel volume and the wheel sound packs
  are on the Jackpot wheel page, the lucky roll volume sits with the
  mini-game in Extras, and the shared run sound (with Crystal obtained and
  Crystal placed) is on the Run timer page under "Run sounds". "Ignore
  Minecraft volume sliders" and the achievement unlock volume are in
  Extras under "Sounds of the whole mod". The tab is now called "Jackpot
  wheel". `/nut sounds` opens the Run timer page.
- **Every run-step sound can be its own**: each step (crystal obtained,
  crystal placed, keeper tool, Divan chest, King's Scent, apparatus, Bal,
  Jungle Key) has a "Sound" button next to its switch. It opens "Own sound
  for this step": its own Minecraft sound or .wav file and its own volume,
  with Preview. Steps without one keep playing the shared run sound, so
  nothing changes until you set one.
- **Chest found sound can be your own .wav file**: "Custom sound file" with
  a Browse button, like the run sound (Run → Run timer).
- **Quest NPC boxes show through walls again** when "Highlight quest NPCs"
  is on (still off by default). New switch "NPC boxes through walls" in
  Quest NPCs, on by default. No lines.
- **Lucky roll mini-game is off by default** for new installs, since it's
  just for fun and could confuse new players. If you already use the mod,
  your setting stays as it is. Turn it on in Extras → "Lucky roll mini-game".
- **Divan's Alloy wheel win shows its pop-up again.** It used Hypixel's
  resource pack model, which can draw as nothing outside the inventory. It
  now shows your real Alloy from the inventory, or a stand-in ingot.
- **Back-to-back runs**: when the 5th crystal is placed the run is saved
  and the timer waits for the next run's first crystal. No need to leave
  and warp back in. The HUD shows "Next: first crystal" meanwhile.
- **Old best times are marked "old timer"** in Run History: they included
  the walk from the warp, so they no longer count as records. Your best
  time is now set by runs under the new timer. Achievements you already
  have stay unlocked.
- **Impossible runs are saved as "incomplete"**: a run under 1 minute, or
  one where no split before placing the crystals was seen, keeps its loot
  and profit but gets no best time and no achievements (except the joke one
  for an impossibly short run), and chat says why.
- **Start the timer by hand**: `/nut start` or the new "Start Run Timer by
  Hand" key (unbound; set it in Controls) starts or restarts the timer, for
  anyone who wants to count from somewhere else.
- **Remove a run** from Run History: open the run and click "Remove run"
  twice. Best times and averages are worked out again without it.
- **Reset achievements from the Achievements tab**: "Reset all" (click
  twice) locks every achievement again, and right-clicking an unlocked one
  twice locks just that one. Hidden ones go back to hidden. Best-time and
  run-count ones your stats still earn come straight back.
- **The wheel's border hovers go both ways**: when the wheel hovers on a
  border, slipping over and rolling back are now a coin flip for every
  drop. Before, it depended only on the wheel layout, so a field next to a
  rare one always went the same way (Flawless always slipped over,
  Jaderald and Mixture always rolled back) and Precious Pearl never
  hovered. Borders next to a rare field are still picked more often.
- **Power and luck now fit the drop**: the spin-power and luck numbers
  before the wheel spins follow what the wheel will land on. A Jade Dye,
  Divan's Alloy or Quick Claw always rolls Lucky or SUPER LUCKY with strong
  power; a Divan Fragment never looks lucky. Before, both were plain dice
  rolls, so a Jade Dye could open with "Super unlucky".
- **Two new themes and sound packs**: Casino (open from the start: green
  felt, red and gold lights, spinning coins; hi-hat ticks, harp jingles,
  coin clinks and fireworks) and Fairy Grotto (50% of achievements: violet
  dusk with drifting fairy glow; flutes, chimes and allays).
- **Hear a sound pack before you pick it**: each pack has a ▶ button that
  plays a two-second taste (slowing clicks, verdict, coin counter, tier
  break, lock) at the volume the wheel would really use.
- **Volume per sound pack**: a slider under the pack list sets how loud the
  pack in use plays, on top of the Jackpot wheel volume. Each pack keeps its
  own setting.

- **Shortcut commands**: `/nut waypoints`, `/nut alerts`, `/nut hud`,
  `/nut wheel`, `/nut sounds`, `/nut timer`, `/nut themes` and
  `/nut achievements` open that part of the settings directly.
  `/nut waypoints on|off` shows or hides every waypoint at once and
  `/nut alerts on|off` switches all alerts. All listed in `/nut help` and
  tab-complete.
- **SAFE MODE says what it did**: `/nut safe` now answers "SAFE MODE is
  now ON: every /warp is blocked except /warp nucleus" (or OFF: all warps
  work again). `/nut safe on` and `/nut safe off` set it directly.
- **HUD editor** (`/nut hud` or "Move GUI elements"): elements can now go
  all the way to the bottom of the screen, and a light outline shows where
  the hotbar and the hearts/XP row sit so you can keep clear of them. The
  name label of an element at the top edge now shows below it instead of
  sliding behind it. The previews are now exactly as big as the real HUDs
  (they were a few pixels too large), and the Done button moved to the top
  right corner to keep the bottom free (Esc also closes).
- **Profit HUD shows its costs**: new "Loot value" and "Costs (key +
  parts)" lines above the session profit, so it's clear the Jungle Key and
  robot parts (or apparatus) are already taken off.
- **Fix the hand-in of a past run**: each run now remembers whether it was
  done with the six robot parts or a Precursor Apparatus. Click a run in
  Run History and press "Hand-in" to switch it; its cost and profit are
  counted again with today's prices.
- **Drops page** (`/nut session` or `/nut drops`, or "Every drop..." in
  Run History's Summary): every item your bundles dropped, for this session
  (the same runs as the profit HUD) or all time: amount, drop rate, coins
  each and in total.
- **Your own prices**: click an item on the drops page and type a price
  (2.5m, 750k ...) for items you keep instead of sell. It's used
  everywhere, old runs included; "Market price" goes back.
- **Run History adds up**: under the tiles, "loot - costs = profit" for all
  your runs, so the TOTAL tile is explained.
- **Summary page** in Run History: a bar chart of profit per day for the
  last 14 days (hover a day for its runs, profit and average time) and the
  last four weeks.
- **CSV export** (Summary page): every run with time, splits, loot, value,
  cost and profit, saved in the `nut-exports` folder; click the chat
  message to open it.
- **Price source** shown on the drops and Summary pages: live from the
  bazaar (and when), saved from an earlier day, or the built-in estimates.

### Under the hood
- `HollowsDetector.tabLines()` returns the tab list sorted like vanilla's
  tab overlay (tab order, spectators last, team, then profile name).
  `getOnlinePlayers()` is a hash map with no order, so "the line after the
  header" was luck. `PetAlert.readWidget()` is now a pure function with
  `PetWidgetTest`; it stops at the next widget header or column title and
  only takes a level-less name from the line right under "Pet:".
- `RunGoal` (runs package): the goal HUD, today's count (cached until the
  history grows or the day changes) and the chat line from
  `SpeedrunManager.finishRun`. New config: `runGoalEnabled`, `runGoal`,
  `runGoalHudX/Y/Scale`. Tests in `RunGoalTest`.
- `ObjectiveSounds.browseWavAsync(onPicked)` runs TinyFileDialogs on a
  daemon thread and hands the path back with `Minecraft.execute`; all
  three Browse buttons use it. `browseWav()` is now private.
- `RngMeter` reads the RNG Meter menu's tooltips ("Stored Nucleus XP",
  "Nucleus XP: a/b", the selected drop), counts +1,000 per bundle and
  resets on the selected drop. XP per drop and the weight boost are from
  the wiki. Saved in `SpeedrunStore` (`rngXp`, `rngTarget`); tests in
  `RngMeterTest`. New config `rngMeterHudLine`.
- `BundleOdds` holds the wiki's Crystal Nucleus drop table (total weight
  307,212), works out rolls per bundle from the items whose rolls can be
  counted, and gives got/expected rows and an average bundle's value. Tests
  in `BundleOddsTest`. New config `bundleRolls` (hundredths, 0 = Auto).
- Crystals page: `buildCrystalsSection` draws the five crystal tabs and
  calls `buildJadeRows`, `buildAmberRows`, `buildTempleRows`,
  `buildSapphireRows` or `buildTopazRows`. The open tab is
  `SettingsTabs.crystalTab`; scroll is remembered per crystal. Shortcuts
  can name a crystal (`Shortcut(tab, section, crystal)`). The run-step
  sound rows (`addTriggerRow`) moved to `SettingsTabs` so every tab can use
  them.
- `CrystalMemory` keeps found and placed crystals and quest steps across
  lobbies (cleared on the 5th placement), and reads the tab list's crystal
  lines when Hypixel shows them. Tests in `CrystalMemoryTest`.
- `DetectorMute` keeps a 2 s grace after the detector was last held
  (`isRecent`, test in `DetectorMuteTest`) and skips the mod's own sounds
  (`ownSound`, set by `ObjectiveSounds.playVanilla`).
- Config `divanTracer`, `divanThroughWalls` and `npcThroughWalls` (default on),
  `divanFoundSound`, `divanFoundSoundId` and `hideDetectorFinds` (hidden
  through Fabric's `ALLOW_GAME`, after the packet hook has read the line;
  `ChatLines.isDetectorFind`, tests in `ChatLinesTest`). `ObjectiveSounds.playId` plays
  any sound id at the run-sound volume. The ground
  rule in CLAUDE.md and ROADMAP now spells out what's allowed.
- Tool farming: `SpeedrunStore.toolFarmMs` / `toolFarmSets` (all-time,
  outside runs), config `profitCountsToolFarming` (default on) and
  `toolSetSeconds` (0 = measured). `Scavenger` now counts whenever either
  the tracker HUD or this setting is on. Maths in `RunProfit`
  (`toolMsPerRun`, `sessionMs`, `parseSetSeconds`), tests in
  `ToolFarmingTest`.
- New config `runLeaveRule` (0 end, 1 keep timing, 2 pause; default 1).
  `SpeedrunManager.onLeave` keeps a running run for `AWAY_MS` (60 s);
  turning the timer off uses the new `stopTimer`.
- `EdgePick` chooses the wheel's border hover (or none), with tests
  (`EdgePickTest`).
- Settings tabs are now RUN, HOLLOWS, WHEEL, LOOK and ACHIEVEMENTS. Every
  section has its own builder method, and `SettingsScreen.init` puts them
  together per tab, so moving a section is one line. New `subLabel` for
  group labels inside a section.
- `RunStart` holds the start rule (which lines are a crystal pickup) and the
  incomplete-run check, with tests (`RunStartTest`, also covering the split
  lines). Titles reach `SpeedrunManager.onTitleText` too, so the "CRYSTAL
  FOUND" title can start the timer. The warp-area box is no longer used for
  starting (Hide Bundle still uses it).
- Runs save `startRule` (0 = old warp-spot start, missing in old saves; 1 =
  first crystal; 2 = by hand) and `incomplete`. `speedrun.json` gains
  `timerRule`: on the first load it is raised to 1 and the bests are rebuilt
  from runs that count (`SpeedrunStore.recomputeBests`), with tests in
  `SpeedrunStoreTest`. `SpeedrunStore.removeRun` deletes a run and rebuilds
  the bests.
- The loot bundle block in chat is tracked by `BundleBlock` (heading,
  loot lines, divider, 30-second timeout), with tests (`BundleBlockTest`).
  Same rules as before, now testable.
- `Achievements.recheck` no longer takes achievements away when a counter
  goes back; `Achievements.relock` locks one again.
- New pure classes with tests (`ProfitPagesTest`): `DropTotals`,
  `RunSummary`, `RunCsv`, `RunProfit.totals/cost/parseCoins`,
  `DropPrices.parse/unitPrice`.
- Runs save `apparatus` (null for older runs: the switch decides). Config
  gains `customPrices` (item id to coins). The saved price file keeps
  `_savedAt`, when it was fetched.
- All HUDs keep their box on screen with one shared rule
  (`HudText.clamp`) based on their real size, instead of a fixed guess per
  HUD.
- `SettingsShortcuts` holds where each shortcut command opens the
  settings, so it's one table to change when the sections move.
- `JackpotRolls` picks the power and luck numbers from a range per drop,
  with tests (`JackpotRollsTest`).
- New config map `soundPackVolume` (pack id to percent); packs not listed
  play at 100%.
- `SettingsScreen.open(tab, section)` opens the settings on one section.

## 3.0.0 (2026-12-18)

### For players
- **Clearer settings**: unclear names renamed (RNGdle is now "Lucky roll
  mini-game", "Highlight NPC's" is "Highlight quest NPCs", "Gambling
  animation" is "Jackpot wheel" and so on), and every setting explains
  itself when you hover over it.
- **Holiday effects** setting (Misc tab): follow the real date, the SkyBlock
  calendar (eggs during Hoppity's Hunt, Halloween at the Spooky Festival,
  Christmas in Late Winter, fireworks at the New Year Celebration), always
  show one holiday you pick, or turn them off. The Christmas lights now hang
  as one unbroken string along the top edge, clear of the tab buttons, and the tab icons sit centred in their boxes. On smaller screens, where
  the tabs show only icons, the open section's name shows under them.
- **Run checklist and guide**: press `J` (or `/nut checklist`,
  `/nut guide`). The checklist shows live what you have for a run and
  which recommended gear you carry. The guide covers lobby choice, tunnels
  and routes between the crystals, each crystal step by step and fast Bal
  kills. Replace it with your own text in `config/nucleus/guide.txt`.
- **Wheel stats**: every real spin is saved (previews don't count). The new
  Wheel Stats screen (Jackpot wheel tab, or `/nut wheelstats`) shows spins,
  total won, biggest win, spins per drop and the latest 200 spins.
- **Profit HUD** in the Crystal Hollows: this session's profit, runs and
  profit per hour. Move it with "Move GUI elements", turn it off in the
  Bal & HUD tab, start over with `/nut profit reset`.
- **Odds presets** in the Jackpot wheel tab: Default odds, Rare drops only, Every
  drop.
- **Short reveal** option: the celebration ends about a second after the
  coin counter locks. The quick-spin key now also skips the reveal.
- **Minecraft 26.2** (Fabric Loader 0.19.5, Fabric API 0.161.2+26.2, Java 25).
- **New name**: NUT - Nucleus Utilities. Everything is one command, `/nut`
  (`/nut help` lists the rest; debug and testing tools are under
  `/nut debug`). Chat lines start with `[NUT]`. Old settings carry over.
- **Rule-safe**: NPC highlights and the Divan chest locator no longer draw
  through walls, the tracer lines are gone, temple auto-place is off by
  default (switched off once on update), and the metal detector mute only
  affects your own sound engine.
- **Testing commands moved** under `/nut debug`: `unlockThemes` and
  `season`.
- Achievement "the guy" now means sharing a lobby with XReap3r.
- When something inside the mod fails and it carries on, it now leaves one
  warning per spot in `latest.log` ("Recovered from an error at …") instead
  of failing silently. Handy for bug reports.

### Under the hood
- Code sorted into one package per feature (`hollows`, `runs`, `bal`,
  `divan`, `waypoints`, `jackpot`, `sound`, `rngdle`, `achievements`,
  `settings`, `ui`) with clearer class names (`SettingsScreen`, `FeaturesTab`,
  `ModCommands`, `Waypoints`, `UiKit`, `MenuTheme` …). No behaviour change.
- The jar is now `NUT-mc26.2-<version>.jar`.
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
- Profit maths moved out of the Run History screen into `RunProfit`.
