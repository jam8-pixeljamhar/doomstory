# Doom Story (Minecraft 1.20.1 Forge + GeckoLib) - version 0.2.0

## Jar banana (GitHub)
Saari files repo mein upload karo. Actions > Build mod > Artifacts > doomstory-jar.

## Game
1. `mods` folder se PURANI doomstory-0.1.0.jar delete karo.
2. doomstory-0.2.0.jar aur GeckoLib (Forge 1.20.1) daalo.
3. Nayi Superflat Creative world, cheats ON. Render Distance 16.
4. NORTH ki taraf dekho aur `/doom build` (ghar, mahal; daayen taraf 115 block khali jagah chahiye)
5. `/doom play` - poori kahani ek saath

## Commands
| Command | Kaam |
|---|---|
| /doom build | set banata aur save karta hai |
| /doom play | scene 1 se 6 tak |
| /doom scene 1..6 | koi ek scene (retake) |
| /doom next | agla scene |
| /doom reset | sab wapas |
| /doom save | ghar/mahal mein apni tabdeeli save (pehle /doom reset) |
| /doom camera false | cinematic camera band |

Scenes: 1 Hook, 2 Pehli mulaqat, 3 Naukri + statue, 4 TNT / murghiyan / cake, 5 Final fight, 6 Ending.

## Apni awaaz
doomstory-voice-pack.zip ko `resourcepacks/doomstory-voice` folder mein extract karo.
`assets/doomstory/sounds/voice/` ki files apni recording (OGG Vorbis, mono) se replace karo.
s3_line2.ogg = scene 3, line 2 (lines ki list: Script.java). Cake music: sounds/music/emotional.ogg.
Line kitni der rahe: config/doomstory-common.toml.
Recording ke waqt F1 mat dabana, subtitles chhup jate hain.
