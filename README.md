<div align="center">

<img src="app/src/main/res/drawable/img_home_backdrop.jpg" alt="Bird Smash Cover Banner" width="100%" />

<br />

<img src="app/src/main/res/drawable/ic_bird_smash_fg.jpg" alt="Bird Smash Icon" width="120" style="border-radius: 24px;" />

# Bird Smash

**A colorful, 100-level slingshot physics puzzle game for Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Levels](https://img.shields.io/badge/Levels-100-FFC107)](#100-levels--10-scenic-themes)
[![Orientation](https://img.shields.io/badge/Orientation-Landscape-FF7043)](#how-to-play)

</div>

---

## About the Game

**Bird Smash** is a lively, landscape-oriented slingshot physics game packed with **100 playable levels** spanning 10 escalating difficulty tiers—from relaxing Beginner meadows to tactical Limited Ammo challenges and royal Boss castles.

Pull back the wooden slingshot, trace your parabolic trajectory using the dotted aim guide, and launch a squad of expressive cartoon birds to topple **destructible wood, glass, and stone structures** while eliminating every green enemy inside (including armored helmet guards and crowned King Bosses).

Everything runs natively on Android with a custom fixed-timestep 2D rigid-body physics engine, real-time synthesized sound effects and cheerful looping background music, haptics, and persistent local progress saving.

---

## Cover Artwork

<p align="center">
  <img src="app/src/main/res/drawable/img_home_backdrop.jpg" alt="Bird Smash Sunny Meadow Backdrop" width="68%" />
  &nbsp;
  <img src="app/src/main/res/drawable/ic_bird_smash_fg.jpg" alt="Bird Smash Hero Icon" width="24%" />
</p>

<p align="center">
  <em>Home &amp; Splash Meadow Scenery &nbsp;•&nbsp; Custom Adaptive Launcher Icon</em>
</p>

---

## How to Play

1. **Aim the Slingshot** — Touch and drag the loaded bird **backward** away from the slingshot fork. Use the dotted white trajectory arc to line up your angle and launch power.
2. **Launch** — Release your finger to fire the bird across the arena. Pulling farther increases launch speed; a tiny tap near the slingshot cancels the shot safely.
3. **Trigger Special Abilities Mid-Flight** — Tap anywhere on the screen while a special bird is flying (or tap the glowing **ability pill** at the bottom) to unleash its power.
4. **Topple & Eliminate** — Clear every enemy on the stage by hitting them directly, collapsing blocks onto them, or blasting them with explosions.
5. **Beat Your Best Score** — Finish with birds left in the queue for a huge **+10,000 bonus per unused bird** and earn up to **3 stars** per level!

### Playable Birds & Abilities

| Bird | Role | Mid-Flight Ability (Tap) | Best Against |
| :--- | :--- | :--- | :--- |
| **Red** | Classic Striker | Strong impact knockback | Wood frames & direct enemy hits |
| **Yellow** | Speed Dart | **Speed Boost!** — Turbos forward along its path | Piercing wide towers & glass walls |
| **Blue** | Trio Splitter | **Split x3!** — Fans out into three birds | Glass greenhouses & spread targets |
| **Black** | Bomb Bird | **Boom Blast!** — Massive shockwave explosion *(also auto-detonates shortly after impact)* | Heavy stone bunkers & Boss castles |

### Destructible Materials

| Material | Durability | Notes |
| :--- | :--- | :--- |
| **Glass** | Low | Shatters cleanly on impact; birds pass through with minimal slowdown |
| **Wood** | Medium | Cracks and splinters; great for triggering domino tower collapses |
| **Stone** | High | Heavy granite blocks best broken with **Black** bombs or high-speed drops |
| **Solid** | Indestructible | Grass-capped terrain ledges and shields introduced in Obstacle & Boss tiers |

### Enemies

- **Minion** — Standard green enemy (**+5,000 pts**).
- **Helmet Guard** — Tougher armored enemy (**+7,000 pts**).
- **King Boss** — Giant crowned boss found in boss fortresses (**+10,000 pts**).

### Scoring & Star Ratings

- **Enemies Defeated:** `+5,000` / `+7,000` / `+10,000` depending on enemy type
- **Structures Smashed:** `+350` (Wood), `+400` (Glass), `+550` (Stone)
- **Unused Birds Bonus:** `+10,000` for every bird remaining after victory
- **Stars (1–3):** Awarded automatically against each level's JSON-configured star thresholds; higher scores and stars unlock the next level and save automatically.

---

on |
| Quick Restart | Circular refresh button in the top-left HUD |
