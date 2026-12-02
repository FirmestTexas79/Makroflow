# 0144 – Bylinkářství v Bludné bažině (region 2, nové povolání 1/3)

Stav: přijato · prosinec 2026 · navazuje na 0035, 0119, 0120, 0125

## Kontext
Samuel chce tři nová povolání (jinak rozšířit těžbu, kácení a mušky). Bažina, Popelavá pláň a Hlubina zatím žádné
povolání neměly. Návrh: Bylinkářství (Bažina), Vaření (Ozvěna), Kořenářství (Hlubina); začíná se Bylinkářstvím.

## Rozhodnutí
- `Skill.HERBALISM` „Bylinkářství“ – sběrná AFK dovednost jako ostatní (efektivita srpu + level + strom),
  strom ze šablony (Bylinkář I–III, Ostrý srp, Plná brašna, Mlha do rána, Mistr bylinkář; synergie „Byliny do kotle“
  → XP za Výrobu) a Strom II (… „Pán bažin“).
- **Byliny** (`Resource.HERB_*`, `isHerb`): Rašeliník, Blatouch, Svítivka, Bludičkový květ.
- **Čtyři trsy v Bludné bažině** (`GatherSpot` 25–28, uzly `byl_*` v `Swamp.MAP` i `gen_swamp.py`), každý s tabulkou
  úlovků jako rybaření:

  | místo | efektivita | kus | XP | úlovky |
  |---|---|---|---|---|
  | Rašeliniště | 10 | 4 min | 12 | rašeliník 85 / blatouch 15 |
  | Blatouchy u tůně | 35 | 7 min | 30 | rašeliník 30 / blatouch 60 / svítivka 10 |
  | Svítivky u věže | 70 | 11 min | 55 | blatouch 25 / svítivka 60 / bludičkový květ 15 |
  | Bludičkový palouk | 120 | 16 min | 95 | rašeliník 10 / svítivka 40 / bludičkový květ 50 |

- Na mapě `HerbPatchView` (24 × 20 art px): zralý trs; když se sbírá, s každým kusem se poseče a doroste
  (posečeno → roste → zralé). Hrdina u trsu pracuje v podřepu (animace „doing“).
- **Srp** (`GearSlot.SICKLE`, nová záložka vybavení TOOLS 3 – místo i pro další povolání): starý leží v trávě
  u prvního trsu, měděný / stříbrný / zlatý: kov + dřevo + bylina z trsu o stupeň snazšího.
- **Bylinkářův set** (kódy 65–68): Bylinkářův klobouk, Bylinkářský kabátec, Kalhoty z kopřivového plátna,
  Rašelinné boty – byliny + ryby, ovoce a nálezy z regionu 2 + suroviny regionu 1; bonus sady jako u ostatních.
- **Alchymie**: Bylinkový odvar chce i rašeliník, Protijed blatouch a Jantarová mysl bludičkový květ
  (už koupené stupně se nemění).
- Ocenění v nové kategorii Bylinkářství (Rašelinář, Zlatý břeh, Svítí i v kapse, Mistr bylinkář),
  sekce „Z bažiny“ v Surovinách, statistiky v deníku, zdroje v kartě předmětu.
- Grafika: `tools/skillart/herb_art.py` (iconkit, objemový styl) → `gen_herb_art.py` → `HerbArt.kt`.
- Strom dovedností má teď deset dovedností – záložky jsou ve dvou řadách po pěti.

## Důsledky
- Testy: HerbalismTest (místa, tabulky, uzly a klepnutí v bažině, srpy a dosah, set, strom, Alchymie, stadia trsu).
- Další na řadě: Vaření (Ozvěna) a Kořenářství (Hlubina) – srp už otevřel záložku TOOLS 3 pro jejich nástroje.
