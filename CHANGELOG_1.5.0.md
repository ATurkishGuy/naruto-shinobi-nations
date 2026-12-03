# Naruto: Shinobi Nations 1.5.0 — changes since 1.4.1

> **Network protocol 77.** 1.5.0 cannot join a 1.4.x server or host 1.4.x players: update the server and every player together.
> The new story add-on, **Naruto Shinobi Nations Story 1.0.0**, needs this version (1.5.0 or newer).

## New kekkei genkai: Hyoton (Ice Release)
- **How to get it:** Water + Wind. A new character with both natures has a one-time **35% chance** to be born with it, and the **"Kekkei Genkai" button on the H screen** can roll it. The Hyoton Scroll teaches the six jutsu in order.
- **Six jutsu:**
  - **Ice Senbon** (weak): a fan of three to five spinning ice needles that briefly slow.
  - **Ice Spears** (medium): three lines of tall ice spears burst from the ground, fanning forward and 30° to each side.
  - **Ice Prison** (strong): an ice cell closes around the target you look at. It has no timer and stands until it is broken. Fire release breaks it 2.5x faster.
  - **Black Eagle Wings** (strong): rise on flapping ice wings, then glide a long way down, steering with your view, raining ice shards below. No fall damage.
  - **Demonic Ice Mirrors** (extreme): a dome of 38 flat ice mirrors in three turning rings traps the target for 120 seconds.
    - You become invisible, and every mirror shows your reflection.
    - **Ctrl + right-click** jumps to the mirror you look at; it glows before you jump.
    - **Left-click** throws four senbon one after another.
    - Mirrors break one by one (fire 2.5x), and the dome narrows as they fall.
  - **Endless Winter** (extreme): a land of snow and ice **512 blocks across**, up over hills and mountains to their peaks.
    - Snowfields, glassy frozen pools, blue ice veins, snow drifts, crystal clusters and tall leaning ice spikes with icicles.
    - Snow falls over the whole area.
    - Enemies inside lose 60% of their speed and jump height and take cold damage.
    - It lasts about four minutes, then thaws from the middle out and every block returns as it was.
    - 15 seconds between casts.
- All Hyoton ice is temporary and never touches protected villages, claims or containers.
- Hyoton visuals move smoothly: flying and circling models move themselves on your screen instead of jumping between server updates.

## Deidara clan
- **Bigger blasts**, both size and damage: C3 ×1.5, C4 Karura ×3, clay owl ×2, clay dragon ×2.
- Every big clay blast now carves one clean round crater at once, the same way a Bijuu Bomb does. Protected land is left alone.
- **Clay Bomb Rain now charges, and carpet-bombs:**
  - Hold right-click to knead and store charges from your explosive clay; the count shows on screen.
  - A tap drops **one** charge, which scatters **20 bombs** at random over a wide circle below; they fall and stay armed.
  - Chakra cost ×5 (200).
  - **Katsu** detonates every armed bomb and mine you own in a short chain.
- Clay mines placed in the air now fall to the ground and arm there.
- New explosion effect for the clan's detonations: a fireball, a shock ring, smoke that fades, a sound and a short camera shake. No particles.

## Organisations
- **The Seven Swordsmen of the Mist** and **Orochimaru's Sound** are now built-in organisations, like the Akatsuki.
  - Each has its own hideout, storage, roster and hiring.
  - Swordsmen and Sound members moved out of the Mist and rogue lists into their own groups.
  - Existing NPCs of those groups move to their new home once.
- The hire screen pages through the larger lists.

## Villages
- **Civilians:** each of the five great villages is now lived in by men, women and children (45 skins) who walk at villager speed.
  - New world setting: **Civilians per village** (default 30).
  - A direct blow to a child does nothing (fire and explosions still hurt).
- **Village devastation:** a village that falls in war is torn apart.
  - Blast craters are aimed at its tallest buildings and roofs cave in.
  - The new **War Fire** burns any block, even sand and stone. It lives only in villages at war and burns out after about a minute.
- A player without a village is treated as neutral by every village, unless they have a grudge, a former village, or a declared war.

## Combat
- **Character fights (first: Itachi):** a shared move-set system lets important shinobi fight in their own anime way.
  - Itachi uses Tsukuyomi (break his gaze or take cover), Crow Clone, the Great Fireball, an Amaterasu ring, and Susanoo with the Yata Mirror and Totsuka Sword.
  - He coughs after three eye techniques, which is your opening, and his Susanoo returns at 25% health.
  - Other NPCs fight as before.

## Other
- **All 20 languages are complete again**: every text added since 1.3 (about 2,400 lines) is now translated into the 18 languages besides English and Turkish.
- **Ryo from gold** now gives 4 ryo for 4 gold ingots (was 16).
- New hooks used by the story add-on: unique characters that can stay dead, and the Union's village colours on the map.

## Known limits
- The new Hyoton and Deidara visuals and the Itachi fight have not yet been reviewed in a full playthrough.
- Endless Winter changes up to about 200,000 surface columns. The work is spread over a few hundred ticks, but large worlds on slow servers may still feel it.
