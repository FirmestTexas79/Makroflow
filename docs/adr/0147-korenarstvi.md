# 0147 – Kořenářství v Hlubině

## Kontext
Svět 3 (Hlubina, ADR 0106) neměl žádné sběrné povolání. Samuel schválil Kořenářství podle návrhu: rýč ve
čtyřech stupních, AFK sběr, čtyři kořeny podle hloubky ve **stávajících** lokacích zóny 3 (žádná nová mapa),
Kořenářův set, stromy I a II, ocenění, koření do Vaření, kořeny do Alchymie a jídla v hostinci. Oblečení a
nástroje kreslit pečlivě po pixelech.

## Rozhodnutí
- **Dovednost** `Skill.ROOTCRAFT` („Kořenářství“, id `rootcraft`) na konci enumu, sběr jako ostatní (`GatherSpot`,
  AFK, dvojitý kus, efektivita). Strom I `gathering(…, "rootc", …)` se synergií „Odvar z kořínků“ (XP za sklizeň),
  strom II `gathering2(…)`.
- **Místa** (kódy 38–41, kořen místa je nejčastější úlovek, Srdeční výhonek jen na mostě a u kmene):

| místo | lokace | uzel | efektivita | s / kus | XP |
|---|---|---|---|---|---|
| Kořínky v betonu → Vláskový kořen | Stanice 8 (`ROOT_CAMP`) | `kor_vlasky` | 10 | 270 | 14 |
| Hlízy u zábradlí → Světélkující hlíza | Pozorovatelna B (`ROOT_WATCH`) | `kor_hlizy` | 40 | 480 | 34 |
| Bok Kořenového mostu → Kořen Spící | Kořenový most (`ROOT_BRIDGE`) | `kor_spici` | 80 | 720 | 62 |
| Výhonek v lávce → Srdeční výhonek | Kmen (`ROOT_TRUNK`) | `kor_vyhonek` | 140 | 1020 | 110 |

  Mapy se nepřegenerovávaly: v `Root*.kt` přibyl uzel, hrana, oblast klepnutí a `ROOT_PATCH` (pata záhonu v art px),
  totéž v `gen_*.py`. Záhon kreslí `HerbPatchView` (společný s Bylinkářstvím) – 24 × 20, tři stadia
  (vykopáno → roste → zralé). Mapa Kmene má 432 art px na šířku, záhon je tam 2× větší (`RootTrunk.ROOT_SCALE`).
- **Rýč** – nový slot `GearSlot.SPADE` v záložce **TOOLS 3**. Starý rýč (84, síla 10) se najde jednou u prvního
  záhonu (u ohňové hlídky na Stanici 8); měděný 25 / stříbrný 60 / zlatý 150 (85–87) jako srpy – recept chce kořen
  z místa o stupeň snazšího a bobule.
- **Kořenářův set** (88–91): Kořenářská kápě (lampička s hlízou), Voskovaná zástěra, Kalhoty s kůrovými chrániči,
  Ovinuté boty; bonusy jako ostatní sady povolání (+25–30 % XP, +60 / +200 efektivity, +8 % dvojitý kus, +3 h AFK),
  bonus sady +10 % XP, +5 % dvojitý kus, +2 h AFK. Recepty: kořeny + region 2 + region 1.
- **Koření** (na konec enumu `Spice`): Křen (běžné, 1,5 / h) a Světlý zázvor (vzácné, 0,2 / h). Jídla na konci
  `Dish`: Křenová omáčka (XP Kořenářství), Uzené s křenem (efektivita rýče), Zázvorový čaj z Hlubiny (dvojitý kořen).
- **Alchymie:** kořeny přibyly do čtyř lektvarů kruhu II a III (První doušek, Lektvar regenerace, Fénixův elixír,
  Elixír nesmrtelnosti).
- **Ocenění** – kategorie `ROOTCRAFT` (Kořínkář, Lucerna z hlízy, Tep pod mříží, Mistr kořenář).
- **Art:** `tools/skillart/root_art.py` → `gen_root_art.py` → `skills/RootArt.kt`. Rýče a set jsou ruční mřížky
  16 × 16, kořeny ruční mřížky 12 × 12, záhony z dílů iconkit. Koření a jídla v `cook_art.py` / `dish_art.py`.
- Animace postavy u záhonu: `HeroAnims` „rootcraft“ → kopání (`mining`).

## Důsledky
- `CookingTest`: 9 povolání s kořením, 37 jídel. `AlchemyTest`: suroviny regionu 2 + kořeny.
- Nové budoucí nástroje světa 3 mohou chtít kořeny (zatím žádné).
