![Apothic Pots](docs/banner.png)

# Apothic Pots

NeoForge 1.21.1 addon for Botany Pots and Apothic Spawners. Put a spawner in a Botany Pot and it grows that mob's loot.

## How it works
- Silk touch a spawner (Apothic Spawners keeps its mob and stats on the item) and put it in a pot's crop slot.
- Mekanism cardboard box works too: right-click a pot with a boxed spawner, or put it in the pot's crop slot, and the spawner comes out of the box into the pot. You get the empty box back. A boxed spawner fed in by a hopper stays boxed and still grows.
- Right-click a spawner pot with an Apothic Spawners upgrade item (sugar, echo shard, campfire, etc.) to upgrade the spawner in it, same as a placed spawner. Clicking the cage works as well as clicking the pot.
- Right-click a spawner pot with a spawn egg to change the mob, like a placed spawner. The spawner keeps its stats and the egg is used up.
- Soil: soul sand or soul soil (item tag `apothicpots:spawner_soils`).
- Each grow cycle is one "spawn": the mob's loot table is rolled as if a player killed it. No looting.
- Hopper pots auto-collect. Botany Pots growth/yield modifiers, pot types and harvest tools apply as normal.
- Pots kill as their owner (the player who placed the pot, or the first to use a pot from before 0.8.1). Drops that depend on the killer use the owner, so Apotheosis gems and gear roll at the owner's world tier, also while they're offline.
- Put a sword in the pot's tool slot: looting and other kill enchants apply, and the sword wears down like a hoe does.
- XP from each kill is stored in the pot. Open the pot and click the XP bar on the left to take it all at once, or pipe it out as XP fluid (any fluid in `c:experience`, e.g. Mob Grinding Utils, Ender IO, Sophisticated Core).
- A redstone signal pauses a pot. Pots with an Apothic redstone-control spawner get an on/off lever in the pot screen instead; an outside redstone signal flips that lever too (signal on = on, signal off = off).
- Jade and WTHIT show the mob, spawner stats, progress and stored XP. JEI has a Spawner Pot page per mob with its drops, average per kill and grow time.
- A mini spawner cage sits in the pot with the mob spinning inside (custom Botany Pots display `apothicpots:spawner`).

![A spawner in a pot](docs/02-spawner-in-a-pot.png)

## Filter pots
Craft any hopper pot with an eye of ender above it and TNT below it (one column in a crafting table). You get the same pot back as a filter pot.

![Filter pot recipe](docs/09-filter-recipe.png)

- The pot screen gets a Filter tab on the right with 9 ghost slots. Click a slot with an item to add it, click it again to clear it. JEI items can be dragged in.
- **Deny** (default): listed drops are voided, everything else comes out. **Allow**: only listed drops come out. Click the button to switch.
- Matching is by item, so one rotten flesh entry catches all rotten flesh.
- The filter stays on the pot when you break it and comes back when you place it.
- Works on any crop in the pot, not just spawners. Only harvest drops are filtered; XP isn't touched.

Example: a zombie pot set to deny rotten flesh keeps the iron, carrots and potatoes and voids the flesh.

![Filter tab on a zombie pot](docs/08-filter-pot.png)

## Reaper Core (real deaths)
Craft a **Reaper Core** (shapeless: nether star + wither skeleton skull) and right-click a spawner pot with it. The core is used up and the pot is upgraded for good. It stays on the pot when you break it.

Kills in an upgraded pot count as real deaths: the mob drops event fires for each kill, so mods and enchants that add drops on death work. Examples: Mystical Agriculture's inferium essence and Mystical Enlightenment, Apothic Enchanting's Scavenger, capturing-style spawn egg enchants. Pair it with a filter pot to void extras you don't want.

Upgraded pots show a Reaper Core badge in the pot screen, a line in Jade/WTHIT and on the pot item's tooltip. Items that work as a core: item tag `apothicpots:true_kill_items`.

![Reaper Core recipe](docs/10-reaper-core.png)

![Reaper Core badge in the pot screen](docs/11-reaper-badge.png)

## Recolouring

Right-click a terracotta, concrete or glazed terracotta pot with a dye to turn it that colour. Everything in the pot stays. Works on Botany Pots Tiers pots too.

![Recoloured pots](docs/13-recolour.png)

## Spawner stats
| Stat | Effect in the pot |
|---|---|
| min/max delay | cycle time = average delay / `speedMultiplier` |
| spawn_count | loot rolls per cycle |
| echoing | extra rolls: spawn_count x (1 + echoing) |
| burning | drops come out cooked |
| redstone_control | pot only runs while powered |
| everything else | no effect |

Rolls per cycle are capped by `maxRollsPerCycle`.

## Config (`config/apothicpots-common.toml`)
- `speedMultiplier` (1.0)
- `maxRollsPerCycle` (8)
- `minCycleTicks` (20)
- `playerKillDrops` (true): fake-player kill so player-only drops can roll
- `xpOutput` (STORE): STORE keeps XP in the pot, ORBS drops orbs, OFF gives none
- `xpCapacity` (10000): most XP points one pot holds
- `mbPerXp` (20): XP fluid per point when piping
- `xpFluid` (""): XP fluid id; empty = first fluid in `c:experience`
- `redstonePauses` (true): a redstone signal pauses a pot
- `dropMultiplier` (1.0): loot roll multiplier for every mob
- `mobMultipliers` ([]): per-mob loot roll multipliers, e.g. `["minecraft:wither_skeleton=0.5"]`
- `trueKillUpgrade` (true): Reaper Core upgrade on/off
- `potDyeing` (true): recolour pots with a dye
- `filterDefaults` ([]): items a newly crafted filter pot starts with (deny mode, up to 9), e.g. `["minecraft:rotten_flesh"]`

## Data
- Blacklist: entity tag `apothicpots:blacklist` (wither, ender dragon, warden, elder guardian by default). Apothic's `apothic_spawners:blacklisted_from_spawners` is also respected.
- The crop is the recipe `apothicpots:spawner` (`{"type":"apothicpots:spawner_crop"}`). Remove it with a datapack to turn the feature off.
- Filter pot recipe: `apothicpots:filter_pot` (type `apothicpots:filter_pot`, a shaped recipe that keeps the pot's colour/material). Pots it accepts: item tag `apothicpots:hopper_pots` (all Botany Pots hopper pots). The filter is item component / block entity attachment `apothicpots:filter`.

## Requires
Botany Pots 21.1.41+ (with Bookshelf, Prickle) and Apothic Spawners 1.3+ (with Placebo). Mekanism is optional (cardboard box support).

## Performance
Mean server tick time with zombie spawners on stock stats (dedicated server, chunks force-loaded). Benchmark script: `tools/bench.py`, raw numbers: `docs/performance-results.json`.

![Performance](docs/performance.png)
