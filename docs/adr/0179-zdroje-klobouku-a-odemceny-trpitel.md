# 0179 – Zdroje klobouků a odemčený Trpitel pro testery

## Kontext
Po ADR 0178 padaly všechny klobouky kromě čapky a koruny z jedné kaskády truhel (týdenní i raidová, legendární hod 1–4 %).
Klobouky měly být vázané na místo, kam tematicky patří.

## Rozhodnutí
Každý klobouk má právě jeden zdroj a padne jen jednou (kdo ho má, znovu ho nedostane):

| Klobouk | Zdroj | Šance |
|---|---|---|
| Cylindr, Baret | legendární hod týdenní i raidové truhly | 1 / 2 / 4 % (bronz / stříbro / zlato) |
| Sombrero | raidová truhla po Ignileovi | 25 % |
| Kovbojský klobouk | raidová truhla po Vessanovi | 25 % |
| Rybářský klobouk | rybaření | průměrně 150 odpracovaných hodin |
| Pirátský klobouk | archeologie | průměrně 150 odpracovaných hodin |
| Slaměný klobouk | poslední fáze úkolu Louky (meadow_mastery) | jistá |
| Služební čepice | první dosažení Platiny v hodnocené Aréně | jistá |
| Kuchařská čapka | sparing s Gudwinem (0177) | 12 % |
| Královská koruna | jen promo kód (0178) | — |

- Raid: boss se vrací jednou za 4 týdny a truhla je jedna za týden, proto 25 % (≈ 4 výhry nad bossem), ne 5 %.
- Sběr: šance `1 − e^(−hodiny / 150)` podle odpracovaného času – nezáleží na rychlosti nástroje ani na tom, jak často se vybírá.
- Archeologie je v Písečné hrobce a Pralese, ne v Dolech – popis pirátského klobouku opraven („poklad v písku“).
- `HatDrops.catchUp` při vstupu na mapu doplní slamák a čepici těm, kdo louku / Platinu splnili dřív.

Trpitel v raidu: zámek „jen po zvoleném konci“ je za přepínačem `Raid.SECRET_LOCK_ENABLED = false`, dokud hrají jen testeři.
Před vydáním přepnout na `true`.
