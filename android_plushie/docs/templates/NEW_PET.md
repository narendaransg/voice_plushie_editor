# Template: adding a new pet

description: Step-by-step template for adding a new pet to the Save Room app (u got this!!!): the image list with file names, image-generator prompts with blanks to fill, the one line of code, and the test checklist.

A pet is **one line of code plus a set of images**. The app finds images by name, so the names matter more than anything else.

## 1. Decide the basics

| Blank | Example | Rules |
|---|---|---|
| `{ID}` | `otter` | lowercase letters only, unique |
| `{NAME}` | `River Otter` | shown in the app |
| `{BIOME}` | `water` / `air` / `land` | decides which habitat it lives in |
| `{LOOK}` | `a small sleek brown otter with a cream belly, round ears and long whiskers` | one sentence; reuse it in every prompt so the pet stays the same |
| `{COLOURS}` | `warm chocolate brown, cream, a teal scarf accent` | 2–3 colours |
| Unlock cost / level | `180` FP, level `2` | look at the existing pets for balance (120–220 FP, level 1–2) |

The **prefix** is `pet_{BIOME}_{ID}`, for example `pet_water_otter`.

## 2. Images to make (512 × 512, transparent)

| Files | How many | What |
|---|---|---|
| `pet_{BIOME}_{ID}_evo_01` … `_evo_09` | 9 | 3 life stages × 3 moods. 01–03 baby, 04–06 young, 07–09 adult. In each stage: 1st calm/sleepy, 2nd happy, 3rd proud |
| `pet_{BIOME}_{ID}_move_01` … `_move_06` | 6 | walking (land/air) or swimming (water: name them `_swim_01` … `_swim_06`). 2 frames per stage: 01–02 baby, 03–04 young, 05–06 adult |
| `pet_{BIOME}_{ID}_breach_01` … `_breach_03` | 3 | scared/sick during a breach (adult size) |
| `sheet_{ID}_cheer_01` … `_cheer_03` | 3 | celebrating (adult size) |

**21 images.** Only `_evo_01` is strictly required: anything missing falls back to the nearest image, so you can start with the evo set and add motion later.

## 3. Prompts (fill the blanks, attach an existing pet sprite as the style reference)

Style line, at the end of every prompt:
> Cute stylised mobile game pet sprite, soft painterly shading with crisp clean outline, big expressive eyes, soft top-left light, subtle rim light, full body, centred, facing three-quarter left, transparent background, no text, no shadow on the ground, 512x512. Match the art style of the attached reference.

**Generate `_evo_08` (adult, happy) first.** Then make every other image with the generator's edit mode on it ("same character, only change: …"). That keeps the pet looking like the same animal.

| File | Prompt (before the style line) |
|---|---|
| `_evo_08` | {LOOK}, adult, happy, smiling with sparkling eyes, colours {COLOURS}. |
| `_evo_07` | Same character, adult, calm and sleepy, eyes half closed, relaxed pose. |
| `_evo_09` | Same character, adult, proud, chest out, a tiny sparkle near its head. |
| `_evo_04/05/06` | Same character as a **young** animal: about 75% size, slightly bigger head and eyes, rounder body. Calm / happy / proud as above. |
| `_evo_01/02/03` | Same character as a **baby**: about 55% size, very big head and eyes, tiny limbs, extra fluffy. Calm / happy / proud as above. |
| `_move_01/02` (or `_swim_`) | Baby, mid-step (or mid-stroke) with the left foot (fin) forward / with the right foot (fin) forward. Same size and position in frame. |
| `_move_03/04` | Same for the young stage. |
| `_move_05/06` | Same for the adult stage. |
| `_breach_01/02/03` | Adult, frightened, ears/fins down, a faint sickly green aura, shivering pose; 02 leaning left, 03 leaning right. |
| `sheet_{ID}_cheer_01/02/03` | Adult, celebrating: 01 arms (fins/wings) up, 02 small jump with feet off the ground, 03 landing with a big smile and tiny confetti. |

## 4. Put the images in

Save them in one folder, write a mapping file, check, then import:
```
# assets/otter/map.txt
otter adult happy.png -> pet_water_otter_evo_08
otter adult calm.png  -> pet_water_otter_evo_07 cutout     # "cutout" removes a plain background
...
```
```bash
cd ~/voice_plushie_editor/android_plushie
python3 tools/import_art.py ../assets/otter ../assets/otter/map.txt           # check (writes nothing)
python3 tools/import_art.py ../assets/otter ../assets/otter/map.txt --apply   # import
```

## 5. The one line of code

In `app/src/main/java/com/raccoon/plushie/data/PlushieState.kt`, in `allPets`, add a line next to the other pets of the same biome:
```kotlin
PetSpec("otter", "River Otter", Biome.WATER, "pet_water_otter", 180, 2),
```
(id, name, biome, prefix, unlock FP, unlock level)

## 6. Test, then release

1. `tools/try_on_phone.sh`
2. Sanctuary: the pet shows in the shop at the right level and price. Unlock it, pet it, feed it, watch it roam. Trigger a breach (open Instagram during a block) to see the scared frames.
3. Commit: `git add -A && git commit -m "Pet: River Otter"`, then release as in PROCEDURES.md.
