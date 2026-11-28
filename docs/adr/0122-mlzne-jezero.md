# 0122 – Mlžné jezero: vedlejší lokace pod Ozvěnou

**Stav:** přijato · **Datum:** 2026-11-29

## Kontext
Rybaření (ADR 0120) má mít tři místa v různých lokacích. Zóna 2 měla jen čtyři lokace (pláň, sad, kaňon, Ozvěna),
takže třetí místo dostalo vlastní vedlejší lokaci. Hodí se i pro Archeologii, která přijde po Rybaření.

## Rozhodnutí
- **Vstup:** v zábradlí promenády Ozvěny vpravo od výtahu je branka (`OzvenaCity.LAKE_NODE` = `k_jezeru`) a z ní
  vedou kamenné schody dolů skalní hranou do mlhy propasti. Lore: mlha nad propastí stoupá z jezera, ne naopak.
- **Mapa** 160 × 320 (`tools/mapgen/gen_lake.py`, díly `tools/mapgen/lake/lake_parts.py`): nahoře skála pod městem se
  schody a břečťanem, pod ní vlhký břeh s pěšinou, **chatrč starého rybáře** na kůlech (prkna, střecha s mechem,
  okno se světlem, síť s plováky, vesla), sušák sítí, tři smuteční vrby, cedulka; pod břehem velké jezero s pěnou
  u břehu, **dlouhé molo** s příčnou plošinou a kůly, přivázaná loďka, **napůl potopená loďka** (šikmá hladina přes trup),
  lekníny, rákosí, ostrůvek s mohylou; dolů jezero mizí v zapečené mlze.
- **Uzly:** `vstup_ze_schodu` (návrat do Ozvěny), `rybar` (rybář Merrin – Makromon Aqulind, repliky po dnech),
  `vrak` (podržením přečteš text; později naleziště Archeologie), `lekniny` (setkání u vody – nejdřív se nahazuje
  jako u jezírek ve Hvozdu, pak souboj), `rakos` (setkání v rákosí), `ryby_molo` (3. rybářské místo).
- **Divocí Makromoni:** level 14–20 jako v kaňonu, druhy typu VODA a PŘÍRODA (`SpawnManager.TYPED_FLOORS`),
  vodní intro souboje a vodní aréna.
- **Živá mlha** (`LakeFxView`): cáry mlhy z hranatých art pixelů se pomalu sunou nad vodou; ráno 5–10 h a večer
  17–22 h je mlha hustší a leze i na břeh (`MistyLake.thickMist`). Občas vyskočí ryba – oblouček a kroužky.
- Zóna 2 v deníku: jezero leží pod Ozvěnou, spoj od branky ke schodům (`gen_zone2.py`, `zone2.json`).
