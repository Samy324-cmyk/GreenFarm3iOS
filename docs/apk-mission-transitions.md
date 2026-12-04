# APK 4.4.4 mission transition audit

Source APK SHA-256: 3081eded66775b99790b35e2980057a9ac559afa08bba6daa94bc21fa325092d.
Catalog `assets/800x480/13`, table 6, has 304 rows. Rows 297–303 map to quests 9297, 9299, 9301, 9302, 9303, 9304, 9305.

- `cGame.hk()` DEX code units 0x0018–0x0044: level >=10, no guided phase, row 297 not completed; `XA()` saves journal fields and `VA(297,0,true)` inserts it. Starts phase 1000.
- `hk()` 0x0046–0x0090: level >=15, row 298 completed, row 299 not accepted (the `dB(I)` predicate tests status >=2); row 300 or 301 is introduced via `VA`. `YA(I)` stores the displaced slot.
- `XA/YA` save row, status, three objective counters, three completion flags. `SA/TA` restore them and rebuild labels via `VA(row,slot,false)`.
- `ea()` 0x011c–0x013c: accepting row 298 starts phase 1026. 0x0154–0x016e: accepting row 302 starts phase 1060.
- `Yq()` packed switches at 0x0064 and 0x006b dispatch 1000–1038 and 1052–1085. Phases 1026–1028 use dialogue IDs 967–969, 1030 uses 970, 1032 uses 972, 1035 uses 971. Phase 1038 selects the dog. `fH()` 0x00b4–0x00c1 opens the toy market after 1035; 0x0095–0x00a2 dispatches objective 2992/44 at 1039.
- Beekeeping phases 1061, 1062, 1065, 1068, 1070, 1072, 1074, 1076, 1081 use text IDs 12349, 12356, 12357, 12350, 12351, 12352, 12353, 12354, 12355. 1082 dispatches objective 6093/48.

MIDP adaptation: preserve the one displaced slot in the existing four-slot journal using a versioned JRN extension and the native quest constructor. Do not overwrite other ordinary missions that may advance during a lesson. This differs from the APK's full snapshot and is an explicit adaptation to prevent progress loss. Emulator tests remain necessary to establish gameplay parity.

## Predator approach (Android 4.4.4)

- In `s1.v0()` (0x0196–0x01ab) the predator tap marks the dog as attacking before `n2` sends it to the predator's world position. `cGame.po()` does the same for the guided encounter.
- `s1.j0(II)` (0x0128–0x0154) starts a long attack near the end of the route, at path node index 2. The short-route attack branch (0x0155–0x0192) moves the dog 90% closer when either axis is over 40 units away.
- `cGame.Aq(II)` (0x0422–0x0426) gives pet actors speed 150. The J2ME port uses that speed for the approach only, retains the native dog animation and fight, and uses world coordinates so a camera drag cannot move the dog or its target.

## Harold's guided visit (quest 9301)

- APK journal row 299 (ID 9301) requires row 298. Its final condition is actor ID 2073 and event 45; LATAM string 2397 explicitly says zorro. The wolf is a different encounter.
- `cGame.ea` 0x013e–0x0150 starts phase 1052. `Yq` phases 1052–1053 point to the mailbox (building subtype 15) and the mailbox list. `g8` 0x02e1–0x0319 restricts the guided cue to row 0, Harold, and points to his help/visit control. `Yq` phase 1056 spawns the fox (row 73), and 1057 waits for completion with no visit-energy condition.
- `cGame.tJ` refreshes the saved player dog by breed; `cGame.iK` applies that dog to the visit actor. In MIDP this is a temporary appearance/identity snapshot; the farm's normal visit template is hidden until an encounter.
