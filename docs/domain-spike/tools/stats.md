## Existing worlds (worlds.json + protocol/recordings/stages)

min / median / max. "statement" = characters of the goal the stage opens with; "widest goal" and "widest hyp" = the longest goal / hypothesis line seen anywhere in the stage recording.

| world | stages | moves (par) | statement | widest goal | widest hyp |
|---|---|---|---|---|---|
| intro | 5 | 1 / 3 / 4 | 5 / 13 / 13 | 5 / 13 / 13 | 0 / 10 / 10 |
| seed | 5 | 3 / 3 / 4 | 9 / 14 / 19 | 13 / 21 / 29 | 0 / 0 / 0 |
| add | 15 | 4 / 6 / 9 | 9 / 21 / 33 | 17 / 29 / 41 | 0 / 0 / 30 |
| mul | 18 | 3 / 5.5 / 12 | 9 / 24 / 49 | 9 / 29 / 63 | 0 / 0 / 32 |
| pow | 20 | 2 / 4 / 14 | 9 / 27 / 63 | 9 / 33 / 81 | 0 / 0 / 32 |
| implication | 18 | 1 / 3 / 8 | 5 / 5 / 23 | 5 / 5 / 23 | 0 / 18 / 26 |
| cancel | 15 | 2 / 4 / 9 | 5 / 5 / 9 | 5 / 5 / 10 | 14 / 18 / 31 |
| inequality | 19 | 2 / 5 / 12 | 5 / 9 / 23 | 5 / 15 / 35 | 0 / 14 / 26 |
| integer | 17 | 2 / 5 / 9 | 5 / 9 / 31 | 9 / 18 / 57 | 0 / 9 / 24 |
| canopy | 12 | 3 / 5.5 / 12 | 5 / 13 / 18 | 5 / 19.5 / 37 | 0 / 14 / 44 |
| **all** | 144 | 1 / 4 / 14 | 5 / 13 / 63 | 5 / 18 / 81 | 0 / 9 / 44 |

## Spike sub-worlds

| sub-world | stages | moves | statement | widest goal | widest hyp | over the existing maximum |
|---|---|---|---|---|---|---|
| 1 group | 13 | 3 / 4 / 8 | 5 / 9 / 33 | 5 / 10 / 37 | 0 / 13 / 18 | - |
| 1 ring | 9 | 3 / 4 / 5 | 9 / 15 / 27 | 9 / 19 / 32 | 0 / 0 / 0 | - |
| 3a derivative rules | 14 | 4 / 5 / 21 | 7 / 24 / 55 | 13 / 32 / 81 | 0 / 0 / 40 | D_pow |
| 2e dimension | 4 | 4 / 4.5 / 12 | 6 / 18.5 / 27 | 15 / 37 / 39 | 19 / 19 / 46 | planes_meet |
| X needs a new move | 3 | 5 / 11 / 17 | 10 / 14 / 34 | 16 / 32 / 36 | 16 / 31 / 48 | inj_iff_ker, indep_compl_def |
| 3b limits | 6 | 9 / 13 / 21 | 5 / 15 / 19 | 34 / 59 / 65 | 10 / 52.5 / 62 | lim_shift, lim_neg, lim_add, lim_add_raw, lim_unique |
| 2b linear maps | 12 | 3 / 5 / 8 | 7 / 16 / 37 | 15 / 39.5 / 50 | 0 / 15 / 15 | - |
| 2c kernel | 6 | 3 / 4.5 / 9 | 5 / 13 / 20 | 5 / 13 / 28 | 12 / 15 / 31 | - |
| 2d matrices | 6 | 3 / 5.5 / 15 | 9 / 35.5 / 63 | 21 / 77 / 147 | 0 / 0 / 0 | mat_mul_one_by_hand, tr_mul_comm |
| 4 probability | 10 | 2 / 5.5 / 12 | 7 / 18.5 / 35 | 7 / 24.5 / 63 | 0 / 22.5 / 48 | P_union, total_prob, indep_compl |
| 4b expectation | 6 | 3 / 4.5 / 6 | 7 / 14 / 31 | 15 / 30 / 45 | 0 / 0 / 25 | - |
| 2a vector space | 11 | 3 / 4 / 6 | 9 / 15 / 27 | 13 / 21 / 32 | 0 / 0 / 17 | - |
| **all** | 100 | 2 / 5 / 21 | 5 / 15 / 63 | 5 / 23.5 / 147 | 0 / 0 / 62 | |

Existing maxima used for the flags: moves 14, widest goal 81, widest hyp 44.

Existing 90th percentile: moves 9, widest goal 41, widest hyp 26. Spike 90th percentile: moves 11, widest goal 59, widest hyp 46.

