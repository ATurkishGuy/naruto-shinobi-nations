# Naruto: Shinobi Nations 1.3.0 — changes since 1.2.0


> **Heads up:** this is a big update. Much of it, the village workers above all, was rebuilt from the ground up. There may still be bugs. If something does not work as described, please report it, with a screenshot if you can.

## Village workers

### The N screen (village workforce)
- Press **N** to manage your village: everyone in it, sorted by rank or by job; a job menu for each person; rename workers; who keeps the night or day watch.
- One tab per job (farm, forestry, mining, ranch, repair, courier, crafter, gatherer). Each tab shows the zone's workers, who is free to add, what the job needs from the stores and how much is there, and a map. The map shows only that job's workers: yellow dots, grey when far away.
- Each worker's row shows what it is doing. A green bar means it is working, red means it needs something, grey means it is away.
- The village's beds are shown under the people list: "Beds: X (Y taken) · People: Z". The line turns red when there are too few beds.

### Work blocks and zones
- Every job has a craftable **work block**. Place it and a zone forms around it. Place it inside a box marked with the **Work Wand** and that box becomes the zone.
- Right-click a work block to open its tab on the N screen.
- Workers now walk to their zone when they have nothing to do. Before, they stood wherever they were. A worker far away flickers there (Shunshin).
- Stuck NPCs open doors, go around obstacles, and flicker forward if they make no progress.
- Chests and barrels you place in a zone become that zone's chest. Workers keep up to 64 of each item in their own zone's chest and send the rest to the village depot.
- A worker with nothing left to do takes what it carries to the chest after a minute.

### Jobs
- **Farmer:** lays out the field itself if you let it: water every 9 blocks, a fence with a gate, filled holes. It sows the crops you choose from a searchable list, including other mods' seeds, pumpkin and melon rows. It composts extra seeds and spreads bone meal.
- **Forester:** fells trees log by log, as fast as a player could with its axe (iron axe ½ s per log, by hand 3 s). Cracks show while it chops, and it replants a sapling.
- **Miner:** takes a pickaxe, a shovel and an axe from the stores and uses the right tool for each block. It never hits dirt with the pickaxe: dirt is dug with the shovel, or by hand. It lights the mine with torches and seals water and lava.
- **Crafter:**
  - Uses any crafting table or stonecutter in its zone, at any height.
  - Makes what the other workers ask for: fences, gates, chests, tools, torches, blocks for repairs, Fuin gates.
  - Builds and places its own furnace if it has none.
  - Smelts ores and cooks meat, then carries the results to the depot.
  - Keeps its chests sorted.
  - Never wastes time on things that cannot be crafted (cobblestone, dirt, logs).
- **Courier:** brings each zone what it is missing (tools, seeds, saplings, torches, fuel, animal feed) and moves the surplus to the depot.
- **Gatherer:** heads out into land that has already been explored, at least 100 blocks from any village, with a kit of tools. It gathers everything natural it can reach, rarest first.
- **Repairer:**
  - Restores the village to one of 3 saved slots, counting the damage live with a "Count blocks" button.
  - Leaves alone what you placed since the save that does a job (chests, furnaces, tables, beds, work blocks). It also leaves other jobs' zones alone, and anything nature changes (fire, leaves, plants, grass).
  - When blocks are missing, it moves on at once instead of waiting.
  - Repairers share the village's pieces between them and work near players.
  - The red **Untouchable Wand** marks areas that are never repaired. The old repair wand is gone.
- Every worker breaks blocks at a player's speed with the tool it holds, and the cracks show.

### Ranch
- **Choose the animals:** a picker like the farm's crops.
  - Food animals are at the top (cow, mooshroom, sheep, pig, chicken, rabbit). Every other animal is below them, including other mods' animals and water creatures.
  - Each animal shows what it eats to breed: wheat for sheep, seeds for chickens, and so on. Animals that cannot breed say so.
- **Up to 500 of each kind.** Type the number or use −/+. The total limit follows automatically.
- **Pens:** a fenced ranch is split into one pen per kind, with fences between the pens.
  - The rancher carries animals that end up in the wrong pen back to their own.
  - When you change the kinds, it takes down the old pen fences.
- **Culling on:** a full herd keeps breeding, and each calf born costs a grown animal. The herd stays at its number and keeps giving meat. Culling off: breeding stops at the limit.
- **No animals on open land:** animals are only released once the ranch is fenced all round. Fencing switches itself on if it was off.
- **Getting animals:** the rancher hatches spawn eggs from the stores. With no eggs, it buys 8 from the nearest trader using 32 Ryo from the village depot. With no eggs and no Ryo, it tells you what to bring.
- The rancher takes shears for the sheep and picks up wool, meat and leather. If one kind has no feed, it still breeds the others.
- **Fuin Gate** (new, craftable: paper + any fence gate + ink sac): players and shinobi walk through it; animals cannot. Ranchers put one on each pen. Until you have one, a fence stands in its place.
- **Fuin Seal of Animal Keeping** (new, craftable: 6 paper + 2 redstone + ink sac → 2): lay it in a ranch.
  - Animals that fly or leap over fences (parrots, bees, goats, frogs) cannot leave their pen.
  - Water creatures (axolotls, dolphins, fish) are kept in the pen's water, so they do not dry out.
- Animals bred in the Shinobi World are no longer deleted (ranches could not grow before).

### Food and sleep
- Shinobi get hungry and eat the best food they can get: cooked before raw, never rotten flesh while there is better. They take it from their bag, the depots, or the crafter's kitchen chests.
- **Sleep:** each village shinobi and worker needs a bed. One that misses a whole night in bed deals 75% damage (jutsu too), moves at 75% speed and heals at 75% until it sleeps again. The NPC screen shows "Sleepless".

### Other village changes
- Village NPCs put out fires on village land; the nearest free NPC is sent to each fire.
- The NPC inventory screen now uses a light theme and shows health and food bars.
- Village depots: up to 16 storage tiers at 512 Ryo each.

## Diplomacy and land
- **Gifts between villages are carried by a team:** choose 1–4 carriers, and they walk the gift to the other village's gate. That village's NPCs, or its Kage if nearby, meet them and take it. If the whole team dies, the gift is dropped where they fell. The Ryo gift is now 512 Ryo.
- Land chunks are bought with Ryo only (32 per chunk). The emerald option is gone.

## Items and combat
- **Seven Swords of the Mist** rebuilt from scratch:
  - 3D models and a 3-hit combo.
  - A right-click technique and a Shift + right-click great art for each sword.
  - Nuibari throws its wire, Hiramekarei changes forms, Kabutowari hammer + axe, Shibuki explosions, Samehada drains chakra.
- **Character armor:** 42 sets, dropped by the character you defeat or given by your own village, with set bonuses (Kakashi, Kisame, Madara, Gaara…). NPCs wear their sets.
- **Sage animals** (spawn eggs): Gamabunta, Gamakichi, Gamaken, Gamahiro, Fukasaku, Shima, Manda, Aoda, the White Snake Sage, Katsuyu. but the functionality was not added
- Avalon bow is now a 3D model.
- Village shinobi can only be renamed by the Kage and the village's managers.

## World settings (İ panel → World)
- Settings are grouped: "Spawns and limits", "Villages", "Other".
- **New: hostile shinobi spawn rate** in % of the old rate (click +10, Shift+click −10). **The default is 50%, half of before.**
- Fewer shinobi spawn outside villages (a quarter of before). No hostiles spawn right next to village land.
- The "Reset Shinobi World" button is gone.
- Armor drop %, village armor, sleep skipping, NPC/worker limits and respawning are all here.

## Removed
- Kage no longer get a "world event" mission thrown at them every hour.

## Known issues
- Everything above passed the mod's automated tests (143 game tests). Many screens and behaviors are new, though, and not every one of them was seen in a real game. Expect rough edges and please report them.
- Workers far from every player pause: Minecraft does not run distant chunks. They carry on when you come near.
- Very large herds (hundreds per kind) can slow the game down.
