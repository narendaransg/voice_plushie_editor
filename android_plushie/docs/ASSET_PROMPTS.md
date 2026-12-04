# Asset prompts: crate opening, weekly event, notification icons

description: Image-generator prompts and drawable file names for the u got this!!! (Save Room) app's daily crate opening animation, rarity glows, the weekly "Outbreak Ops" event, and notification icons, plus the rules for consistent art.

Prompts for an image generator, ready to paste. File names are the drawable names the app will look up. Import them with `tools/import_art.py` (PROCEDURES.md, P2), which checks, renames and converts them to WebP. If a file is missing, the app falls back to a code animation and the asset can arrive later.

## Rules for every image

- **Attach a style reference.** Upload the existing `prop_mystery_box` image (and one pet sprite) with each prompt and say "match this art style". This keeps the new art consistent with the old.
- **Size:** 512 × 512 PNG, **transparent background**, subject centred, filling about 80% of the frame. Banners are 1600 × 600.
- **Animation frames:** generate frame 1, then use the generator's *edit* / *image-to-image* mode on frame 1 for the others ("same crate, same camera angle, same size and position, only change: …"). Generating each frame from scratch makes the crate drift between frames.
- **Never ask for text, logos or real game characters.** The event is an original survival-horror × military-ops mash-up. It uses no Umbrella logo, no Leon or Ghost, and no CoD or RE wordmarks. Generators refuse or garble those anyway, and original art keeps the app safe to share.
- **Light:** soft key light from the top-left, dark game-UI friendly, slight rim light so it reads on the app's near-black green background (#101814).

Shared style line (paste at the end of each prompt):
> Stylised semi-realistic mobile game item art, painterly with crisp edges, soft top-left key light, subtle rim light, rich but not neon colours, transparent background, no text, no logo, no watermark, centred, 512x512.

---

## 1. Daily crate: opening animation (8 frames + 4 glows)

The crate is the existing Mystery Box, a dark military supply crate. Same crate in every frame.

| File | Prompt |
|---|---|
| `crate_idle_01` | A sturdy closed military supply crate with dark olive-green painted wooden panels, worn brass corner caps and two brass latches, a small rounded padlock plate on the front. Faint warm golden light leaks from the thin seam under the lid. Three-quarter front view, slightly from above. *(style line)* |
| `crate_idle_02` | Same crate as frame 1, same angle and size. The only change: the golden light at the lid seam is a little brighter, as if the crate is breathing. *(style line)* |
| `crate_shake_01` | Same crate, same size, tilted about 6° to the left as if something inside is pushing, tiny puffs of dust at the bottom left corner, light at the seam brighter. *(style line)* |
| `crate_shake_02` | Same crate, tilted about 6° to the right, lifted a few pixels off the ground with a small dust puff under it, seam light pulsing brighter. *(style line)* |
| `crate_unlock_01` | Same crate, upright, both brass latches flipped open with small motion streaks, the padlock plate glowing, bright golden-green light now spilling from all four lid seams. *(style line)* |
| `crate_open_01` | Same crate, lid flung halfway open and tilting back, a burst of warm golden light and small sparkles shooting upward from inside, a few wood splinters and dust flecks in the air. *(style line)* |
| `crate_open_02` | Same crate, lid fully open resting backwards, a tall soft column of golden light rising from inside, sparkles drifting, the inside lined with dark green fabric. *(style line)* |
| `crate_open_empty` | Same crate, lid fully open, no light, empty dark-green fabric lining inside, calm and slightly dim, used for "already opened today". *(style line)* |

Rarity glows, shown behind the reward when it's revealed (same size, transparent):

| File | Prompt |
|---|---|
| `reward_glow_common` | A soft circular burst of silver-white light rays fading to transparent at the edges, gentle, no object in the centre, transparent background, 512x512. |
| `reward_glow_rare` | Same burst shape, cool blue light rays with a few small blue sparkles, no object in the centre, transparent background, 512x512. |
| `reward_glow_epic` | Same burst shape, rich violet-purple rays with small sparkles and a faint ring, no object in the centre, transparent background, 512x512. |
| `reward_glow_legendary` | Same burst shape, brilliant gold rays with a thin bright ring, star-shaped sparkles and drifting embers, no object in the centre, transparent background, 512x512. |

---

## 2. Weekly event: "Outbreak Ops"

Once a week, on a random day, the app turns into a night-ops extraction in an abandoned research facility: survival horror meets military ops. The palette is midnight blue-black, hazard amber, biolab teal and night-vision green.

| File | Size | Prompt |
|---|---|---|
| `bg_event_banner` | 1600×600 | Wide cinematic game event banner, no text. An abandoned underground research facility corridor at night, flickering teal emergency lights, hazard-striped blast door half open on the right, a parachuted military supply crate landed in the foreground on the left, scattered green herb plants in cracked lab planters, faint night-vision green scan lines and a tactical HUD grid overlay at very low opacity, moody, atmospheric, empty space in the centre-left for the app to overlay a title. Stylised semi-realistic mobile game key art, painterly, no text, no logo, no characters. |
| `event_crate_idle` | 512×512 | A military air-drop supply crate, matte black metal with hazard amber stripes and teal glowing lock panel, a collapsed olive parachute draped over one corner, small blinking amber beacon on top, an original simple hexagon-and-leaf emblem stencilled on the side (no letters). Three-quarter front view. *(style line)* |
| `event_crate_open` | 512×512 | Same air-drop crate, same angle, side panels blown open, teal and amber light bursting out with sparks and smoke wisps, parachute still draped on the corner. *(style line)* |
| `event_badge` | 512×512 | A circular military-style medal badge, gunmetal rim with hazard amber notches, the centre a teal glowing hexagon containing a single stylised green herb leaf crossed with a small compass needle, tiny engraved stars around the rim, no text. *(style line)* |
| `buff_fp_boost` | 512×512 | Game buff icon: a compact ammo-box shaped tin filled with glowing golden coins, a bright upward arrow of light above it, amber and gold palette, round dark backplate. *(style line)* |
| `buff_herb_rush` | 512×512 | Game buff icon: three fresh green herb sprigs bound with a teal medical band, small healing sparkles, round dark backplate. *(style line)* |
| `buff_shield_ops` | 512×512 | Game buff icon: a sleek tactical shield with a teal energy edge and a small amber visor-slit, faint hexagon pattern, round dark backplate. *(style line)* |
| `bg_event_tile` | 1024×1024 | Seamless tileable dark background texture: midnight blue-black metal floor plates with faint hexagon pattern, very subtle teal light scratches and amber hazard dust, low contrast so text stays readable on top, no objects, no text. |

The app lays the event title text over the banner itself, so it stays sharp and you can rename the event without new art.

---

## 3. Notification icons (status bar)

Android draws these as **white silhouettes**: any colour is ignored. Ask for a pure white shape on transparent, 96 × 96, thick simple lines, no gradients and no thin details.

| File | Prompt |
|---|---|
| `ic_stat_poster` | Simple flat icon, a small handheld radio transceiver with two signal arcs, solid pure white shape on transparent background, thick bold strokes, no gradients, no shading, 96x96. |
| `ic_stat_event` | Simple flat icon, a supply crate hanging under a small parachute, solid pure white shape on transparent background, thick bold strokes, no gradients, no shading, 96x96. |

If the generator struggles with the white silhouette, skip these: the app falls back to its current notification icon.

---

## Checklist

- [ ] Crate: 8 frames + 4 glows
- [ ] Event: banner, 2 crate frames, badge, 3 buff icons, background tile
- [ ] Notification icons (optional)
- [ ] Import with `tools/import_art.py` (PROCEDURES.md, P2), then test on the phone (P4)
