# Naruto: Shinobi Nations 1.4.0 — changes since 1.3.0

> **Heads up:** this update brings two whole new systems, **Alchemy** and **Senjutsu (Sage Mode)** with its own dimension, the return of the **Deidara Clan**, and hired ninja.
> The network protocol changed: a server and every player on it must run **1.4.0**.
> New key: **Y** for Sage Mode (rebind it in Controls).
> If something does not work as described, please report it, with a screenshot if you can.

## Alchemy (new)

Alchemy has two ways that share one table, one notebook and one mastery: the **Blood Way** (clan DNA) and the **Herb Way** (pills, salves, poisons, bombs).

### Getting into it
- The **Alchemy Table** is a real table with an iron cauldron, flasks and a book on it. When a brew takes, the cauldron boils, steams and glows for a few seconds.
- The first time you open a table you get an **Alchemy Notebook**. Its **First Steps** page shows the way.
- A **mentor** gives you your title. There are two or three in each of the five villages:
  - Leaf: Tsunade, Shizune, Sakura.
  - Sand: Chiyo, Ebizo.
  - Mist: Ao, Mei.
  - Cloud: Mabui, C.
  - Stone: Kitsuchi, Akatsuchi.
- Mentors talk to you in a dialogue box, one letter at a time, and stand still while they talk. Apprentice tasks lead to the Journeyman and Master exams.
- **Without a village:**
  - **Wanderer's Notes** and **Alchemy Scrolls** are sold by the big village merchant.
  - They are also found in temple, dungeon, mineshaft, stronghold library and ancient city chests.
  - Kabuto and Orochimaru drop the **Forbidden Scroll** for the master exam.
- **Titles:** Apprentice → Journeyman (mixes cost less chakra) → Master (half of a failed mix is saved) → **Legendary Alchemist** (new, see below).

### The Blood Way: clan DNA
- **Drawing blood:**
  - From a fallen clan ninja's body, for 60 seconds.
  - From a villager, only by the Kage or someone the Kage allowed (at most 3 per village).
  - Your own blood can be given freely.
  - Each tube costs the living donor 4 hearts.
- **Blood quality:** It depends on how fresh the body is, the donor's rank, and whether the donor was a legend ("Legend's Blood"). Blood goes off after 3 days; a **Sealed Tube** keeps it.
- **Clan Essence:**
  - Three tubes of one clan, Separating Salt and that clan's own catalyst.
  - Each of the 20 clans has its own catalyst. You find it by trying; the notebook gives riddles.
  - **Refined Essence** adds purity.
- **Clan Serum:** Inject it into yourself or another player.
  - Every body has a **genetic resistance**, set by its birth clan and trainable on the skill screen.
  - Each transfer fills part of it.
  - A transferred clan costs 1.5× chakra until it settles.
  - A rejection shows in that clan's own way: Uchiha eyes bleed, Uzumaki chakra stops, Namikaze flickers away, and so on.
- **Blood Cleansing** takes the newest transfer out again.
- **Kekkei genkai serums**, for Masters only:
  - **Sharingan:** an Uchiha essence and an Uchiha legend's blood.
  - **Wood Release:** a Senju essence and a Senju legend's blood.
  - **Rinnegan:** an Uchiha essence and the blood of both an Uchiha and a Senju legend.
  - A Sharingan from a serum opens with all three tomoe, even in a body that is not Uchiha. A Rinnegan from a serum is woken by the Senju and Uchiha blood itself, so it needs no Eternal Mangekyou.
- Operators can switch alchemy, drawing blood from the living, and the transfer load with game rules: `nsnAlchemy`, `nsnLivingBloodDraw`, `nsnTransferLoadPercent`.

### The Herb Way: pills
- **Essences:**
  - About sixty ingredients hold hidden essences: the five natures (Fire, Wind, Lightning, Earth, Water), plus Yin, Yang and Blood.
  - You learn an ingredient's essences by using it in a mix, or by putting it **alone** in the cauldron and pressing Mix (5 chakra, nothing used up).
  - Known essences show in every tooltip.
- **The Five Natures Wheel** glows on the cauldron and draws the shape of your brew.
  - The natures beat each other as in the anime: Fire > Wind > Lightning > Earth > Water > Fire. Mixing a nature with the one it beats **clouds** the brew.
  - Yin equal to Yang **clears** it.
  - When you are one or two points from a recipe, the cauldron says "it is starting to look like something…".
- **Pills want sums of essences, not certain items**, so the same pill can be made from different things. There are 12:

| Pill | Rank | What it does |
|---|---|---|
| Soldier Pill | Apprentice | Fills you, keeps hunger away, refills some chakra |
| Blood Pill | Apprentice | 4 hearts at once and regeneration |
| Chakra Pill | Apprentice | A third of your chakra at once |
| Cold Blood | Apprentice | Puts out fire, 3 minutes of fire resistance |
| Healing Salve | Apprentice | Rub it on yourself **or a friend**: poison and burns gone, regeneration |
| Antidote | Journeyman | Ends poison, nausea and clan rejection; poison cannot take you for a minute |
| Blade Poison | Journeyman | Coat the weapon in your other hand: the next 6 blows poison |
| Night Eye Drops | Journeyman | Night vision; living things nearby glow |
| Wind Step Powder | Journeyman | Speed and high jumps |
| Smoke Bomb | Journeyman | Thrown: a dome of smoke hides everyone inside; enemies lose their target |
| Chakra Suppressing Dust | Master | Thrown: whoever it touches cannot use chakra for 8 seconds |
| Three-Colour Pill | Master | 30 seconds of great strength and resistance, then a minute of heavy weakness |

- **Quality:** Crude, Clean, Fine and **Flawless**. A Flawless pill glows gold, works longer and bears its maker's name.
- **Chakra Flow:** When you press Mix, a light runs round the wheel. Click three times as it passes the glowing marks; perfect strokes make the pill up to 20 purer. **Shift-click** mixes at once, 10 less pure.
- **Pill load:** Too many pills at once make you sick. Over the limit, a pill poisons instead of working.
- **Discovering a recipe:** A parchment card draws itself open with a red **DISCOVERED** stamp.
  - Your village hears of it.
  - The first player in the world to find a recipe is announced to everyone and written into the notebook.
- **Notebook tabs:** Ingredients (a collection of every essence found), Recipes, Catalysts, My Blood, Encyclopedia, **My Body** (mutations).
- A new **Alchemy** advancement tab.

### Herbs and gardens
Seven alchemy herbs grow in new land by themselves:

| Herb | Where it grows |
|---|---|
| **Moonflower** | Plains and meadows; opens and glows at night |
| **Wind Grass** | Mountains |
| **Sand Rose** | Desert |
| **Shadow Mushroom** | Dark forest |
| **Salt Crystal** | Beaches |
| **Red Moss** | Caves |
| **Chakra Crystal** | Deep caves |

- **Alchemy Soil:** Dirt, bone meal and Separating Salt at the table make 4. A herb planted on it spreads to the soil beside it. The Moonflower spreads only at night, the Chakra Crystal only in the dark.
- **Mystery Bottle:** An unknown pill. Drink it and see, or identify it at the table to learn its recipe.
- **Enemy shinobi carry pills too.** Brought low, some chew one and mend fast; they drop what is left of it.
- The village merchant and the wandering trader sell herbs, Alchemy Soil and Mystery Bottles.

### The laboratory
Blocks placed within 4 of an Alchemy Table join it; their icons light up on the table screen.

| Module | What it does |
|---|---|
| **Distiller** | Brews come out 5 purer |
| **Cold Cabinet** | Blood tubes kept in it never go off |
| **Pill Press** | One mix makes 2 pills (Master: 3) |
| **Drying Rack** | Hang herbs on it; after half a day each essence is one stronger |
| **Jar Shelf** | For show |

All four working modules together make a **Full Laboratory**: 3 more purity.

### Orders
- **Alchemy Board:** Three orders a day. Right-click to read them, Shift + right-click to deliver; you are paid in ryo and mastery. **While your village is at war, the ryo is doubled.**
- **Urgent order:** Now and then the whole world hears "the Kage is poisoned!". The first player to bring an Antidote to any board within 10 minutes wins a large reward and a Lost Recipe fragment.

### Lost Recipes and the Legendary Alchemist
- **Lost Recipes:**
  - Five recipes are each torn into three **fragments**. They come from Kabuto and Orochimaru, urgent orders, and rarely any enemy shinobi.
  - Read all three fragments of a recipe to learn it; only then will the table brew it.
  - The five:
    - **Rebirth Pill:** turns your next death back once.
    - **Water of Forgetting:** gives back your skill points.
    - **Six Paths Essence:** a minute of clan jutsu at half chakra.
    - **Life Tree Seed:** grows a tree that mends players near it for about a day.
    - **Stability Seal:** fixes your mutations as they are.
- **Legendary Alchemist:** A Master who knows all five and has delivered 30 orders becomes one. Purity goes up to 100, and you get the **Alchemist's Robe**.

### Black Mutations
- **What they are:** Six mutations, each with a strength and a weakness, **seen on the body**. Each grows through three stages:

| Mutation | Strength | Weakness |
|---|---|---|
| **Stone Skin** | More armour | Slower |
| **Crimson Veins** | Harder blows that drink blood | Fast hunger |
| **Unstable Chakra** | Stronger jutsu and ranged hits | Now and then a jutsu fizzles |
| **Snake Eye** | See in the dark | The sun blinds you briefly |
| **Bone Spikes** | Whoever hits you is hurt | Your armour wears faster |
| **Silent Blood** | Enemies notice you only up close | You heal at half speed |

- **Where they come from:**
  - An overloaded body after a rejected transfer.
  - A Mystery Bottle, now and then.
  - On purpose from a **Mutagen**: a failed mix sometimes leaves a Strange Essence.
- **Fixing and removing:** A Stability Seal fixes them as they are; Blood Cleansing removes one.

## Senjutsu: Sage Mode (new)

Three sage paths, each learned from its own master through a short story: the **Toads** of Myoboku, the **Snakes** of Ryuchi and the **Slugs** of Shikkotsu. You mainly walk one path, but a finished sage can learn the others.

### The Sage key (Y)
- **Hold Y and keep still:** you gather natural energy. Moving or being hit breaks it.
- **Tap Y:** Sage Mode opens or closes (at least half a bar). **Shift + Y:** switch between the paths you learned.
- **One bar:** the chakra bar is split. The left side is your ninjutsu chakra, the right side your senjutsu chakra, a share of your chakra that grows with your stage (a quarter, a half, then all of it).
- **Careful:**
  - Keep holding a full bar and nature turns you to stone for a few seconds; you lose half the bar.
  - An empty bar leaves the body worn out for a while.
- The mode lasts 45 / 90 / 120 seconds by stage, longer with the new **Senjutsu** skill (at most 3 minutes).

### What Sage Mode gives
| | Imperfect Sage | Perfect Sage | Six Paths Sage |
|---|---|---|---|
| Melee damage | +35% | +60% | +80% |
| All jutsu damage | +20% | +40% | +60% |
| Damage taken | -25% | -40% | -50% |
| Armour | +4 | +8 | +12 |
| Speed | +15% | +25% | +35% |
| Senses the living through walls | 24 blocks | 48 blocks | 64 blocks |
| Chakra regeneration | x1.5 | x2 | x3 |

- No fall damage while the mode is open.
- **Senjutsu pierces the Six Paths:** the Ten-Tails' and the tailed beasts' armour and the Truth-Seeking Orbs' protection do not work against a sage. A sage's blow cracks an orb shield for 5 seconds.
- **Sage marks on the face**, seen by everyone: red lines for the imperfect toad, orange pigment for the perfect toad, a violet shadow for the snakes, pale blue lines for the slugs, orange and gold for the Six Paths Sage.
- The masters do not attack their students. **Orochimaru does not attack ninja without a village**: he sees a future student in them. Strike one of a master's men and they fight back for 30 seconds.

### The Toad Path (Myoboku Mountain)
- **Start:** talk to **Jiraiya**. A newcomer first spars with him for a minute: land 6 clean hits and he gives you the **Toad Contract**. He never kills you; the spar ends if you get too low.
- Sign it in blood. **Fukasaku** comes and takes you to Myoboku.
- **Bond:** 0 to 10 hearts with Fukasaku and Shima. Talk every day; eat (or refuse) Shima's bug stew.
- **Lessons:**
  1. Fill the bar in Sacred Oil.
  2. Balance: hold a full bar without turning to stone, three times.
  3. Kata: touch the hopping Fukasaku three times in 40 seconds.
  4. Imperfect Sage.
  5. **Gamabunta's trial** (Senjutsu 500, 8 hearts): 10 hits in Sage Mode within 90 seconds. Perfect Sage, and a letter from Jiraiya.
- **The Great Toad Sage** dozes in his hall north of the shrine. He tells a toad sage the day's prophecy and blesses whoever finishes the path.
- **Toad Summoning:** Gamakichi follows you and grows with your bond (feed him sweets once a day).
- **The toad's art:** agility. A smaller hitbox while your body looks the same, longer reach, more speed, a **double jump**.
- A finished toad sage can put **Fukasaku and Shima on the shoulders** (Shift + use the contract). They gather energy while you fight, but a hard blow can knock them off.

### The Snake Path (Ryuchi Cave)
- **Start:** talk to **Orochimaru** (as one he spares). He offers his teaching and the **Snake Contract**.
- The **White Snake Sage** and **Kabuto** teach you in Ryuchi.
- **Lessons:**
  1. Fill the bar while the Sage Eye Crystals watch you.
  2. **The blind trial:** blinded, you must turn toward each attack you sense.
  3. Imperfect Sage and **Earth Ripping**.
  4. **Orochimaru's price:** give him your blood and he stays a friend for life, or refuse and he and his men are enemies again.
- Each stage grows the **Snake Eye** mutation one step.
- **The snake's arts:**
  - **Sensing:** within 64 blocks, when an enemy or a neutral villager casts a jutsu, the edge of your screen flares chalk-white on that side.
  - **Earth Ripping:** hold to tear a chunk of ground loose and hold it before you; let go to fling it. Server owners can turn terrain damage off with the game rule `nsnSageTerrain`.
  - **Shedding skin:** once each time the mode opens, a blow that would leave you near death sheds your old skin instead.
  - Regeneration and immunity to poison in the mode.
- **Ryuchi's guard snakes** bite anyone who never learned the snakes' way.
- **Orochimaru's abandoned laboratory** lies under a bone arch east of the shrine; Kabuto whispers where. His notes there lead to the **Curse Mark of Heaven**.
- A finished snake sage summons **Aoda**.

### The Curse Mark of Heaven (new)
- **Getting it:** Orochimaru offers it to one who found his laboratory. Turn him down and he never offers again.
- **Using it:** use the Curse Seal Scroll.
  - **Level 1:** black flames spread over your skin; stronger blows and jutsu; costs chakra every second.
  - **Level 2** (Shift + use, only for a body that has known Sage Mode): the skin itself changes. Even stronger, and you take less damage, but it eats chakra and blood. It lasts a minute at most.
- When it recedes you are weak and slow for a while. It does not wake while Sage Mode is open.

### The Slug Path (Shikkotsu Forest)
- **Start:** as a **Master Alchemist**, talk to Tsunade, Shizune or Sakura. They introduce you to **Katsuyu**.
- **Lessons:**
  1. Fill the bar in a Healing Spring.
  2. Heal three wounded people with your bare hand.
  3. Imperfect Sage.
  4. Senjutsu 500 and 8 hearts: Katsuyu divides for the first time, and you become a Perfect Sage.
- **In the mode:** allies within 8 blocks heal. Medical jutsu (Mystical Palm) heal half again as much.
- **Katsuyu's Thousand Pieces:**
  - Katsuyu splits into up to **50 pieces** that cling to you, or to you **and your allies** (Shift + use switches the mode).
  - The pieces heal, put out poison, withering and fire, and soak up damage: 5% per piece, at most 60%. Once, they save a carrier from a killing blow.
  - Right-click an ally to send them 5 more pieces. Hold the item to pour your chakra to them through the pieces.
  - A panel shows who carries how many.

### The Sage Realm (new dimension)
- **One dimension, three giant lands:**
  - **Myoboku Mountain:** pools of Sacred Oil, toad pillars and statues.
  - **Ryuchi Cave:** dark canyons, giant snake skeletons, eye crystals.
  - **Shikkotsu Forest:** glowing mushrooms and healing springs.
- **About 30 new blocks.** Leaf platforms bounce you. Sacred Oil holds you like honey. Healing Springs heal. Statues tell stories.
- **Shrines:** each land has a shrine with a Contract Lectern listing everyone who signed, and a **Return Seal** that sends you home.
- **Gathering bonuses:** energy gathers faster in Sacred Oil, Healing Springs and beside a Nature Stone.
- Each land has its **own music**.

### More for sages
- **Learning another path:** a finished sage can go to another master. The new path's trials are twice as long.
- **Shadow clones gather for you** once you are a Perfect Sage. Their energy becomes yours when they disperse.
- **Six Paths Sage Mode:** a Perfect Sage with the **Ten-Tails** inside becomes a Six Paths Sage. Hold sneak in the air to glide.
- **Senju and Wood Release:** in Sage Mode, Wood Release jutsu cost a Senju 30% less chakra.
- **Natural Energy Pill** (alchemy, Journeyman): Toad Oil, Snake Skin and Slug Pearl. It fills a third of the sage bar.
- **Sage's Guide:** a book you get with your first contract.
- **Commands for operators:** `/naruto_shinobi_nations senjutsu <players> <path> <stage>` and `/naruto_shinobi_nations sagerealm <toad|snake|slug>`.

## Deidara Clan (back)
- **Clay jutsu:**
  - C1 clay birds, Exploding Clay Mines, the **Clay Owl** and the **C2 Clay Dragon**.
  - Exploding Clay Clone, C3, **C4 Karura**, Katsu! and Ultimate Art.
- **Riding:** The owl and the dragon are real mounts you fly. The dragon carries **seven** riders, who can even stand on its back.
- **Clay Bomb Rain** (new): From the dragon's back, bombs rain down and blow up the ground where they fall.
- **Explosions:** They tear real craters. The dragon and the owl blow up a wide area when they burst; C3 and C4 are much bigger.
- **C4 Karura** first looks like **you**, then swells.
- **Clay costs** are a quarter of what they were. The Scope Eye jutsu was removed.
- **Weakness:** Lightning puts clay art out.
- **NPC Deidara** rides his owl and dragon and bombs from the air.

## Villages, hiring and trade
- **Hired ninja:**
  - A Kage can hire members of the **Akatsuki** (10), the **Seven Ninja Swordsmen** (5) and **Taka** (3) for 7, 30 or 90 days.
  - Use the Kage panel or `/naruto_shinobi_nations hire`.
  - Weekly price per member: Akatsuki 360, Swordsmen 240, Taka 180 ryo. Hiring all members takes 25% off, 90 days another 20%.
- **Deals between players:**
  - `/deal` (`/anlasma`) offers or asks ryo for something. The other side accepts, refuses or counter-offers with buttons in chat.
  - The ryo moves only when both agree.
- **Ranchers and livestock:**
  - Animals brought in a bucket or on a lead (fish, axolotls, goats, foxes…) are accepted and added to the ranch list.
  - Ranchers keep **fish farms**.
  - The herd is counted every 5 seconds.
  - A bug where ranchers did not slaughter was fixed.
- Village NPCs no longer lie down on the ground by day.
- **Genetic resistance** can be trained on the skill screen (it costs skill and jutsu points).
- The Seven Swords' cooldowns are halved, and the Avalon bow shows correctly in the inventory.

## For server owners
- Network protocol **74**: the server and all clients must run 1.4.0.
- New dimension `naruto_shinobi_nations:sage_realm` (players enter it through the contracts) and game rule `nsnSageTerrain` (Earth Ripping may tear the ground).
- The story add-on is **not** part of this release.
