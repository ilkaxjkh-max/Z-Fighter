# RPG Stats & Skills (Fabric 1.21.1)

## What's implemented
- Full player stat system: HP (vanilla), Energy (3 base +2/ENE), EXP (100 base, x1.30/level), Level, 3 free points/level
- STR / VIT / AGI / INT / ENE with the effects you described (dmg, +4hp/VIT, move+dodge/AGI, magic dmg/INT, +2 energy/ENE)
- Neon RPG stats screen (M key, rebindable in Controls > RPG Stats & Skills)
- Neon skills screen (N key) with unlimited scrollable slots, click-to-inspect popup (Name/Rarity/Description/Energy/Cooldown/How to get), Equip menu with 5 slots, click equipped slot to activate
- 5 common Traits, 5 common Perks, 6 Races (one per rarity tier), all rolled once on first world join, saved permanently
- Rarity system: Common(grey) → Uncommon(green) → Rare(blue) → Epic(purple) → Legendary(yellow) → Mythical(red)
- Sheep = 75 exp on kill
- 1 starter skill: Instant Regeneration (10 energy, 20s cooldown)
- Commands: `/stats`, `/skills`, `/giveexp <amount>`, `/giveskill <id>`, `/rerolltraits`, `/traits`, `/perks`, `/races`
- Data persists per-world via PersistentState, synced to client over a custom packet
- Skill icon: each skill has a texture resolved from `assets/statsmod/textures/skill/<id>.png`
  (currently only `instant_regeneration.png`), shown in the skill grid, the equip slots, and the
  skill description popup
- Always-on top-left HUD showing current/max Energy during normal play
- The "Trait:"/"Perk:"/"Race:" labels on the Stats screen, and "Equipped:" on the Skills screen,
  are green to mark them as equip info

## What still needs your attention (I can't compile here to verify)
I have **no internet access** in this sandbox, so none of this could be test-compiled against real
Minecraft/Fabric API jars. It's written to match the current 1.21.1 Fabric API patterns I know, but
double check these specific spots first if the build fails:

1. **`PlayerStatsState.java`** — the `PersistentState.Type` constructor signature and `createFromNbt`
   parameters occasionally shift between Yarn mapping builds. If Gradle complains here, right-click →
   "Go to declaration" on `PersistentState.Type` in IntelliJ and match the constructor.
2. **`fabric_version` in `gradle.properties`** — pin it to whatever's newest at build time; check
   https://fabricmc.net/develop/ for the current Fabric API version string for 1.21.1.
3. Traits/Perks currently only add flat stat points (they don't yet have unique named effects beyond
   that) — easy to expand once the base compiles.
4. **`NeonButton.java` / `SkillDescriptionScreen.java`** — `DrawContext.drawTexture(Identifier, x, y,
   u, v, width, height, textureWidth, textureHeight)` is the correct call for 1.21.1 Yarn mappings, but
   this method's signature is one of the things that shifts most between Minecraft versions (it was
   reworked again in 1.21.2+). If you ever bump `minecraft_version` past 1.21.1, this is the first
   place to check.

## How to build (one command, not manual coding)
1. Install **JDK 21** if you don't have it.
2. Open this folder in IntelliJ IDEA (Community is fine) with the Fabric plugin, OR just run from a terminal:
   ```
   gradle wrapper --gradle-version 8.8
   ./gradlew build
   ```
   (if you don't have `gradle` installed, install it once from https://gradle.org/install/ — after that
   every future build is just `./gradlew build`)
3. Your finished mod jar appears in `build/libs/statsmod-1.0.0.jar`. Drop it in your `mods` folder
   alongside Fabric API and Fabric Loader for 1.21.1.

## Commands reference
| Command | Effect |
|---|---|
| `/stats` | Reminds you of the M key / syncs your data |
| `/skills` | Reminds you of the N key |
| `/giveexp <amount>` | (op) Grants EXP to yourself |
| `/giveskill <id>` | (op) e.g. `/giveskill instant_regeneration` |
| `/rerolltraits` | (op) Force re-roll trait/perk/race |
