# Working on NUT - Nucleus Utilities

Notes for Claude Code sessions. Read this first; it says how this project is
built and how the owner (GitHub: Rxap3r, Minecraft: XReap3r) likes to work.
Then read HANDOFF.md: the current state (what's on dev, what's released,
what's untested, open questions). Keep it up to date at the end of a
session.

## What this is

A client-side Fabric mod for Hypixel SkyBlock, made for fast **Crystal
Nucleus runs** in the Crystal Hollows: run timer, run checklist and guide,
Divan chest locator, NPC highlights, Bal state, Terror stacks, profit HUD,
waypoints, achievements, the lucky roll mini-game and the jackpot wheel
(an animation when a rare drop lands). It started as a fork; it was audited
(no RAT or malware) and rebuilt.

- Name: **NUT - Nucleus Utilities**. The settings header says "NUCLEUS
  UTILITIES", chat lines start with `[NUT]`, the jar is
  `NUT-mc26.2-<version>.jar`.
- Repo: `Rxap3r/Nucleus-Utilities` (started fresh on 2026-12-22).
- Stack: Minecraft 26.2, Fabric Loader 0.19.5, Fabric API 0.161.2+26.2,
  Loom 1.17.21, Java 25, Mojang mappings. Versions are in `gradle.properties`.
- License: LGPL-3.0-or-later. Client environment only.

## Hard rules

1. **Hypixel rules first.** Only show information and play sounds. Never
   click, move, aim or send chat/commands for the player, and nothing that
   changes how the client talks to the server. **Never reveal what the game
   hides**: no ESP (outlines or lines through walls) on players, mobs, NPCs
   or hidden loot that the client knows about but the player can't see.
   **Allowed** (the owner's decision): lines and through-wall outlines for a
   spot the player placed or worked out from what the game told them, like
   waypoints, temple spots and the Divan chest worked out from the Metal
   Detector's readings. One exception: boxes (no lines) through walls on
   the fixed quest NPCs (Yolkar, Robot, Keepers, Door Guardians), whose
   spots every player knows; the NPC boxes stay off by default. If unsure, leave it out or keep it off by default.
   Details: ROADMAP.md "Ground rules" and README "Hypixel rules".
2. **Hidden achievements stay hidden.** Some achievement entries in
   `achievements/AchievementList.java` and `Achievements.java` are
   Base64-encoded on purpose, so
   they're a surprise. Never write their decoded text, or hints about who
   or what they are, in commits, PR text, issues, docs, the CHANGELOG,
   release notes or code comments. Keep them encoded and keep their ids.
   Before every commit, this must print `0` (it reads the encoded entries
   from the source, so nothing about them has to be written here):

   ```bash
   git diff --cached | grep -icF "$(grep -rhoP 'plain\("\K[^"]+' src/client/java | while read -r s; do echo "$s" | base64 -d; echo; done | sed '/^$/d')"
   ```

   Run the same check on PR and release text before posting it. If older
   history still has them, say so to the owner in the chat only.
3. **Keep saved data working.** Don't rename config keys or achievement ids
   without a fallback (the old key `reap3rEnabled` is still read). One-time
   fixes for existing users: raise `CONFIG_VERSION` in `NucleusConfig` and
   add the next `if (configVersion < N)` step to `migrate()`, with a test in
   `NucleusConfigTest`.
   **Keep players' own settings (owner's rule).** A new default only applies
   to new installs; players who already use the mod keep what they had. Only
   switch an existing player's setting with a migration when the setting's
   core behaviour changes or it's a big change the owner doesn't want kept,
   and ask the owner first when unsure.
4. **Never commit temporary dev helpers** (screenshot hooks, debug prints,
   files under `run/`).
5. **Always aim for maximum owner privacy (owner's rule).** Treat the repo
   as public: anyone can read every file, commit, PR, issue, release and
   build log, old versions included. So never write any of this there:
   - the owner's real name, email, location, or anything about their
     devices, accounts, plan, usage limits, habits or conversations;
   - anyone else's personal data (emails, real names, computer paths);
   - session links, or notes on how to get around a service's limits.

   The owner's public names (Rxap3r, XReap3r) are fine. Commits use the
   GitHub noreply address. Remove metadata from new images and sounds
   before adding them. Write notes as facts about the project, not about
   the owner. Tell the owner private things in the chat only. If something
   private did get in, stop and tell the owner before pushing: once it's
   pushed, deleting it later doesn't remove it from the history. When
   unsure, leave it out and ask.

## Branches, PRs and releases

- **Work on `dev`, always.** Commit and push there freely. This also applies
  when a cloud session names its own `claude/...` branch: the owner has
  allowed `dev`, so check out `dev` (`git fetch origin dev && git checkout
  dev`) at the start and never push a `claude/...` branch.
- **`dev` is the newest work, `main` is only the last release (owner's
  rule).** It's normal for `dev` to be ahead of `main`, often by many
  commits. Never assume `main` is the right version: never reset, rebase
  or force-push `dev` to match `main`, and never merge `main` into `dev` to
  "sync" them. That would throw away unreleased work. Work flows one way,
  `dev` → `main`, only when the owner says "merge to main". If the two
  look out of step in a way that seems wrong (e.g. `main` has commits
  `dev` lacks), stop and ask the owner before touching either branch.
- **"Merge to main"** (or "pull it to main", "make a PR and merge it")
  means:
  1. Open a PR `dev` → `main` with `gh api`.
  2. Wait for CI to pass on the PR head and report the result.
  3. **Never merge the PR yourself (owner's rule).** The owner always
     presses merge. "Merge it" means open it ready to merge, nothing more.
  4. Once the owner says it's merged, fast-forward `dev` to main's merge
     commit and push, so both branches match and the next PR only has new
     work.
- **Releases are built by GitHub, never from a local jar.** The owner
  presses Actions → release → Run workflow on `main`. The workflow reads
  `version=` from `gradle.properties`, builds, tags main (plain `3.0.0`, no
  "v") and publishes the release. Its notes are the matching `## <version>`
  section of CHANGELOG.md, under a "What you need" table the workflow
  fills from `gradle.properties`. The README's table at the top is written
  by hand: update it when the Minecraft, Fabric or Java version changes.
  Before a release: raise the version, add a dated
  CHANGELOG section, open the PR to main (the owner merges it).
- **Ask before making a test build (owner's rule).** Don't build and
  send a test jar after every change. When a
  change is done, ask the owner whether to make a test build, and only
  make one when they say yes (or ask for one themselves).
- **Test builds are made on request only (owner's rule).** CI builds and
  tests every push but keeps the jar only for a build started by hand and
  for pushes to `main` (a jar per push filled the storage). When the owner asks for a test build, start one on `dev`:
  `gh api -X POST repos/Rxap3r/Nucleus-Utilities/actions/workflows/build.yml/dispatches -f ref=dev`,
  wait for it, then give the artifact link. Don't change this back to
  storing every push.
  **If GitHub can't store the jar** (the run fails at "capture build
  artifacts" with "Artifact storage quota has been hit"), build the same
  `dev` commit in the session (`./gradlew clean build`) and send the jar
  from `build/libs/` to the owner in the chat, **always inside a .zip**
  (the owner can't download a bare .jar from the chat), both named with
  the commit (e.g. `NUT-mc26.2-3.1.0-test-1a025f9.zip` holding
  `NUT-mc26.2-3.1.0-test-1a025f9.jar`). Don't delete old
  artifacts to make room unless the owner asks (owner's rule).
- Cloud sessions **can't** push tags or create releases (HTTP 403). The
  owner runs the workflow; the session checks it worked.
- Only `gh api` (REST) works in cloud sessions. CI status:
  `gh api 'repos/Rxap3r/Nucleus-Utilities/actions/runs?branch=dev&per_page=3'`.
- Commit messages: a short imperative subject, then plain prose on why.
  Don't put model names in commits or PRs.

## Build and test

```bash
./gradlew build
```

Needs Java 25. In the cloud container, prefix it with
`JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64` (older containers had
`msopenjdk-25-amd64`; use whichever exists in `/usr/lib/jvm`). The build runs the JUnit tests
in `src/test/java`: chat parsers, loot pricing, config migrations, run
checklist and the SkyBlock calendar. The jar lands in `build/libs/`. When
Hypixel changes a chat line, add the new wording as a test case first.

`sky.coflnet.com` (live prices) is blocked in cloud sessions. The mod falls
back to built-in prices, so the proxy errors in run logs are expected.

### Checking UI changes without the game

Every visual change gets checked on a screenshot before it's called done.
Run the client headless, open the screen, take a screenshot, look at it.
Recipe (cloud container: Xvfb and ImageMagick are installed):

1. Add a temporary `src/client/java/com/nucleus/client/DevShots.java` (below).
2. Add `DevShots.init();` after `ModKeybinds.register();` in
   `NucleusClient`.
3. Run:

   ```bash
   export JAVA_TOOL_OPTIONS="$JAVA_TOOL_OPTIONS -Dnucleus.devshots=1"; timeout 500 xvfb-run -a -s "-screen 0 1280x800x24" ./gradlew runClient --console=plain > /tmp/run.log 2>&1
   ```

4. Screenshots land in `run/screenshots/`. Crop and zoom with
   `convert in.png -crop WxH+X+Y -scale 200% out.png`.
5. Clean up before committing: delete `DevShots.java` and the `init` line,
   then `run/screenshots`, `run/saves/devshots` and
   `run/config/nucleus/wheel.json`.

At 1280x800 the settings screen uses the narrow layout (icon tab row). The
sidebar layout needs 464 or more scaled pixels of width.

```java
package com.nucleus.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import com.nucleus.client.settings.SettingsScreen;

/** TEMPORARY headless screenshot helper. Never commit. */
final class DevShots {
	private static int t = -1;
	private static boolean created = false;

	static void init() {
		// getProperty, not Boolean.getBoolean: the flag is "=1", not "=true".
		if (System.getProperty("nucleus.devshots") == null) return;
		ClientTickEvents.END_CLIENT_TICK.register(DevShots::tick);
	}

	private static void shot(Minecraft c) {
		Screenshot.grab(c.gameDirectory, c.gameRenderer.mainRenderTarget(), m -> {});
	}

	private static void tick(Minecraft c) {
		if (t == -1) {
			if (c.gui.overlay() == null && c.gui.screen() != null && !created) {
				created = true;
				c.createWorldOpenFlows().createFreshLevel("devshots",
					new net.minecraft.world.level.LevelSettings("devshots", net.minecraft.world.level.GameType.CREATIVE,
						net.minecraft.world.level.LevelSettings.DifficultySettings.DEFAULT, true,
						net.minecraft.world.level.WorldDataConfiguration.DEFAULT),
					new net.minecraft.world.level.levelgen.WorldOptions(0L, false, false),
					net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, null);
				return;
			}
			if (created && c.level != null && c.player != null && c.gui.screen() == null) t = 0;
			return;
		}
		t++;
		switch (t) {
			case 40 -> SettingsScreen.open();   // or open(AchievementsTab.Tab.X)
			case 80 -> shot(c);
			// MenuSeason.preview(MenuSeason.Season.HALLOWEEN) forces a holiday look
			case 100 -> c.stop();
			default -> { }
		}
	}
}
```

Nothing can be tested on real Hypixel from here. Say so plainly when
reporting, and give the owner the test steps: the CI artifact "Artifacts"
or the release jar, plus the Fabric versions above.

## Code map

Everything client-side is under `src/client/java/com/nucleus/client`, one
package per feature (README "Development" has the full list):

| Package | What's in it |
|---|---|
| `hollows` | zone, lobby and crystal detection, alerts, NPC highlights, SAFE MODE |
| `runs` | run timer, Run History, profit and prices, checklist and guide |
| `bal`, `divan`, `waypoints` | what their names say |
| `jackpot` | the wheel animation, stats and sound packs |
| `sound` | synth and audio output |
| `rngdle` | the lucky roll mini-game |
| `achievements` | list, scanner, texts, unlock logic |
| `settings` | the settings screen; section builders on top of `SettingsTabs`, composed per tab in `SettingsScreen` |
| `ui` | `UiKit` widgets, `MenuTheme`, `MenuTitle`, `MenuSeason` (holiday effects) |
| `mixin` | the mixins |

- At the top of that folder: `NucleusClient` (entry point), `ModCommands`
  (`/nut` and its subcommands; testing tools go under `/nut debug`),
  `ModKeybinds`, `ModChat` and `ChatLines`.
- Saved settings and runs live in `src/main/java/com/nucleus`: `NucleusConfig`
  (with `migrate()` and `sanitize()`), `SpeedrunStore` and `NucleusLog`.
- Errors the mod recovers from go through `NucleusLog.ignored(ex)` (logged
  once per location). Never use an empty `catch`.
- Classes and members used across packages are public. New cross-package
  calls need imports and public members.
- Settings tabs (`AchievementsTab.Tab`): RUN, HOLLOWS, WHEEL, LOOK,
  ACHIEVEMENTS. Each tab builds its sections top to bottom in
  `SettingsScreen.init` (`buildXxxSection(cx, y)` returns the next y);
  `sectionHeaders(tab)` lists each section's start, in the same order as the
  section indexes in `SECTIONS`. `subLabel(y, text)` puts a small coloured
  label over a group inside a section.
- The Hollows tab's Crystals page has its own row of five crystal tabs
  (`crystalTab`, `buildCrystalsSection`); each crystal's settings and its
  run-step sound go on its tab. Settings for one crystal belong there, not
  in a new section. Its first tab, General (`GENERAL`), holds settings for
  all crystals (the quest NPCs).
- Where a setting goes (owner's rule): something for one crystal stays on
  that crystal's tab even when it shows on screen (Bal timer, Bal state and
  Terror stacks on Topaz, low tools alert on Jade). The HUD page holds what
  covers the whole run or lobby (lobby age, bad lobby and wrong pet
  alerts, profit, RNG meter).
- **Same setting, same name everywhere (owner's rule).** A setting shown in
  more than one menu takes its name and choices from
  `settings/SettingNames`; never type them again in a screen.
- **Every hotkey is in both places (owner's rule)**: Minecraft's Controls
  and the mod's settings. A new hotkey is registered in `ModKeybinds`, named
  in `lang/en_us.json` and gets a `keyRow` (with its Clear button) on the
  settings page it belongs to; both show the name from the lang file.
  `HotkeyRowsTest` fails if one is missing.
- The settings screen has two layouts: a sidebar with names when the screen
  is wide, and an icon-only tab row when it's narrow. The icon row shows the
  open section's name under it. `panelTop` and `contentTop` change with the
  layout, so don't hard-code panel or content y positions.
- Holiday effects (`MenuSeason`): `CONFIG.seasonMode` can be `real`,
  `skyblock`, `off` or a season name. SkyBlock calendar: epoch 1560275700 s,
  20-minute days, 31-day months, 12 months starting at Early Spring.
- The run guide text is
  `src/client/resources/assets/nucleus/guide/nucleus_guide.txt`. Players can
  override it with `config/nucleus/guide.txt`.

## Which model to use (owner's rule)

The owner picks the model by hand; Claude only recommends. **Default is
Sonnet**: no recommendation means Sonnet is fine. Don't start subagents
on another model to get around this: they cost extra tokens.

- **Sonnet** for routine work: a new command, a setting or settings row,
  chat parser wording, guide text, docs, CHANGELOG, simple bug fixes,
  merges and test builds.
- **Opus** for: UI and visuals that have to look good (new screens, HUD
  layouts, animations, wheel art), physics and timing (wheel spin,
  flapper, sound sync), tricky troubleshooting (a bug that a first fix
  didn't solve, crashes, mixins, a Minecraft or Fabric version port),
  and code reviews (e.g. before a release).

At the start of each new task, say in one line at the top of the reply
when the task fits the other model than the one this session runs on
(check with `get_session` if unsure), e.g. "This one is UI polish:
worth switching to Opus." Also say it when a Sonnet task turns out
harder than expected, and suggest going back to Sonnet once the Opus
part is done. Say nothing when the current model fits.

## How the owner likes things

- **Plain, clear names.** Settings, labels and commands must say what they
  do (e.g. "Lucky roll mini-game", not "RNGdle"). Every setting gets a short
  hover description. Keep the owner's own name out of commands and class
  names.
- **Guide and help text are for experienced players.** They already have
  Nucleus unlocked. Don't over-explain; focus on speed and efficiency:
  routes, gear, fast Bal kills.
- **Visual polish matters.** The owner notices off-centre icons, gaps and
  overlaps. Check every UI change on a screenshot and send it.
- Short messages from the owner are often whole requests: "merge to main",
  "pull it", "check if the build passes on CI". Do the full flow, then report.
- After each change: update CHANGELOG.md (under the coming version, "For
  players" first, then code notes) and the README where it's affected.
  ROADMAP.md holds ideas and what's done.
- **Keep the settings tidy (ongoing).** After a bigger change, or when
  several features land at once, ask the owner whether a settings section
  should be split, regrouped or simplified (ROADMAP "Ongoing").
- Explain choices simply. The owner isn't a Java developer: plain words,
  no jargon.
