# 0124 – Vývojářské nástroje na mapě (kategorie, úkoly podle mapy)

**Stav:** přijato · 2026-11-29

## Kontext
Ladicí menu na mapě (podržení deníku, jen debug build) narostlo na 22 položek v systémovém `AlertDialog` – bez
pořádku a stylově mimo hru. Pro ladění příběhu (hlavně Trpitele – boha ve Stromu) chybělo splnit fázi úkolu na mapě,
kde hráč stojí, a vrátit ten úkol na začátek.

## Rozhodnutí
- Menu je dřevěný panel jako dílna (`WorkshopMenus.show`), `pokemon/debug/DevToolsMenu.kt`. Záložky nahoře (připnuté):
  **Tato mapa · Příběh · Odemčení · Předměty · Cutscény**, v nich skupiny karet s nadpisy. Přepínače (boty, výtah,
  kupón, keycard, shiny) ukazují ZAP/VYP a přepnou se na místě; resety jsou červené a chtějí druhé klepnutí.
- `pokemon/debug/DebugStory.kt` (čistá data, `DebugStoryTest`) přiřazuje mapám linky: quest (`questId`) nebo kroky
  příběhu (`steps` = příznaky v pořadí) + co smazat při resetu (`resetFlags`, `resetPrefs`). Na mapě s více linkami
  jsou všechny (např. Hory: Král Mlsák + Krystaly a legenda; Aréna: Pět Mistrů + Kapitola V).
- **Splnit fázi**: quest se načte a splní se jeho aktuální fáze (`QuestManager.debugComplete`); předtím se nastaví
  příznaky / dá předmět, které fáze chce (STORY_FLAG, FLAGS_COUNT, HAVE_ITEM), aby ji přepočet nevrátil. Linka bez
  questu nastaví další krok. Trpitel se na Kmeni rovnou probudí bez vyváženého dne a nabídne volbu konce.
- **Reset**: smaže postup questu v DB, příznaky (i synchronizované `story_*`), pomocné GamePrefs a předměty z kroků.
  Hvozd, háj, Fenn a krystaly používají své dřívější resety (vrací i dekorace). Reset Trpitele smaže volbu i dohrané
  konce (a den ulehnutí na mech), Trpitel zase spí; po Dni kvetení se vrátí i jeho sprite.
- Kapitola V vede přes Ozvěnu, Arénu a celou Věž – reset na kterékoli z těch map vrátí celou kapitolu.
- Do Předmětů přibyly Makrobally a mince z vývojářské obrazovky v nastavení (ta zůstává kvůli Makrodexu a promo kódům).

## Důsledky
Nová příběhová linka = jeden řádek v `DebugStory.linesFor`; test hlídá, že questy existují a kroky jsou
synchronizované příznaky příběhu.
