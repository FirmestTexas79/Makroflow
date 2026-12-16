# 0195 – Domov: pokoj s trofejemi za osobní rekordy

## Kontext (16. 12.)
Samuel chtěl propojit posilovnu s Makrosvětem víc než jen XP: rekord v tréninkovém deníku má být ve hře vidět.
Vybral variantu a): nový interiér Domova ve Městě s policí na trofeje za skutečné rekordy („Bench 80 kg, 12. 12.“),
oslavou a odměnou pro parťáka. Kapsa se má otevírat z truhly v pokoji.
Do teď uzel `domov` ve Městě rovnou otevíral Kapsu (`InventoryFragment`), žádný pokoj neexistoval.

## Rozhodnutí
### Pokoj
- Nová lokace `BiomeType.HOME`, interiér 176 × 352 jako hostinec a kovárna. Art je z vlastního generátoru
  `tools/mapgen/gen_home.py` (+ díly `tools/mapgen/home/home_parts.py`), pohled 3/4, světlo zleva shora.
- Zadní zeď: šalvějová tapeta, obklad, okno se záclonami, obrázek hor. Uprostřed nástěnná police na šest trofejí.
- Nábytek: postel s prošívanou dekou, noční stolek s lampičkou a truhla (Kapsa). Kulatý koberec, na kterém stojí
  parťák. Stojan s jednoručkami, lavice s osou, psací stůl s tréninkovým deníkem, skříň a květiny.
- Uzly, sloty police a pozice parťáka jsou v `gen_home.py` i `cave/Home.kt` (zdroj pravdy na obou místech).
  Mapa chůze je `assets/walk/home.txt`.
- Vstup do Domova i odchod jsou **zdarma** (bez energie): je to vlastní dům a dřív tu byla Kapsa bez poplatku.
  Volá se `enterBiomeAtNode` místo `walkInto`.
- Klepnutí v pokoji:
  - **police** otevře přehled všech trofejí;
  - **truhla** otevře Kapsu;
  - **parťák** poskočí a řekne hlášku podle počtu trofejí.
- Okno, postel, jednoručky, stůl a lavice se prohlíží podržením (texty v `Home.TEXTS`).
- Hudba je stejná jako ve Městě. Šipka východu vede „Město“ dolů.

### Trofeje (`pokemon/home/Trophies.kt`, čistý Kotlin s testy)
- **Rekord** má stejnou definici jako toast po zápisu série a „Nové rekordy“ v souhrnu tréninku (ADR 0140):
  - počítá se nejlepší série dne podle odhadu 1RM (`Progression.bestRecord`);
  - musí překonat maximum ze všech předchozích dnů o víc než 1 %;
  - první zápis cviku rekord není, rozehřívací série a vlastní váha se nepočítají;
  - jeden cvik může mít nejvýš jeden rekord za den.
- **Trofej** patří jednomu cviku. Ukazuje poslední rekord: sérii („80 kg × 5“), datum a odhad 1RM.
  Kov podle počtu překonání: 1–2× bronz, 3–5× stříbro, 6× a víc zlato.
- **Na polici** stojí šest nejčerstvějších trofejí. Přehled po klepnutí na polici ukáže všechny: cvik, sérii,
  datum, 1RM proti předchozímu rekordu, kov a počet rekordů.
- **Oslava** proběhne při příchodu domů, pokud jsou rekordy, které se ještě neslavily (GamePrefs
  `home_trophies_seen`, klíče „cvik@den“) a nejsou starší než 14 dní. Co se při ní stane:
  - zazní fanfára výhry;
  - nové trofeje poskočí a zazáří;
  - parťák (Makromon z lišty) vyskočí radostí;
  - panel „Nový rekord!“ vypíše rekordy.
- Starší rekordy se při první návštěvě jen postaví na polici – zpětně XP nesypou.
- **Odměna parťákovi:** 15 XP za rekord, najednou nejvýš 3 rekordy (45 XP). Pro srovnání: denní cíle dávají 2–10 XP,
  rekord je vzácnější. XP se připíše stejně jako za souboj: GameToast, level, nový útok, cloud.
- Toast po zápisu rekordu v deníku nově dodá: „V Makrosvětě na tebe doma čeká trofej.“
- Trofeje jsou překryvy `home_trophy_bronze/silver/gold.png` (12 × 17), aplikace je staví na sloty police.

### Ladění
`adb … --es debug_biome HOME --es debug_home reset|shelf|seed`
- `reset` zapomene oslavené rekordy, takže se oslava zopakuje.
- `shelf` otevře přehled trofejí.
- `seed` (jen emulátor) vloží ukázkové série s rekordy (bench, dřep, mrtvý tah) a dá první chyceného Makromona na lištu.

## Důsledky
- Kapsa na mapě je o krok dál (dveře → truhla). Z hlavní navigace aplikace se otevírá jako dřív.
- Úvodní quest „mrkni domů“ se počítá při klepnutí na dveře jako dřív, teď vede do pokoje.
- Rekordy se počítají z celého deníku při každém příchodu domů (`getAllSync`) – na tisíce sérií to stačí.
