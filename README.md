<p align="center">
  <img src="assets/cover.png" alt="Perfect Parry cover image" width="360">
</p>

<h1 align="center">Perfect Parry</h1>

<p align="center">
  A configurable, timing-based shield combat enhancement mod for Minecraft Java Edition 1.21.1 (Fabric).
</p>

| | |
|---|---|
| **Developer** | Foxen Studio |
| **Mod ID** | `perfect_parry` |
| **Minecraft** | Java Edition 1.21.1 |
| **Mod loader** | Fabric Loader 0.16.x |
| **Version** | 0.2.0 |
| **Status** | First release. Playable prototype; real multiplayer is not yet verified (see [Known limitations](#compatibility-and-known-issues)). |
| **License** | Code: **GPL-3.0-only**. Cover artwork: separately copyrighted, not GPL (see [Credits and License](#credits-and-license)). |

---

## Table of Contents

- [About the Project](#about-the-project)
- [Download](#download)
- [Features](#features)
  - [Perfect Parry timing](#perfect-parry-timing)
  - [Arrow reflection and damage accumulation](#arrow-reflection-and-damage-accumulation)
  - [Ordinary shield blocking](#ordinary-shield-blocking)
  - [Shield spam penalty](#shield-spam-penalty)
  - [Melee parry and stun](#melee-parry-and-stun)
  - [Mace interaction](#mace-interaction)
  - [Mace shield break](#mace-shield-break)
  - [Testing dummy and dummy AI](#testing-dummy-and-dummy-ai)
  - [Combat sounds](#combat-sounds)
- [Not Implemented](#not-implemented)
- [Changelog](#changelog)
- [Configuration](#configuration)
  - [Settings reference](#settings-reference)
  - [Configuration authority and synchronization](#configuration-authority-and-synchronization)
  - [Config files](#config-files)
- [Commands](#commands)
- [Installation](#installation)
- [Development](#development)
- [Multiplayer](#multiplayer)
- [Testing Performed](#testing-performed)
- [Compatibility and Known Issues](#compatibility-and-known-issues)
- [Roadmap](#roadmap)
- [Credits and License](#credits-and-license)
- [Contribution and Feedback](#contribution-and-feedback)

---

## About the Project

**Perfect Parry** adds a timing layer to Minecraft's existing shield. It does not replace shield combat: ordinary blocking, axe disables, shield durability and knockback all stay vanilla. On top of that, a defender who raises the shield at the right moment is rewarded with a *Perfect Parry*:

- an arrow is reflected back to its shooter with bonus damage,
- a melee attacker is stunned,
- a mace attacker is bounced away and temporarily interrupted.

Every numbers-driven part of the mechanic (timing window, reflection speed, bonuses, reduction, stun, penalty, knockback, interruption) is controlled by server-owned configuration, so a pack or server admin can tune the mod from subtle to dramatic without touching code. All results are calculated on the server; clients only receive the synced configuration and feedback messages.

The project's focus is a stable, configurable, server-authoritative prototype. Version 0.2.0 adds a combat sound system, a combat-capable testing dummy, the mace shield-break mechanic and a new Stunned icon based on the supplied swirl-and-stars artwork. The client presentation is the custom **Stunned** status effect, which shakes the first-person camera, shows the custom icon and plays a sound when it is applied.

---

## Download

**Current source version: Perfect Parry 0.2.0** (`main` branch, `gradle.properties` `mod_version=0.2.0`)

- **Build output:** `./gradlew build` produces `build/libs/perfect-parry-0.2.0.jar` (and a `-sources.jar`).
- **Published releases:** <https://github.com/FoxenStudio/Perfect-Parry/releases>. The latest published release is 0.1.2; 0.2.0 is in the source tree and is built with the command above.
- **Requirements:** Minecraft Java Edition 1.21.1, Fabric Loader 0.16.0 or newer, Fabric API for 1.21.1 and Java 21. Cloth Config and Mod Menu are optional client-side extras for the configuration screen. See [Installation](#installation).
- Release assets are only the compiled mod JAR. The source code is in this repository (`main` branch); no sources JAR or development files are attached to releases.

---

## Features

All features below are implemented in 0.2.0 and present in the source and the built JAR. What could and could not be verified at runtime is listed in [Testing Performed](#testing-performed).

### Perfect Parry timing

- A Perfect Parry window starts on the tick a shield is raised (the tick shield use begins).
- If a valid incoming hit lands **within the parry window**, it is a Perfect Parry. The window is measured from the start of the shield raise and counts the tick elapsed, so with the default `parryWindowTicks = 8` a hit within 0.4 seconds is a parry. The window can be set from 1 to 100 ticks.
- The whole mechanic is switched off with `parryEnabled = false`. Ordinary shield blocking is never affected by either setting.
- The attack must come from the front (the same horizontal facing check vanilla uses for shield blocks). Hits from behind or the side cannot be parried, and they are also not blocked (vanilla rule).
- **One parry per shield raise.** A successful parry consumes the window. Any further hit while the same shield raise is active, including additional attacks in the same tick, is handled as an ordinary vanilla block.
- Raising the shield outside the timing window gives normal vanilla shield protection.
- **Ping tolerance (players only):** a player's window is extended by `min(pingToleranceTicks, ping_ms / 50)` ticks, i.e. up to 1 extra tick per 50 ms of latency, capped by the configured maximum (default 4). Set `pingToleranceTicks = 0` to disable.
- All checks run on the server inside Fabric's `ServerLivingEntityEvents.ALLOW_DAMAGE` callback, before any shield or damage logic of the hit is processed. Clients do not report parries or damages.

### Arrow reflection and damage accumulation

- A Perfect Parry against an arrow cancels the hit and reflects the arrow **directly toward its original shooter** (aimed at the shooter's center, with gravity compensation so the shot flies straight).
- The arrow keeps its original speed. `projectileSpeedMultiplier` (default `1.0`) only scales the reflected speed if an administrator changes it (clamped to 0.1–5.0 in the config). The Perfect Parry bonus never changes the arrow speed.
- The reflected arrow's owner becomes the parrier, so it can damage the original shooter, and it can be parried again.
- Every successful parry adds a **flat damage bonus** of `arrowDamageBonus` (default **+2 damage**, not speed) to that projectile. The accumulated bonus is stored on the projectile, persisted in its NBT, and is capped at `maxArrowBonus` (default **+4 damage**). Repeated reflections keep adding the bonus until it reaches the cap and never exceed it.
- The bonus is applied as extra damage when the reflected arrow hits, on top of the normal arrow damage for its current speed (base damage + accumulated bonus). No new arrows are created; exactly one arrow entity is reflected per parry.
- **Reflectable projectiles:** arrows (`ArrowEntity`, including tipped arrows) and spectral arrows. Tridents and other projectiles are not reflected; they use the ordinary block rules below.
- If `projectileReflectionEnabled` is `false`, a Perfect Parry against an arrow simply blocks it cleanly: damage is cancelled and the arrow is deflected with vanilla behavior. No reflection, no speed change, no damage bonus.

### Ordinary shield blocking

- Ordinary (non-perfect) shield behavior stays vanilla: the shield must have been raised for the vanilla warm-up (5 ticks) to block, arrows bounce off with reduced speed, and no parry bonus is ever granted.
- `normalBlockDamageReduction` (default **100 %**) sets how much projectile damage an ordinary block absorbs. `100` is full vanilla blocking. At `50`, half of the projectile's damage still reaches the defender through the shield; at `0`, an ordinary block absorbs nothing.
- This applies to ordinary blocks only. A Perfect Parry always negates the whole hit.

### Shield spam penalty

- Quick shield toggling is tracked per entity on the server. Releasing the shield after holding it longer than `shieldSpamMinHoldTicks` (default 8 ticks) is never counted as spam; only "spammy" raises, i.e. releasing the shield after holding it for 8 ticks or fewer, are counted.
- When `shieldSpamThreshold` (default 5) spammy raises happen within `shieldSpamWindowTicks` (default 40 ticks), the spammer receives a shield penalty:
  - the shield goes on item cooldown for `round(100 × shieldPenaltyMultiplier)` ticks. The vanilla axe shield disable is 100 ticks, so the default `0.5` gives **50 ticks (2.5 s)**, i.e. half the vanilla disable duration,
  - the shield is lowered immediately.
- The penalty never re-triggers while it is already active (the cooldown prevents shield use anyway).
- Any effective block (ordinary or perfect) resets the spam streak, so normal defensive play (holding the shield, blocking hits) never accumulates spam.
- `shieldSpamThreshold` must be between 2 and 50; lower values are clamped up. To turn the penalty off, set `shieldPenaltyMultiplier = 0` (no cooldown is applied at all).

### Melee parry and stun

- When a defender with an active parry window is hit by a direct melee attack (an attack whose damage source is the attacking entity), the hit is cancelled before any damage is applied, and the attacker is stunned.
- Stun duration formula: `clamp(round(incoming damage × stunMultiplier), minStunTicks, maxStunTicks)`.
  Defaults: `stunMultiplier = 4`, `minStunTicks = 24`, `maxStunTicks = 24` (a fixed 1.2 s for now). `stunMultiplier = 0` disables the stun; `stunEffectEnabled = false` also turns the parry stun off.
- The stun is applied as the custom **Stunned** status effect (`perfect_parry:stunned`). Its icon is the supplied swirl-and-stars artwork, recreated as a 32×32 RGBA status effect texture at `assets/perfect_parry/textures/mob_effect/stunned.png` and rendered in the status effect HUD like any vanilla effect.
- While the effect is active the player cannot do anything: attacks are rejected, right-click use of items, blocks and entities is rejected, shield raising/item use is stopped every tick, block breaking is cancelled, and horizontal movement and jumping are stopped. Gravity still applies.
- The first-person camera shakes while the effect is active. The shake offset is added per frame and never stored, so the view returns to normal by itself when the effect ends.
- Applying a stun plays the centralized stun activation sound (see [Combat sounds](#combat-sounds)).
- Only player attackers get the Stunned effect. A parried mob's attack is still cancelled, but mobs are not stunned.
- **Shield disable:** a parried melee hit also disables the defender's shield (the shield that performed the parry) for `clamp(round(incoming damage × shieldDisableMultiplier), minShieldDisableTicks, maxShieldDisableTicks)` ticks. Defaults: `shieldDisableMultiplier = 8`, `minShieldDisableTicks = 20`, `maxShieldDisableTicks = 160` (up to 8 s). A 6-damage hit disables the shield for 48 ticks (2.4 s); a 20-damage hit is capped at 160 ticks (8 s). The cooldown is the same shield item cooldown vanilla uses for an axe disable, and the raised shield is lowered immediately. Set `shieldDisableMultiplier = 0` to turn it off.
- The Stunned effect is cleared when the attacker respawns or disconnects. Parry and spam state are reset on join, respawn, disconnect and server stop; a dummy resets its state when it is removed.

### Mace interaction

Handled separately from the general melee parry (own handler, `MaceParryHandler`):

- Detection: the attacker's main-hand item is a mace (`MaceItem`) and `maceInteractionEnabled` is `true`.
- On a Perfect Parry against a mace attack, before any damage is applied:
  - the attack is cancelled completely, the defender takes no damage,
  - the attacker is knocked backward, horizontally away from the defender, with `maceKnockbackStrength` (default `2.0`; 0 disables the knockback),
  - the attacker gets the Stunned effect for `maceInterruptionTicks` (default `40` ticks = 2.0 s),
  - the defender's shield is disabled with the same damage-based formula as a melee parry (up to 8 s by default),
  - duplicate damage, knockback and attack events are prevented because the whole resolution happens once in the single damage interception point and the attack callback.
- If `maceInteractionEnabled` is `false`, maces fall back to the general melee parry (stun instead of knockback).

### Mace shield break

A mace that hits a raised shield without a Perfect Parry disables the shield, similar to an axe.
The effect is governed by `maceShieldBreakEnabled` (default `true`). The duration depends on the
attacker's fall distance and on the shield's remaining durability.

**Mathematical model** (`ParryRules.maceShieldBreakTicks`):

1. **Fall factor** `F = min(1, d / (2h))`, where `d` is the attacker's fall distance in blocks
   and `h` is `maceShieldBreakFallHalfDistance` (default `5` blocks). `F` starts at `0` with no
   fall, equals `0.5` after falling `h` blocks and saturates at `1` at `2h = 10` blocks. A linear
   ramp with a saturation point was chosen because the first blocks of a fall add the largest
   effect, and a fall from any height must not produce an unbounded disable. The saturation point
   is derived from `h` itself, so no extra arbitrary constant is introduced.
2. **Durability factor** `D = 1 - remaining / max`, clamped to `[0, 1]`. A fresh shield gives `0`;
   a nearly broken shield gives close to `1`. A weaker shield is disabled longer. If the shield
   has no durability information, `D = 0`.
3. **Weighted effect** `E = clamp((1 - w) × F + w × D, 0, 1)`, where `w` is
   `maceShieldBreakDurabilityWeight` (default `0.3`). Fall distance is the primary factor (70 %)
   and durability is the secondary factor (30 %).
4. **Duration** `ticks = clamp(round(min + (max - min) × E), min, max)`, where `min` is
   `maceShieldBreakMinTicks` (default `40` = **2 s**) and `max` is `maceShieldBreakMaxTicks`
   (default `160` = **8 s**).

With the defaults:

| Fall distance | Shield durability | `F` | `D` | Duration |
|---|---|---|---|---|
| 0 blocks | 100 % (336/336) | 0.000 | 0.0 | 40 ticks = 2.0 s |
| 5 blocks | 100 % | 0.500 | 0.0 | 82 ticks = 4.1 s |
| 10 blocks | 100 % | 1.000 | 0.0 | 124 ticks = 6.2 s |
| 10 blocks | 50 % (168/336) | 1.000 | 0.5 | 142 ticks = 7.1 s |
| ≥ 10 blocks | broken (0/336) | 1.000 | 1.0 | 160 ticks = 8.0 s |

The formula is monotonic in both inputs and clamped to exactly `[min, max]`, so invalid inputs
(negative or non-finite fall, missing durability, reversed bounds) cannot produce invalid values.
The result is unit-tested in `ParryRulesTest`. The disable uses the same vanilla shield item
cooldown as an axe disable and is applied after the blocked hit is processed, so the shield still
blocks the triggering hit and then drops. The event plays a shield break sound and shows the
message "Shield broken by mace (X s)". The config screen offers all four formula parameters.

### Testing dummy and dummy AI

A dedicated NPC for testing the mod and for live combat practice. It is a testing tool, not
balanced gameplay content.

**General behaviour**

- Carries a vanilla shield in its offhand and a sword plus full armor in its main hand and armor
  slots. It can move, chase, attack and parry like a combat mob.
- Cannot die: its health never drops below 1, its shield takes no durability damage and never drops.
  After 20 ticks without damage it returns to full health so the result of a test is easy to see.
- Cannot be pushed or knocked back.
- **Uses the exact same parry implementation as players** (`ParryService`). There is no separate
  simulated parry system: the dummy decides when to raise its shield and swing, and every hit goes
  through the identical timing, reflection, stun, mace and penalty code path.
- The dummy does not learn; it applies its mode and difficulty rules directly.

**Combat modes** (`/dummy mode …` or `/pp dummy mode …`)

| Mode | Shield and parry | Movement | Attacks |
|---|---|---|---|
| `defensive` | Raises its shield against melee and arrow threats (same as before) | Approaches the target when farther than 4 blocks | Never starts an attack |
| `aggressive` | Never raises its shield | Chases the target | Swings when in reach, on cooldown |
| `balanced` (default) | Raises its shield against threats | Chases the target | Swings when in reach, on cooldown |
| `passive` | Never raises its shield | Stands still | Never attacks |
| `training` | Depends on the training sub-mode | Chases the target | Swings with full animation and sound, **deals no damage** |

Training sub-modes: `/dummy mode training aggressive` (default, no shield — best for practicing
Perfect Parry timing against a fake attacker) and `/dummy mode training defensive` (shield and
parry behaviour plus harmless attacks).

**Equipment scaling** (`DummyEquipment`, applied when the dummy is summoned or its difficulty changes)

| Difficulty | Parry window | Attack damage | Armor | Sword | Enchantments |
|---|---|---|---|---|---|
| Easy | `parryWindow × 2` | `× 0.75` | Leather | Wooden | none |
| Normal | `parryWindow × 1` | `× 1.0` | Iron | Iron | Protection I, Unbreaking I, Sharpness I |
| Hard | `parryWindow × 0.5` | `× 1.25` | Diamond | Diamond | Protection II, Unbreaking II, Sharpness II, Fire Aspect I |
| Expert | `parryWindow × 0.4` | `× 1.5` | Netherite | Netherite | Protection IV, Unbreaking III, Thorns II, Sharpness V, Fire Aspect II |

Difficulty changes the dummy's parry window, equipment and attack damage only; it never changes the
server configuration. Attack damage is `dummyAttackDamage` (default `4.0`) times the difficulty
multiplier; the attack cooldown is `dummyAttackCooldownTicks` (default `20` ticks).

**Targeting and AI switches**

- Without an explicit target, the dummy fights the nearest alive, non-spectator, non-creative player
  within `dummyAggroRange` (default `16` blocks).
- `/dummy target <player>` fixes the target to one player (stored in NBT as a UUID);
  `/dummy target clear` returns to nearest-player targeting.
- Setting `dummyAiEnabled = false` stops all movement and attacks; the dummy then only parries.
- A newly summoned dummy gets the `dummyDefaultDifficulty` (default Normal) and `dummyDefaultMode`
  (default Balanced) config values. Mode, training sub-mode, difficulty and target are stored in
  the dummy's NBT.

**How the dummy raises its shield** (`DummyParryBrain`, evaluated every tick):

1. *Melee threat:* a player within 3.4 blocks is aiming at the dummy (look direction dot product
   ≥ 0.8 toward the dummy's center). The dummy raises its shield. It faces its target every tick.
2. *Ranged threat:* an arrow that does not belong to the dummy (within 16 blocks) is flying toward
   it (aim cosine ≥ 0.985) and will arrive within the dummy's parry window + 0.5 ticks.
3. Without a threat, the shield is lowered after 8 ticks.

**How to test by hand** (default Normal difficulty and Balanced mode, window 8 ticks):

1. `/dummy summon` places the dummy 2 blocks in front of you, facing you.
2. In Balanced or Defensive mode, aim at it and walk to melee range. When you come within 3.4
   blocks and look at it, its shield goes up. Hit it within the window (0.4 s on Normal) →
   **Perfect Parry**: your hit is cancelled and you are stunned for `damage × 4` ticks (24 ticks
   with an iron sword's 6 damage). Hit it again while its shield is up, or after the window →
   ordinary block. Look away or step back for about half a second to reset the window.
3. In Aggressive or Balanced mode, stand within reach: the dummy chases and swings at you. Its
   attacks can be parried by your shield.
4. `/dummy mode training aggressive` makes the dummy attack you with full swing animations but no
   damage — practice Perfect Parry timing safely. `/dummy mode training defensive` adds its shield.
5. `/dummy difficulty easy|normal|hard|expert` changes its parry window, armor and sword.
6. `/dummy target <player>`, `/dummy target clear`, `/dummy heal`, `/dummy reset` and `/dummy info`
   control targeting, health and state.
7. Try a mace on its raised shield without a Perfect Parry: the shield is disabled for 2–8 s
   depending on your fall distance and the shield durability (see [Mace shield break](#mace-shield-break)).
8. Shoot it with a bow: the arrow is reflected to you with the accumulated damage bonus.

### Combat sounds

All combat sounds are played through one class, `CombatSounds`. Each sound uses the vanilla
`PLAYERS` sound category, so the client's sound sliders and volume settings are respected. A sound
is played once per resolved event from the server, never per tick or per packet.

| Event | Sound event | Notes |
|---|---|---|
| Shield spam penalty | `entity.player.breath` (`ENTITY_PLAYER_BREATH`, the vanilla "player_breathe" sound) | Played once when the penalty triggers |
| Stun activation | `entity.player.hurt_drown` | Played once when the Stunned effect is applied |
| Successful Perfect Parry | `block.note_block.bell` | Played once for projectile, melee or mace parries |
| Mace shield break | `item.shield.break` | Played once when a mace breaks a shield |

Sound switches: `combatSoundsEnabled` (master), `soundVolume` (0.0–2.0, default 1.0) and one
toggle per event (`parrySoundEnabled`, `stunSoundEnabled`, `shieldSpamSoundEnabled`,
`maceShieldBreakSoundEnabled`).

---

## Not Implemented

The following are **not** implemented:

- Spears and any spear mechanics.
- New weapons, items or blocks unrelated to shield parrying.
- Custom particles or custom sound files (sounds reuse vanilla sound events).
- An elaborate configuration GUI. Only a simple Cloth Config screen is provided, and only when
  Cloth Config (and Mod Menu) are installed.
- Mob attackers are not stunned or bounced by the melee/mace parry (their hit is cancelled; the
  stun/interruption applies to players only; the dummy also does not receive the Stunned effect).
- A `/pp config set` command. The JSON file (or the in-game screen in singleplayer) is the way to
  change gameplay settings.
- Dummy pathfinding across complex obstacles, jumping, or using ranged weapons; the dummy walks
  on the ground with vanilla mob navigation.

## Changelog

### 0.2.0

- Replaced the Stunned icon with the supplied swirl-and-stars artwork (32×32 RGBA texture).
- Added the mace shield-break mechanic with a documented, unit-tested formula based on fall
  distance and shield durability (2–8 s).
- Expanded the dummy into a combat NPC with equipment tiers (leather to enchanted netherite),
  five combat modes, training sub-modes, targeting, healing, reset and difficulty commands.
- Added a centralized combat sound system with configurable volume and per-event switches.
- Added configuration options for mace shield breaking, dummy AI and combat sounds, with validation
  and Cloth Config entries.
- Added the `/dummy` command root (the existing `/pp dummy` commands remain available).

### 0.1.2

- Custom Stunned status effect, camera shake fix, full action lock, shield disable based on damage,
  Mace buff and configuration for the stun effect.

---

## Configuration

### Settings reference

Gameplay configuration lives in `config/perfect_parry.json` on the server (or in the world's integrated server in singleplayer). The file is created with defaults on first start. Every value is validated on load and on change: out-of-range numbers are clamped into their allowed range, non-finite numbers and `null` values are replaced with defaults, and `maxStunTicks` is raised to `minStunTicks` if it is lower. A file that is not valid JSON is backed up to `perfect_parry.json.invalid` and defaults are used.

**Required gameplay settings**

| Setting (JSON key) | Default | Valid range | Description |
|---|---|---|---|
| Perfect Parry enabled (`parryEnabled`) | `true` | boolean | Master switch for the Perfect Parry mechanics (arrows, melee, mace). Vanilla shield blocking keeps working when disabled. The separate shield spam penalty is governed by `shieldPenaltyMultiplier`. |
| Parry timing window (`parryWindowTicks`) | `8` | 1–100 ticks | Time after raising the shield in which a hit counts as a Perfect Parry. 20 ticks = 1 s. |
| Projectile reflection (`projectileReflectionEnabled`) | `true` | boolean | Reflect a parried arrow back to its shooter. When off, a parried arrow is only cleanly blocked. |
| Projectile speed multiplier (`projectileSpeedMultiplier`) | `1.0` | 0.1–5.0 | Multiplier for the reflected arrow's original speed. `1.0` preserves the speed. |
| Arrow damage bonus (`arrowDamageBonus`) | `2.0` | 0–50 | Bonus damage added per successful parry of that projectile. |
| Maximum arrow bonus (`maxArrowBonus`) | `4.0` | 0–100 | Cap for the accumulated arrow bonus across repeated reflections. |
| Normal block damage reduction (`normalBlockDamageReduction`) | `1.0` | 0.0–1.0 | Fraction of projectile damage absorbed by an ordinary shield block (`1.0` = 100 %, full vanilla blocking). |
| Shield spam threshold (`shieldSpamThreshold`) | `5` | 2–50 | Number of quick shield raises within the spam window that triggers the penalty. |
| Shield penalty multiplier (`shieldPenaltyMultiplier`) | `0.5` | 0.0–5.0 | Penalty duration = `round(100 × multiplier)` ticks (vanilla axe disable = 100 ticks). `0.5` = 50 ticks. `0` disables the penalty (no cooldown is applied). |
| Stun multiplier (`stunMultiplier`) | `4.0` | 0–100 | Stun ticks per point of incoming damage (`0` disables the stun). |
| Minimum stun duration (`minStunTicks`) | `24` | 0–200 ticks | Lower clamp for the stun. |
| Maximum stun duration (`maxStunTicks`) | `24` | 0–400 ticks | Upper clamp for the stun (default 24 = fixed 1.2 s). |
| Shield disable multiplier (`shieldDisableMultiplier`) | `8.0` | 0–100 | Shield disable ticks per point of incoming melee damage (`0` disables the shield disable). |
| Minimum shield disable (`minShieldDisableTicks`) | `20` | 0–400 ticks | Lower clamp for the shield disable after a parried melee hit. |
| Maximum shield disable (`maxShieldDisableTicks`) | `160` | 0–400 ticks | Upper clamp for the shield disable after a parried melee hit (160 ticks = 8 s). |
| Mace interaction (`maceInteractionEnabled`) | `true` | boolean | Special mace parry (knockback + interruption). When off, maces use the general melee parry. |
| Mace knockback strength (`maceKnockbackStrength`) | `2.0` | 0.0–5.0 | Knockback applied to an attacker whose mace attack was parried (`0` = no knockback). |
| Mace interruption duration (`maceInterruptionTicks`) | `40` | 0–400 ticks | How long the mace attacker gets the Stunned effect. |
| Mace shield break enabled (`maceShieldBreakEnabled`) | `true` | boolean | When a mace hits a raised shield without a Perfect Parry, disable the shield like an axe. |
| Mace shield break minimum (`maceShieldBreakMinTicks`) | `40` | 0–400 ticks | Minimum shield disable after a mace shield break (40 ticks = 2 s). |
| Mace shield break maximum (`maceShieldBreakMaxTicks`) | `160` | 0–400 ticks | Maximum shield disable after a mace shield break (160 ticks = 8 s). |
| Mace shield break fall half-distance (`maceShieldBreakFallHalfDistance`) | `5.0` | 0.5–100 blocks | Fall distance `h` where the fall factor reaches 0.5; the factor saturates at `2h`. |
| Mace shield break durability weight (`maceShieldBreakDurabilityWeight`) | `0.3` | 0.0–1.0 | Weight `w` of shield durability in the formula (the rest comes from fall distance). |

**Additional gameplay settings**

| Setting (JSON key) | Default | Valid range | Description |
|---|---|---|---|
| Ping tolerance (`pingToleranceTicks`) | `4` | 0–40 ticks | Maximum extra window ticks for players: `min(this, ping_ms / 50)`. `0` disables. |
| Shield spam window (`shieldSpamWindowTicks`) | `40` | 5–200 ticks | Time window in which quick shield raises are counted. |
| Shield spam minimum hold (`shieldSpamMinHoldTicks`) | `8` | 0–100 ticks | Releasing the shield after holding it longer than this is never counted as spam. |
| Feedback messages (`feedbackMessagesEnabled`) | `true` | boolean | Send parry, stun and shield penalty results to the affected players (action bar). |
| Default dummy difficulty (`dummyDefaultDifficulty`) | `"NORMAL"` | `EASY`, `NORMAL`, `HARD` | Difficulty given to newly summoned testing dummies. |
| Stun effect enabled (`stunEffectEnabled`) | `true` | boolean | When `true`, parries apply the custom "Stunned" status effect and `/pp effect give` can give it. When `false`, parries do not stun and the command is rejected. While active, the effect blocks attacks, item/block/entity use, shield raising, block breaking, movement and jumping, and shakes the first-person camera. |
| Dummy AI enabled (`dummyAiEnabled`) | `true` | boolean | When `true`, dummies use their combat modes (chase and attack). When `false`, they stand still and only parry. |
| Default dummy mode (`dummyDefaultMode`) | `"BALANCED"` | `DEFENSIVE`, `AGGRESSIVE`, `BALANCED`, `PASSIVE`, `TRAINING` | Combat mode of newly summoned dummies. |
| Dummy attack damage (`dummyAttackDamage`) | `4.0` | 0.0–100 | Base dummy attack damage, multiplied by the difficulty damage multiplier (0.75–1.5). Training mode never deals damage. |
| Dummy attack cooldown (`dummyAttackCooldownTicks`) | `20` | 5–200 ticks | Delay between two dummy attacks (20 ticks = 1 s). |
| Dummy aggro range (`dummyAggroRange`) | `16.0` | 3.0–64.0 blocks | Search radius for a target when no explicit target is set. |
| Combat sounds enabled (`combatSoundsEnabled`) | `true` | boolean | Master switch for all combat sounds. |
| Combat sound volume (`soundVolume`) | `1.0` | 0.0–2.0 | Volume multiplier applied to every combat sound (0.0 = silent). |
| Perfect Parry sound (`parrySoundEnabled`) | `true` | boolean | Play a bell sound on a successful Perfect Parry. |
| Stun sound (`stunSoundEnabled`) | `true` | boolean | Play a sound when the Stunned effect is applied. |
| Shield spam sound (`shieldSpamSoundEnabled`) | `true` | boolean | Play the vanilla player breathe sound on the shield spam penalty. |
| Mace shield break sound (`maceShieldBreakSoundEnabled`) | `true` | boolean | Play the vanilla shield break sound on a mace shield break. |

**Client presentation preference** (separate file `config/perfect_parry-client.json`, never synced, no gameplay effect)

| Setting | Default | Description |
|---|---|---|
| `showActionBarFeedback` | `true` | Show Perfect Parry, stun and penalty messages on this client's action bar. |

### Configuration authority and synchronization

- **Singleplayer:** the integrated server owns `config/perfect_parry.json`, so the world owner controls gameplay. The Cloth Config screen (Mod Menu → Perfect Parry → Config) edits a copy of the server config and applies it to the integrated server when saved.
- **Multiplayer:** the server administrator owns the file on the server. On join and after every configuration change, the server sends the full validated configuration to every connected client (`ConfigSyncPayload`). The client stores this synced copy only for display and validation purposes.
- **Clients cannot override gameplay settings.** No client field affects a combat decision; the server computes every parry, reflection, bonus, stun, knockback and penalty. In multiplayer the Cloth Config screen is shown read-only ("server, read-only"). The only client-editable option is the local presentation preference above.
- The server-side config screen and `/pp config reload` require permission level 2 (operator).
- Changing the file on disk takes effect after a server restart or `/pp config reload` (operators). The reload validates the file, rewrites it normalized if needed, and re-syncs the new values to all players.

### Config files

| File | Owner | Purpose |
|---|---|---|
| `config/perfect_parry.json` | Server (world owner in singleplayer) | All gameplay settings. |
| `config/perfect_parry.json.invalid` | Server | Backup of a file that could not be parsed (created on demand). |
| `config/perfect_parry-client.json` | Local client | Presentation preference only (`showActionBarFeedback`). |

Example `config/perfect_parry.json`:

```json
{
  "parryEnabled": true,
  "parryWindowTicks": 8,
  "projectileReflectionEnabled": true,
  "projectileSpeedMultiplier": 1.0,
  "arrowDamageBonus": 2.0,
  "maxArrowBonus": 4.0,
  "normalBlockDamageReduction": 1.0,
  "shieldSpamThreshold": 5,
  "shieldPenaltyMultiplier": 0.5,
  "stunMultiplier": 4.0,
  "minStunTicks": 24,
  "maxStunTicks": 24,
  "shieldDisableMultiplier": 8.0,
  "minShieldDisableTicks": 20,
  "maxShieldDisableTicks": 160,
  "maceInteractionEnabled": true,
  "maceKnockbackStrength": 2.0,
  "maceInterruptionTicks": 40,
  "maceShieldBreakEnabled": true,
  "maceShieldBreakMinTicks": 40,
  "maceShieldBreakMaxTicks": 160,
  "maceShieldBreakFallHalfDistance": 5.0,
  "maceShieldBreakDurabilityWeight": 0.3,
  "pingToleranceTicks": 4,
  "shieldSpamWindowTicks": 40,
  "shieldSpamMinHoldTicks": 8,
  "feedbackMessagesEnabled": true,
  "dummyDefaultDifficulty": "NORMAL",
  "stunEffectEnabled": true,
  "dummyAiEnabled": true,
  "dummyDefaultMode": "BALANCED",
  "dummyAttackDamage": 4.0,
  "dummyAttackCooldownTicks": 20,
  "dummyAggroRange": 16.0,
  "combatSoundsEnabled": true,
  "soundVolume": 1.0,
  "parrySoundEnabled": true,
  "stunSoundEnabled": true,
  "shieldSpamSoundEnabled": true,
  "maceShieldBreakSoundEnabled": true
}
```

---

## Commands

All commands require permission level 2 (game master / operator, i.e. `/op` on a server or cheats enabled in singleplayer). Commands that target "the nearest dummy" search within 64 blocks of the command source.

Every dummy command is available both as `/dummy …` and as `/pp dummy …`; the two forms are identical.

| Command | Description |
|---|---|
| `/dummy summon` | Summons a testing dummy 2 blocks in front of you, facing you, with `dummyDefaultDifficulty` and `dummyDefaultMode`. Players only. |
| `/dummy remove` | Removes the nearest dummy within 64 blocks. When run from the server console or a command block, removes every loaded dummy in that dimension. |
| `/dummy heal` | Restores the nearest dummy to full health and resets its shield/parry state. |
| `/dummy reset` | Resets the nearest dummy: health, shield, target, combat mode and difficulty go back to the configured defaults. |
| `/dummy info` | Shows the nearest dummy's difficulty, mode, health and target. |
| `/dummy difficulty easy` | Sets the nearest dummy to Easy (window × 2, leather armor, wooden sword). |
| `/dummy difficulty normal` | Sets the nearest dummy to Normal (window × 1, iron armor, iron sword). |
| `/dummy difficulty hard` | Sets the nearest dummy to Hard (window × 0.5, diamond armor and sword). |
| `/dummy difficulty expert` | Sets the nearest dummy to Expert (window × 0.4, enchanted netherite armor and sword). |
| `/dummy mode defensive` | Defensive mode: raises its shield and parries, approaches the target, never starts an attack. |
| `/dummy mode aggressive` | Aggressive mode: chases and attacks, never raises its shield. |
| `/dummy mode balanced` | Balanced mode: shield and parry when threatened, chases and attacks otherwise (default). |
| `/dummy mode passive` | Passive mode: stands still, no shield, no attacks. |
| `/dummy mode training [aggressive\|defensive]` | Training mode: attacks with full animation but **no damage**. Default sub-mode is `aggressive` (no shield); `defensive` adds shield and parry behaviour. |
| `/dummy target <player>` | Fixes the nearest dummy's target to one player (stored in NBT). |
| `/dummy target clear` | Clears the fixed target; the dummy fights the nearest player within `dummyAggroRange`. |
| `/pp effect give <targets> [seconds]` | Gives the Stunned effect to the target player(s) for the given time in seconds (default 5 s). Requires `stunEffectEnabled = true`. |
| `/pp effect clear <targets>` | Removes the Stunned effect from the target player(s). |
| `/pp config reload` | Reloads `config/perfect_parry.json` from disk, validates it, rewrites it normalized if needed, and syncs it to all players. |

Examples:

```text
/dummy summon
/dummy mode defensive
/dummy mode aggressive
/dummy mode balanced
/dummy mode passive
/dummy mode training
/dummy mode training aggressive
/dummy mode training defensive
/dummy difficulty easy
/dummy difficulty normal
/dummy difficulty hard
/dummy difficulty expert
/dummy target Steve
/dummy target clear
/dummy heal
/dummy reset
/dummy info
/dummy remove
/pp effect give @s 3
/pp effect clear @s
/pp config reload
```

Removing a dummy is safe at any time, including in the middle of combat or while it is mid-parry: the entity is discarded and its state is cleaned up. Dummies are persistent entities and stay loaded with their chunk; they are not saved across removal.

---

## Installation

### Requirements

| Component | Version | Required? |
|---|---|---|
| Minecraft Java Edition | 1.21.1 | required |
| Fabric Loader | 0.16.0 or newer (developed with 0.16.14) | required |
| Fabric API | 0.116.19+1.21.1 or compatible for 1.21.1 | required |
| Java | 21 or newer | required |
| Cloth Config | 15.0.140 (for 1.21.1) | optional, client side — enables the configuration screen |
| Mod Menu | 11.0.5 (for 1.21.1) | optional, client side — adds the entry to the mod list that opens the screen |

The mod must be installed on the **server** (the gameplay logic is server-side). Clients joining a modded server do not need the mod to play, but they need it to see the action bar feedback and to use the configuration screen. On a server, Fabric API is required; Cloth Config and Mod Menu are not needed on the server.

### Steps

1. Install **Fabric Loader** for Minecraft 1.21.1 (the official Fabric installer).
2. Download **Fabric API** for 1.21.1 and place it in your `mods` folder.
3. Get the **Perfect Parry** JAR: download the latest JAR from the [releases page](https://github.com/FoxenStudio/Perfect-Parry/releases) or build 0.2.0 yourself (see [Development](#development); the build produces `build/libs/perfect-parry-0.2.0.jar`).
4. Place the mod JAR (e.g. `perfect-parry-0.2.0.jar`) in the `mods` folder:
   - client: `.minecraft/mods/` (or your launcher's profile folder `mods/`),
   - server: the server's `mods/` folder next to `fabric-server-launch.jar`.
5. Optional, client only: add **Cloth Config** and **Mod Menu** for 1.21.1 to the `mods` folder to get the in-game configuration screen. Without them the mod works fully and is configured through `config/perfect_parry.json`.
6. Start the game or server. The server creates `config/perfect_parry.json` with defaults on first start.

Do not install the mod on a Forge or NeoForge instance; it is a Fabric mod.

---

## Development

### Requirements

- **Java 21** (JDK, `JAVA_HOME` must point to it)
- Internet access the first time Gradle runs (to download dependencies)
- No separate Gradle installation: the Gradle wrapper (Gradle 8.10.2) is included

### Build

```bash
# Windows (cmd / PowerShell)
gradlew.bat build

# Windows (Git Bash), Linux, macOS
./gradlew build
```

Result: `build/libs/perfect-parry-0.2.0.jar` (plus a `-sources.jar`).

Other Gradle tasks:

```bash
./gradlew test          # run the unit tests
./gradlew runServer     # start a development dedicated server with the mod (needs run/eula.txt with eula=true)
./gradlew runClient     # start the development client with the mod, Fabric API, Cloth Config and Mod Menu
./gradlew clean build   # full clean build
```

On Windows, `runServer` needs `run/eula.txt` containing `eula=true` (accepting the Minecraft EULA). The `run/` folder is ignored by Git.

### Project structure

```text
perfect-parry/
├── assets/
│   └── cover.png                         Official cover image (unmodified)
├── build.gradle                          Fabric Loom build script
├── gradle.properties                     Versions and mod metadata
├── settings.gradle
├── gradle/wrapper/                       Gradle wrapper 8.10.2
├── src/main/java/com/foxenstudio/perfectparry/
│   ├── PerfectParryMod.java              Common entrypoint: events, config, dummy, commands
│   ├── PerfectParryClient.java           Client entrypoint: packets, feedback, config screen hook
│   ├── config/
│   │   ├── ParryConfig.java              Gameplay settings, defaults, bounds, validation, JSON
│   │   ├── ParryConfigManager.java       Server-owned config file and change listeners
│   │   └── ClientPreferences.java        Local presentation preferences
│   ├── parry/
│   │   ├── ParryRules.java               Pure rules: window, stun, knockback math, clamps
│   │   ├── ParryState.java               Per-entity shield-raise state and parry consumption
│   │   ├── ParryService.java             Central server-side resolver for all attacks
│   │   └── ResidualDamageGuard.java      Guard for the partial ordinary-block damage call
│   ├── projectile/
│   │   ├── ParryProjectileData.java      Per-projectile accumulated bonus (duck interface)
│   │   └── ProjectileReflection.java     Validation, speed handling, reflection execution
│   ├── melee/MeleeParryHandler.java      Melee parry, stun + shield disable application
│   ├── mace/MaceParryHandler.java        Separate mace parry: knockback + interruption + shield disable
│   ├── mace/MaceShieldBreakHandler.java  Mace shield break from fall distance and shield durability
│   ├── sound/CombatSounds.java           Centralized combat sound playback and volume scaling
│   ├── effect/
│   │   ├── StunnedEffect.java            Custom "Stunned" status effect
│   │   └── ModStatusEffects.java         Status effect registration
│   ├── stun/StunManager.java             Stunned effect apply/check helper
│   ├── penalty/ShieldSpamTracker.java    Quick-toggle detection and cooldown penalty
│   ├── network/
│   │   ├── ConfigSyncPayload.java        S2C: validated server config JSON
│   │   ├── ParryFeedbackPayload.java     S2C: result messages (kind + value)
│   │   ├── FeedbackKind.java             Message kinds
│   │   ├── ModNetworking.java            Payload registration and sending
│   │   ├── ClientConfigCache.java        Client copy of the synced config
│   │   └── ClientFeedbackHandler.java    Action bar presentation
│   ├── dummy/
│   │   ├── DummyDifficulty.java          EASY ×2 / NORMAL ×1 / HARD ×0.5 / EXPERT ×0.4
│   │   ├── DummyMode.java                defensive / aggressive / balanced / passive / training
│   │   ├── DummyEquipment.java           Difficulty-scaled armor, swords and enchantments
│   │   ├── DummyParryBrain.java          Shield, movement and attack decisions
│   │   ├── ModEntities.java              Dummy entity registration
│   │   └── ParryDummyEntity.java         The combat-capable dummy entity
│   ├── command/PerfectParryCommands.java /dummy …, /pp dummy …, /pp effect …, /pp config reload
│   ├── integration/
│   │   ├── ModMenuIntegration.java       Mod Menu entry point
│   │   └── ConfigScreens.java            Simple Cloth Config screen (optional dependency)
│   ├── util/ShieldUtils.java             Shield and facing helpers
│   └── mixin/
│       ├── PersistentProjectileEntityMixin.java  Bonus damage on hit, reflection at hit end
│       ├── LivingEntityMixin.java                Shield bypass for partial ordinary-block damage
│       ├── PlayerEntityMixin.java                Rooting, jump and item-use block while Stunned
│       ├── CameraMixin.java                      First-person camera shake while Stunned (client)
│       └── BipedEntityModelMixin.java            Head shake while Stunned (client)
├── src/main/resources/
│   ├── fabric.mod.json                   Mod metadata
│   ├── perfect_parry.mixins.json         Mixin configuration
│   └── assets/perfect_parry/…            Icon and en_us language file
└── src/test/java/com/foxenstudio/perfectparry/  Unit tests (42 tests)
```

### Mixins

Mixins are split between common and client-only:

| Mixin | Target | Purpose |
|---|---|---|
| `PersistentProjectileEntityMixin` | `PersistentProjectileEntity#onEntityHit` | Injects the accumulated parry bonus into the damage call (`@ModifyArg` on `Entity.damage`), and completes a pending reflection at the end of the hit (`@Inject` at `RETURN`) so the reflected arrow leaves the defender toward its shooter. The reflection is armed by the server when the parry is resolved. |
| `LivingEntityMixin` | `LivingEntity#blockedByShield` | Only for the nested, guarded damage call that applies the unblocked share of a projectile hit after a partial ordinary block (`normalBlockDamageReduction < 100 %`). For every other call it immediately returns the vanilla result. |
| `PlayerEntityMixin` | `PlayerEntity#tick`, `PlayerEntity#jump` | While Stunned: zero horizontal velocity, stop shield/item use, block jumping. |
| `CameraMixin` (client) | `Camera#update` | Adds a per-frame shaking offset to camera yaw/pitch while the player has the Stunned effect. Nothing is stored, so the view returns to normal when the effect ends. |
| `BipedEntityModelMixin` (client) | `BipedEntityModel#setAngles` | Shakes the head of a Stunned player in third person. |

No mixin touches vanilla shield timing, blocking, disable or knockback rules.

### Testing

- `./gradlew test` runs the unit tests (`ParryRulesTest`, `ShieldSpamTrackerTest`, `ParryStateTest`, `ParryConfigTest`, `DummyDifficultyTest`, `DummyModeTest`).
- In 0.1.2 the parry gameplay paths were verified at runtime on a development dedicated server (`./gradlew runServer`) with a temporary in-process driver (removed before release). For 0.2.0 the full build and a server start were run; the new mace shield-break and dummy AI runtime paths were not driven in a live session (see [Testing Performed](#testing-performed)).

---

## Multiplayer

- **Server-authoritative.** All decisions are made on the server: the parry window, facing check, reflection, arrow damage bonus, melee stun, mace knockback and interruption, shield spam penalty and all durations. The client sends only normal player input (using the shield, attacking, moving). Client-reported damage or parry results are never used. The `ServerLivingEntityEvents.ALLOW_DAMAGE` callback (and `AttackEntityCallback` for attack blocking) are the only entry points.
- **Configuration sync.** On join the server sends the validated configuration to the player; it is re-sent to everyone after a change (in-game screen in singleplayer, or `/pp config reload`). The client keeps it in a read-only cache and shows it in a read-only screen when connected to a server. Clients cannot change gameplay settings.
- **Result feedback.** The server sends small result messages (`ParryFeedbackPayload`: kind + value) to the affected players, e.g. "Perfect Parry! Arrow reflected", "Your attack was parried! Stunned for 1.2 s", "Your mace was parried! Interrupted for 2.0 s", "Shield disabled: too much shield spam (2.5 s)". Clients render them on the action bar if the server enables `feedbackMessagesEnabled` and the client's local `showActionBarFeedback` is on. These messages are presentation only.
- **Latency.** The parry window is measured on the server. For players, the allowed window gets extra ticks based on the player's measured ping: `min(pingToleranceTicks, ping_ms / 50)`. Set `pingToleranceTicks = 0` for a strict window. The default adds up to 4 ticks (80 ms + 50 ms of base window).
- **Dummy and commands in multiplayer.** Dummies are ordinary server entities: they are visible to all players, parry for real, and can be removed by an operator with `/pp dummy remove`. `/pp` commands use vanilla permission level 2, so they respect server operator settings. Command feedback is broadcast to operators as usual.
- **Dedicated server.** The mod was developed and run on a Fabric dedicated server (`runServer`) with the mod loaded; the dummy mechanics, commands and config file loading were verified there. See the limits below for what was not tested with real remote players.

---

## Testing Performed

This section states exactly what was and was not verified.

### Automated checks (passed)

1. **`./gradlew clean build`** — compiles, runs the unit tests and builds `build/libs/perfect-parry-0.2.0.jar` (about 216 KiB, with refmap). Result: **BUILD SUCCESSFUL**, 42 unit tests, 0 failures, 0 skipped.
   - `ParryConfigTest` (11): defaults valid (including the new mace shield break, dummy AI and sound settings), JSON round trip, partial/invalid/null JSON handled, out-of-range integers clamped, out-of-range and NaN doubles clamped or reset to defaults, `maxStunTicks` raised to `minStunTicks`, `maxShieldDisableTicks` raised to `minShieldDisableTicks`, `maxMaceShieldBreakTicks` raised to `minMaceShieldBreakTicks`, null difficulty falls back to Normal, null mode falls back to Balanced, `copy()` is independent.
   - `ParryRulesTest` (12): parry window includes both boundaries, ping tolerance is bounded, stun scales with damage and is clamped, shield disable scales with damage and is clamped, mace shield break stays in 40–160 ticks, is monotonic in fall distance, accounts for durability and reaches the 8 s cap, mace shield break edge cases (negative/NaN/infinite fall, missing or out-of-range durability, invalid half-distance/weight, reversed bounds), penalty defaults to half the vanilla axe disable, arrow bonus accumulates +2 then +4 and never exceeds the maximum, arrow bonus edge cases, reflected arrow speed preserves the original speed by default, the arrow bonus is flat damage and never changes speed, and the bonus accumulates on damage while the speed stays at the original value.
   - `ParryStateTest` (6): parry only inside the window after a raise, one parry per raise (consumed parry blocks further parries until the shield is raised again), effective block and punishment reset behavior, reset clears everything.
   - `ShieldSpamTrackerTest` (7): five quick toggles trigger the penalty, holding longer than the minimum hold never counts, holding exactly the minimum hold counts as quick, lowering without a tracked raise is not counted, an effective block resets the streak, old toggles expire, a zero threshold disables the penalty; the penalty triggers only once and does not re-trigger while active.
   - `DummyDifficultyTest` (4): Easy ×2, Normal ×1, Hard ×0.5, Expert ×0.4, window is always at least 1 tick, attack damage multipliers scale with difficulty, difficulty ids parse leniently.
   - `DummyModeTest` (2): all five mode ids parse leniently and unknown ids fall back to Balanced, mode ids are lowercase.
2. **Development dedicated server start** (`./gradlew runServer`, Fabric Loader 0.16.14, Fabric API): the 0.2.0 build loads, the config loads (existing files without the new keys receive the new defaults), all command trees register and the server reaches `Done (0.706s)!`, with no mixin or registry errors. The vanilla log line `No data fixer registered for perfect_parry:parry_dummy` is the normal harmless Fabric notice for a custom entity. The two client-only mixins log a harmless "not found in environment SERVER" warning on a dedicated server; they are listed in `perfect_parry.client.mixins.json`. The new icon is packaged at `assets/perfect_parry/textures/mob_effect/stunned.png` (32×32 RGBA).
3. **In-process gameplay test on the dedicated server (0.1.2; temporary driver, removed before commit; fake player + spawned arrow vs. the spawned dummy, real damage pipeline): 24 checks, 24 passed**. This covers the carried-over parry, reflection, stun, mace parry, partial block and shield-spam logic, not the new 0.2.0 features:
   - dummy spawns with a vanilla shield in the offhand, full health, raises its guard when a player aims at it from melee range;
   - melee Perfect Parry cancels the hit, 6 damage → 24-tick stun on the attacker;
   - a second hit in the same shield raise is an ordinary block (no second parry, no stun);
   - an ordinary block after the window blocks damage without a stun, and the guard lowers when the threat is gone;
   - mace Perfect Parry cancels the hit, knocks the attacker away (+X, velocity 1.0), interrupts for 40 ticks;
   - arrow Perfect Parry reflects the arrow back toward the shooter (+2 stored damage bonus, owner = parrier, dummy unharmed); the reflected arrow hits the shooter for base damage + bonus (5 → 7 damage on a 10-health cow); the measured reflected speed (2.41 from 2.5 initial) is vanilla projectile drag, not a parry bonus — the bonus is damage only;
   - ordinary block with `normalBlockDamageReduction = 0.5` deals exactly half of a 6-damage arrow hit (3.0), with 1.0 it deals 0.0, no stun in either case;
   - commands through the real command dispatcher: `/pp dummy difficulty hard` → window 4, a hit 6+ ticks after the guard raise is an ordinary block; `/pp dummy difficulty easy` → window 16, a hit 11+ ticks after the guard raise is still a Perfect Parry (24-tick stun); `/pp dummy difficulty normal` restores window 8; `/pp dummy remove` discards the entity; `/pp config reload` reloads the file;
   - dummy removed cleanly.

### Not verified at runtime (code exists and compiles, but was not exercised in a live client session)

- **The game client**: no graphical client session was run. The Cloth Config / Mod Menu screen, the read-only multiplayer variant of the screen, the client entrypoint and the action bar message rendering were not visually tested.
- **Stunned effect visuals and `/pp effect` command in a live client**: the effect is registered, applied by parries, synced as a status effect, and the server accepts the `/pp effect give|clear` command tree, but the new swirl-and-stars icon, the first-person camera shake and its return to normal were not viewed in a graphical client. The status effect texture is packaged at `assets/perfect_parry/textures/mob_effect/stunned.png`.
- **Mace shield break in live combat (0.2.0)**: the formula, clamping and edge cases are unit-tested and the server starts with the new config keys and event hook, but a mace hit on a real player's raised shield (and the deferred shield drop) was not exercised at runtime. Shield durability is taken from the active shield stack (`maxDamage - damage`).
- **Dummy AI in live combat (0.2.0)**: the mode and difficulty parsing are unit-tested and the dummy entity loads on the server, but chasing, attacking, training-mode no-damage swings, equipment application and the new `/dummy` commands were not exercised with a real client in a live session.
- **Combat sound playback (0.2.0)**: every trigger calls the centralized `CombatSounds` class once per resolved event, and the server starts with the sound config, but the sounds were not listened to in a live client session; volume scaling and the vanilla sound category are applied by construction.
- **Real multiplayer with two or more human players**: server authority and payload registration are in place, but config sync (`ConfigSyncPayload`) and feedback (`ParryFeedbackPayload`) were not observed arriving on a real remote client, and no latency test was performed. The ping tolerance formula is unit-tested only.
- **Player-side shield spam penalty in live combat**: the tracker logic is unit-tested including its thresholds and the "do not re-trigger while active" rule, and the player tick hook is wired, but the full path (spamming a shield as a real player, cooldown applied) was not run with a real player. On dummies the penalty is not triggered by the dummy's own guard (a dummy's guard is not spam-toggled), and it was not exercised in the driver.
- **Attack blocking via `AttackEntityCallback` for a stunned player in real play**: the stun state and its duration were verified; an actual left-click attack by a stunned player was not performed by a human (the fake player does not click).
- **Player death, respawn, disconnect and shield switching during a parry**: handled in code (state is reset on join, respawn, disconnect and server stop; stun entries expire and are pruned) but not individually exercised at runtime.
- **Repeated reflection of the same arrow** (parry → reflect → parried again → cap at +4): the accumulation rule and the cap are unit-tested; on the server only a single reflection (one parry, +2) was run. A second reflection of the same arrow was not driven, and no projectile duplication was observed in that single-reflection run.
- **Exact reflected arrow speed in live flight**: the default multiplier preserves the original speed by construction and is unit-tested (`ParryRules.reflectedArrowSpeed`); the speed of a reflected arrow in a live server run was not measured, only the stored damage bonus (+2) was observed (5 → 7 damage).
- **Dummy difficulty/mode/target persistence across save/reload** and **dummy behaviour for tridents or other non-arrow projectiles** were not run on the server; the NBT save/load and the arrow-only filter exist in code.

---

## Compatibility and Known Issues

- **Minecraft 1.21.1 only** (Fabric). Other versions, Forge and NeoForge are not supported.
- **Mobs are not stunned or bounced.** Only player attackers get the stun and the mace knockback/interruption; for mobs the parried attack is cancelled, nothing more.
- **The perfect-parry window is measured from the tick the shield starts rising**, including the vanilla 5-tick shield warm-up. This means a hit landing 1–4 ticks after raising the shield can be a Perfect Parry even though vanilla would not yet block it. This is intentional (a parry is rewarded for being early), but in very short windows (e.g. Hard dummy) an ordinary block only starts once the vanilla warm-up has passed.
- **Only arrows are reflected.** Tridents, snowballs, eggs, potions, fireballs and other projectiles are handled as ordinary (vanilla) shield blocks.
- **`shieldSpamThreshold` minimum is 2.** Config values below 2 are clamped up, so setting the threshold to 0 or 1 does not disable the penalty; use `shieldPenaltyMultiplier = 0` (no cooldown applied) to turn the penalty off.
- **Stunned prevents all actions.** While the Stunned effect is active a player cannot attack, use items/blocks/entities, raise a shield, break blocks, move horizontally or jump. Gravity still applies. The effect can be given with `/pp effect give`. The effect icon is the swirl-and-stars artwork supplied as a reference, recreated as a 32×32 texture.
- **The dummy is a testing tool.** It can fight, chase and attack, but it never dies, never loses shield durability, has fixed equipment tiers and is not balanced for survival gameplay.
- **Mace shield break uses the defender's remaining shield durability** at the moment the blocked mace hit is processed. The disable is deferred to the end of the same server tick so vanilla still blocks the triggering hit. Dummies follow the same formula using their (undamaged) shield durability.
- **Log line on startup:** `No data fixer registered for perfect_parry:parry_dummy` appears as an ERROR in the log. It is the standard harmless Fabric/vanilla notice for a custom entity and can be ignored.
- **Config screen is optional.** Without Cloth Config and Mod Menu the config is edited through `config/perfect_parry.json` only.
- **Cover artwork is not open source.** GPL-3.0 covers the mod code only. The cover image (`assets/cover.png`) and the mod icon remain separately copyrighted by Foxen Studio, all rights reserved, and are not licensed under GPL-3.0.
- **Not yet verified on a real client or with real remote players** — see [Testing Performed](#testing-performed).

---

## Roadmap

Planned milestones. They are listed to show direction, not as promises.

- **0.2.x — hardening**
  - Test with a real game client and two or more players on a dedicated server with variable latency.
  - Verify the Cloth Config screen, the new Stunned icon and the combat sounds visually.
  - Exercise the mace shield break and the dummy combat modes in live play and tune the defaults.
- **Later / under consideration** (not started, not promised)
  - Spears and other weapon interactions (explicitly out of scope).
  - Contribution guidelines, if external contributions are accepted.
  - Optional settings for mob attackers and additional feedback channels, only if play-testing shows a need.

---

## Credits and License

- **Developer:** Foxen Studio.
- **Built with:** [Fabric](https://fabricmc.net/) (Fabric Loader, Fabric API, Fabric Loom), [Cloth Config](https://modrinth.com/mod/cloth-config) and [Mod Menu](https://modrinth.com/mod/modmenu) as optional configuration dependencies.
- **Cover image:** supplied by Foxen Studio and used unmodified as `assets/cover.png`.

### Mod code: GNU General Public License v3.0

Perfect Parry's source code and compiled mod JAR are licensed under the **GNU General Public License, version 3.0 only (GPL-3.0-only)**. The complete license text is in the root [`LICENSE`](LICENSE) file. The mod metadata (`src/main/resources/fabric.mod.json`) declares `GPL-3.0-only`.

You may use, study, share and modify the mod under the terms of that license. If you distribute the mod or a modified version, you must provide the source code under the same license and keep the license notices. The license includes no warranty.

### Cover artwork: not covered by GPL-3.0

The cover image (`assets/cover.png`) and the mod icon are **not** licensed under GPL-3.0. They remain separately copyrighted by Foxen Studio, all rights reserved, and appear in this repository and in the mod JAR only to identify the project. Do not reuse, redistribute or modify the artwork without permission from Foxen Studio.

### Third-party components

Fabric Loader, Fabric API, Fabric Loom, Cloth Config and Mod Menu are separate projects under their own licenses. They are not bundled in the Perfect Parry JAR. Cloth Config and Mod Menu are optional, separate downloads for the configuration screen.

---

## Contribution and Feedback

- **Bug reports and suggestions:** please open an issue at <https://github.com/FoxenStudio/Perfect-Parry/issues>. Include your Minecraft version, Fabric Loader version, Fabric API version, the relevant part of `config/perfect_parry.json`, and what you expected versus what happened. Logs and screenshots help.
- **Contributions:** the project is licensed under GPL-3.0-only. Contributions are welcome under the same license; by submitting a pull request you agree that your contribution is licensed under GPL-3.0-only. Please open an issue first for larger changes. Well-described bug reports, test results (especially multiplayer and latency results) and balance suggestions are also welcome in the issue tracker.
