# Naruto: Shinobi Nations 1.6.0 — changes since 1.5.1

> **Network protocol 86.** 1.6.0 cannot join a 1.5.x server or host 1.5.x players: update the server and every player together.
> The story add-on **Naruto Shinobi Nations Story 1.1.0** needs this version (1.6.0 or newer).

## Taijutsu: bare-hand combos
- **Hit with an empty hand and the blows chain into combos.** Elbows and knees bend, the body leans into each blow, and the arms show in first person.
- **22 combos:**
  - **8 everyday styles**, picked at random: boxer, Leaf, Muay Thai, Gentle Fist, kickboxing, street, whirlwind, sky.
  - **10 special combos** started with the combo keys or in the air: axe kick while falling, rising knee, meteor, tornado, dash, sweep, counter, sliding kick, flying knee, rising dragon.
  - **Shunshin:** dash at a target 4–12 blocks away and you vanish and strike from behind it.
  - **Kawarimi:** use the technique key right after you are hit and you appear behind your attacker.
  - **Back escape:** technique key while walking backwards: crouch, leap back and push-kick.
  - **Lion Combo:** in the air, against an airborne foe; the last blow slams them into the ground.
- **New "Combo Keys" section in Controls:** Dash (Left Ctrl), Low (Left Shift), Technique (Left Alt). Hold one while you strike. All can be rebound and they do not clash with sprint or sneak.
- **Hit streak:** each hit in a row adds +6% damage, up to +60%. At 5 hits you get Strength I, at 10 Strength II. A counter shows on screen. Hits from behind deal ×1.8.
- **NPC shinobi fight with the same combos.**
- **Effects:** a wind spiral wraps the striking arm or leg and follows its direction; the finisher sends out a shock ring. These are models, not particles; only a few tiny white dust flecks remain.

## Anime jump
- **On the ground, press Shift then Space within one second** for a shinobi leap 1.5× higher than a normal jump. The pose follows your direction in the air, and the knees bend on take-off and landing (Blockbench/GeckoLib animation).
- **The take-off blast grows with your Jump level and form:** Susanoo 4–6, Bijuu and Juubi blasts are much bigger.
- **Ground marks:** past Jump 200 the ground cracks in a circle and tiny pieces of the real block fly out. The blocks themselves stay in place, and the cracks heal over time.
- **Game Optimisation:** turn ground marks on or off, and set how long they take to heal (1–90 in-game days, default 1).

## Animations settings
- The old Hand Seals button became **Animations** (also a tab in the admin panel). It toggles the anime jump, combo poses and combo effects, and each of the 22 combos one by one. Hand Seals is still reachable from there.

## Shinobi and the world
- **NPC gear is locked:** only a Kage, someone they authorised, or the player who hired that shinobi can take items from it. Rank above a shinobi lets you give it orders, not empty its pockets.
- **World Settings now hold:** turning off shinobi or enemy spawns also removes natural shinobi already spawned near players, not only new ones.
- **Eleven heroines** (Sakura, Hinata, Ino, Konan, Temari, Mei, Tsunade, Tenten, Shizune, Karin, Samui) have new slimmer anime models with HD faces, layered hair and skirts.
- New hooks for the story add-on (romance, a pupil, quest givers).

## Languages
- Every new text is in all 20 languages.

## Known limits
- The combos, the anime jump and the heroine models have not had a full multiplayer playthrough yet.
- Windows may give the Left Alt key to a menu on some systems; rebind Technique in Controls if it does nothing.
