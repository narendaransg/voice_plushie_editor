# Template: adding a new garden tree

description: Step-by-step template for adding a new tree to the Save Room 3×3 garden (u got this!!!): the image list with file names, image-generator prompts with blanks to fill, the one line of code, and the test checklist.

A tree is **one line of code plus 13 images**. The app finds images by name.

## 1. Decide the basics

| Blank | Example | Rules |
|---|---|---|
| `{ID}` | `maple` | lowercase letters only, unique |
| `{NAME}` | `Autumn Maple` | shown in the app |
| `{LOOK}` | `a Japanese maple with a short twisting trunk and layered canopy of five-pointed red leaves` | one sentence; reuse it in every prompt |
| `{COLOURS}` | `crimson and amber leaves, dark grey-brown bark` | |
| Unlock level / plant cost | level `5`, `90` FP | existing trees: level 1–6, 40–95 FP |
| Note | `Fiery autumn canopy` | the short line under the name in the shop |

The **prefix** is `tree_{ID}`, for example `tree_maple`.

## 2. Images to make (512 × 512, transparent)

| Files | How many | What |
|---|---|---|
| `tree_{ID}_growth_01` … `_growth_04` | 4 | still images of each stage: 01 seedling, 02 sapling, 03 young tree, 04 full tree |
| `tree_{ID}_anim_01` … `_anim_06` | 6 | wind-sway pairs: 01–02 sapling, 03–04 young tree, 05–06 full tree (each pair = leaning slightly left / slightly right) |
| `tree_{ID}_breach_01` … `_breach_03` | 3 | full tree during a breach: wilting, greyed, with a faint red-pink sickly mist |

The garden swaps the `_anim_` pair every second or so and adds a gentle code sway. If a pair is missing it uses the still `_growth_` image.

## 3. Prompts (attach `tree_birch_growth_04` or `tree_sakura_growth_04` as the style reference)

Style line, at the end of every prompt:
> Stylised semi-realistic mobile game garden sprite, painterly with crisp edges, soft top-left light, standing on a small round patch of soil and grass, trunk base at the bottom centre of the frame, transparent background, no text, 512x512. Match the art style of the attached reference.

**Generate `_growth_04` first**, then make every other image with edit mode on it so it's clearly the same tree. Keep the soil patch at the same place and size in every image, or the tree will jump when the frames change.

| File | Prompt (before the style line) |
|---|---|
| `_growth_04` | {LOOK}, fully grown, lush and healthy, colours {COLOURS}. |
| `_growth_03` | Same tree as a young tree, about 70% height, thinner trunk, smaller canopy. |
| `_growth_02` | Same tree as a sapling, about 40% height, a thin stem with a few leaves. |
| `_growth_01` | Same tree as a tiny seedling, two or three leaves just out of the soil. |
| `_anim_01` / `_anim_02` | The sapling (`_growth_02`) with its leaves and stem bending slightly to the left / to the right in a gentle breeze. |
| `_anim_03` / `_anim_04` | The young tree, canopy swaying slightly left / right in a gentle breeze, a couple of leaves lifting. |
| `_anim_05` / `_anim_06` | The full tree, canopy swaying slightly left / right in a gentle breeze, one or two leaves drifting off. |
| `_breach_01` | The full tree wilting, leaves drooping and partly grey, a faint red-pink sickly mist around the canopy. |
| `_breach_02` / `_breach_03` | Same as breach_01, the mist slightly shifted left / right (it pulses in the app). |

## 4. Put the images in

```bash
cd ~/voice_plushie_editor/android_plushie
python3 tools/import_art.py ../assets/maple ../assets/maple/map.txt           # check (writes nothing)
python3 tools/import_art.py ../assets/maple ../assets/maple/map.txt --apply   # import
```
Mapping lines look like `maple full.png -> tree_maple_growth_04` (add ` cutout` for a plain background).

## 5. The one line of code

In `app/src/main/java/com/raccoon/plushie/data/PlushieState.kt`, in `enum class TreeSpecies`, put a comma after the last tree (`BAMBOO(...)`) and add your line under it:
```kotlin
    BAMBOO("bamboo", "Bamboo Cluster", "tree_bamboo", 6, 95, "Fast-sprouting grove stalk"),
    MAPLE("maple", "Autumn Maple", "tree_maple", 5, 90, "Fiery autumn canopy")
```
(enum name, id, name, prefix, unlock level, plant cost FP, note)

## 6. Test, then release

1. `tools/try_on_phone.sh`
2. Garden: the tree shows in the plant menu at the right level. Plant it and run 2, 4 and 6 short blocks to see each stage sway. Breach it once.
3. Commit: `git add -A && git commit -m "Tree: Autumn Maple"`, then release as in PROCEDURES.md.
