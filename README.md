# Bond Crystal — AI Minecraft Companion (Fabric mod, 1.21.1)

A client-side Fabric mod that spawns a real companion entity in your world, driven by Claude,
commandable by voice through a browser page.

**Scope, honestly:** this is a genuine rewrite of the Node.js bot into a real Minecraft mod, but
the action set is intentionally smaller for v1 — follow, go-to-coordinates, stop, break/collect
blocks, place blocks, attack nearby hostiles, and chat. Crafting, equipping armor, and eating
aren't wired up yet. Every action is one `case` in `CompanionActions.java` plus one entry in
`ToolDefinitions.java` — see the bottom of this file for how to add more.

**Important constraint on where this works:** it's a client-side mod, so it only acts in worlds
*you* are hosting — singleplayer or a LAN world you've opened. It won't work joining someone
else's dedicated server (that would need a server-side mod instead).

## How you get the `.jar`

I can't compile this in my own sandbox (no access to Mojang/Fabric's download servers there), so
this repo builds itself on GitHub's servers instead, via `.github/workflows/build.yml`:

1. Create a new repo on GitHub (public or private, doesn't matter) and push this project to it:
   ```bash
   cd bondcrystal-mod
   git init
   git add .
   git commit -m "Bond Crystal companion mod"
   git branch -M main
   git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPO.git
   git push -u origin main
   ```
2. On GitHub, open the repo's **Actions** tab. A "Build mod jar" run should already be in
   progress (it triggers automatically on push).
3. When it finishes (green check, a couple of minutes), click into that run, scroll to
   **Artifacts**, and download `bondcrystal-jar`. Unzip it — that's your `.jar`.

No Java, no Gradle, no local build tools needed on your end.

### If the build fails

Open the failed step in the Actions log and read the error — Gradle errors are usually specific
about which line/class is wrong. The most likely failure points, given I wrote this without being
able to compile-check it:

- A version mismatch in `gradle.properties` (`yarn_mappings` or `fabric_version` slightly off for
  1.21.1) — the error will mention it can't resolve a dependency.
- A Minecraft method/class name that shifted between versions (the error will point at the exact
  line in the `.java` file).

Paste me the error text and I'll fix the specific line — that's a normal, expected step in this
workflow, not a sign of a bigger problem.

## Installing the jar

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft **1.21.1** if you haven't.
2. Download **Fabric API** for 1.21.1 from [Modrinth](https://modrinth.com/mod/fabric-api) or
   [CurseForge](https://www.curseforge.com/minecraft/mc-mods/fabric-api) — Bond Crystal depends
   on it.
3. Drop both `fabric-api-*.jar` and `bondcrystal-1.0.0.jar` into your `.minecraft/mods` folder.
4. Launch Minecraft via the Fabric profile once. It'll crash-exit almost immediately the very
   first time it creates config — that's expected the first time only if the config folder didn't
   exist yet; if it keeps crashing, check the log for the real error.
5. Open `.minecraft/config/bondcrystal.json` and paste in your Anthropic API key:
   ```json
   { "anthropicApiKey": "sk-ant-...", "voicePort": 8642 }
   ```
6. Launch again.

## Using it

1. Load into a singleplayer world (or open one to LAN).
2. Run `/bondcrystal spawn` in chat — your companion (a small glowing crystal) appears next to
   you.
3. Open `voice-console/index.html` in Chrome (double-click it, or serve it with
   `python3 -m http.server` from that folder and visit `http://localhost:8000`).
4. Hold the button (or hold spacebar), say a command, release. The console shows what it heard,
   sends it to Claude, and speaks/logs the reply while the companion acts.

Try: *"follow me"*, *"stop following"*, *"go mine me some oak logs, like 5"*, *"come here and
fight that zombie"*, *"go to 120, 64, -30"*.

## Project layout

```
src/main/java/net/bondcrystal/
  entity/CompanionEntity.java     the companion — follow/attack AI, ownership
  entity/ModEntities.java         entity type + attribute registration
  client/BondCrystalClient.java   mod entrypoint — registers everything, /bondcrystal spawn
  client/CompanionEntityModel.java   simple floating-cube model
  client/CompanionEntityRenderer.java
  brain/ClaudeAgent.java          calls the Anthropic API, runs the tool-use loop
  brain/ToolDefinitions.java      the tool schema sent to Claude
  brain/CompanionActions.java     what each tool actually does in the world
  voice/VoiceHttpServer.java      local HTTP endpoint the browser page talks to
  config/BondCrystalConfig.java   reads config/bondcrystal.json
voice-console/index.html          the push-to-talk browser page
```

## Adding new abilities

1. Add a `case` in `CompanionActions.run(...)` that does the thing and returns a short string
   describing the result (or throws `Exception` with a clear message).
2. Add a matching tool definition (name, description, JSON input schema) to
   `ToolDefinitions.JSON`.

Claude will start using it automatically when relevant. Good next additions: a `craft_item`
action (needs a `CraftingScreenHandler`/recipe lookup), armor equip, or a `build_structure`
composite action that loops `place_block` calls in a shape.
