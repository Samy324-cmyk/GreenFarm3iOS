# Provenance: market, enclosures and production timers

Reference: Green Farm 3 Android 4.4.4, SHA-256
`3081eded66775b99790b35e2980057a9ac559afa08bba6daa94bc21fa325092d`.

## Wind and flower enclosures

Items 1010 and 1011 are building table rows 20 and 21, respectively.
The APK registers a 12 × 12 enclosure in `cGame.ws`, derives membership
from animal positions in `Pa`, and checks the five-animal limit in `as`.
Moving the same animal within its own full enclosure is not a new admission.
The enclosure grid is separate from the map's walkability grid. Android
`s1.u` keeps idle roaming within the same enclosure, but `s1.j0` masks out
enclosure membership when copying the grid for pathfinding.
LATAM strings 532–533 define the capacity warning; strings 8235 and 8237
describe moving the enclosure with its blue sign. The descriptions do not
give these fences the egg or milk bonuses of the separate coop and stable.

## Shared timer art

The APK uses `s1.v2` and the common progress panel for the normal remaining
time of trees, hives and crops. The shared "Listo en…" panel is intentional,
but the start time and duration must come from the current producer.
From the source catalog, normal hives take 450 seconds and deluxe hives
300 seconds. Scared hives use the hive-specific message 12413.

## Market information

The source Android panel 2 has 213 controls; the earlier MIDP panel has
fewer. This is not evidence that the entire store already behaves identically.
Android `cGame.Ww` selects an animal's production from table 0, including
the mature row when the card describes a juvenile. Its `Tw` maps production
IDs to the appropriate compact icon. On expanded livestock cards, `QJ` displays
the quantity of the primary product; this replaces the legacy generic
coin stat on that details view only, not the actual purchase price. If a
mature animal row defines a secondary product, the compact details show
its original icon as well (e.g. milk and wool). Crop and tree products
come from catalog data, not generic category icons. The two versions can be compared against
these source resources; a live Android marketplace comparison is still
unverified.

## Updating an existing game

Run `tests/emulator/check_upgrade.py` with the previous and candidate JARs.
The test replaces only the executable in a private copied RMS profile,
at exactly the same filename, and compares the running farm before updating
and after two cold launches. Its optional level-43 profile is prepared by
the previous game, not by rewriting a real player's save.
