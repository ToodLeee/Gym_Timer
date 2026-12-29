# Timers: custom, routines, favorites

Approved on 29 December 2026 from a clickable draft.

**Why:** All timers you need are at hand and start whenever you want. It is not a workout planner: no weights, no set counting, no rest timer. Hevy does that.

## What it does

- The first tab is called **Timers** and has four modes: **Custom, Routines, Favorites, All**. The app opens in the mode and routine used last.
- **Custom** is a timer without an exercise. You drag the points of the curve or tap minus and plus. *Save* asks for a name and puts it in Favorites. This replaces the plus button for new exercises.
- **Reps:** one line with the counter on the left and *Until I stop* on the right. Both are always visible, so nothing moves. Touching the counter switches to counting.
- **Until I stop is the usual case**, also for the 40 exercises.
- **Routines:** a name and exercises. Tap a name or swipe sideways. An exercise has the same timing everywhere.
- **Favorites:** a star on every tile and row.
- **All:** every exercise with search and muscle groups.
- **Tiles or list:** tiles show the curve and the times in the colors of the phases. The choice is in Settings.
- The timer used last has a filled play button. The headphone button starts it, unless another timer is open.
- Play starts. A tap anywhere else opens the exercise in the same timer. From there, *Name, words and sounds* leads to the full editor.

## Approaches

| Approach | Trade-off |
| --- | --- |
| A. Modes on top, rows | Everything is one tap away, but plain |
| B. The timer is the main screen | Best way to set times, but little room for exercises |
| C. A board of tiles | Best overview, but easy to start by accident |

**Chosen:** the modes of A, the timer of B under Custom, the tiles of C with a play button, and the rows of A as an option.

## How it is stored

`lists.json` holds favorites, routines, the custom timer, the mode and the routine. The custom timer is an exercise with the id `custom`, so a set runs it like any other. Deleting an exercise takes it out of every list.
