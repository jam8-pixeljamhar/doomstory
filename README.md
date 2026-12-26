# Doom Story (Minecraft 1.20.1 Forge + GeckoLib)

## Banana (ek baar)
1. Java 17 install karo (Temurin 17).
2. Is folder mein terminal kholo.
   - Windows: `gradlew.bat build`
   - Mac/Linux: `./gradlew build`
3. Pehli baar internet se Forge download hoga (10 minute tak lag sakte hain).
4. Jar milega: `build/libs/doomstory-0.1.0.jar`

## Install
1. Minecraft 1.20.1 ke liye Forge 47.x install karo.
2. GeckoLib (Forge 1.20.1, version 4.4 ya naya) ki jar download karo.
3. Dono jar `.minecraft/mods` folder mein daalo.

## Test
Nayi Creative world, Superflat, cheats ON.
1. Khali jagah par khare ho kar NORTH ki taraf dekho (F3 se check karo).
2. `/doom build`  - tumhare saamne ghar banega aur structure save hoga
3. `/doom scene 1` - Hook chalega (F1 mat dabana, subtitle bhi chhup jayenge)
4. `/doom reset`  - retake ke liye sab wapas

Dusre commands
- `/doom next`        agla scene (abhi sirf scene 1 bana hai)
- `/doom save`        ghar mein apni tabdeeli karne ke baad save karo
- `/doom camera false` cinematic camera band (apna camera use karo)

## Apni awaaz lagana
`voice-pack` folder ko `.minecraft/resourcepacks` mein copy karo, phir in files ko apni
recording (OGG Vorbis, mono) se replace karo, naam same rakho:

| File | Line |
|---|---|
| s1_line1.ogg | Aap: Doston, 47 din! ... |
| s1_line2.ogg | Aap: ...Main ne "koi takat" bola tha ... |
| s1_line3.ogg | Doom: DOOM aa chuka hai! |
| s1_line4.ogg | Aap: Bhai DOOM bahar se bhi aa sakta tha ... |

Path: `voice-pack/assets/doomstory/sounds/voice/`. Game mein pack enable karo (F3+T se reload).
Line screen par kitni der rahe: `.minecraft/config/doomstory-common.toml`.

## Folders
    src/main/java/com/doomstory/
      Director.java      scene ki timeline + camera positions
      House.java         ghar + structure save/restore
      DoomVillain.java   villain + GeckoLib animations
      DoomCommand.java   /doom commands
      client/            camera, subtitles, renderer
      net/               server -> client messages
    src/main/resources/assets/doomstory/   model, skin, animations, sounds

## Plan
| Scene | Kya hoga | Status |
|---|---|---|
| 1 | Hook: ghar, chhat urna, kala aasmaan, Doom ki entrance | bana hua |
| 2 | Pehli mulaqat: registry, sword -> gajar | baad mein |
| 3 | Naukri: adha mahal, 100 block Creeper statue | baad mein |
| 4 | Jugaad: force field, TNT wapas, 50 murghiyan, cake trap | baad mein |
| 5 | Final fight: laal aasmaan, villagers, golems | baad mein |
| 6 | Ending: parcha | baad mein |

Note: villain ka look original hai (Marvel ke Doctor Doom ki copy nahi).
