# Easter eggs: spoilers (keep this to yourself)

| # | Egg | How to trigger | Reward | Code |
|---|---|---|---|---|
| 1 | Focus killstreaks | Complete 3, 5 and 7 focus blocks in one day. Blocks ended in the first quarter don't count. | 3: "UAV ONLINE" message. 5: "CARE PACKAGE", +1 70% chocolate and +2 herbs. 7: "CHOPPER GUNNER", +150 FP. | `completeFocusSession` in MainActivity.kt |
| 2 | Double XP | Tap the FP counter in the top bar 7 times within 2 s between taps | The next completed block earns 2× FP. Once per day; the counter shows "×2" while armed. | `onFpCounterTap` |
| 3 | Element 115 | Type `115` as the gate keycode | +115 FP and a hidden line. Once ever. | `EntryGateScreen` `onEnter` |
| 4 | Mission failed | Press End block before 25% of the block is done | "Mission failed. We'll get 'em next time." FP only for the minutes done. | `onCompleteNow` |

## Where the clues are
- The **user guide**, section 11 "Secrets", has one riddle per egg.
- **Offline spotlight posters** rotate daily. 3 of the 10 are riddles, with the badge "INTERCEPTED TRANSMISSION" (`RemotePosterRepository.offlineSpotlights`).
- **Long-press the title** at the top of any screen to get a random riddle (`EasterEggClues`).

## Ideas for future eggs
- A poster with a hidden CTA to a rarely visited section.
- An Ink Ribbon typewriter sound on the 100th focus block.
- A secret pet name that changes its sprite tint.
