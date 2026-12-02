# 0139 – Dluhy (prosinec 2026): pauzy cviků v cloudu, „viděno“ příznaky, statistiky duchů

## Vlastní pauzy cviků v cloudu
Vlastní pauza cviku z Atlasu (0134) žila jen v SharedPreferences. Teď je v `users/{uid}/data/rest_times`
(`{"seconds": {id cviku: s}}`):
- každá změna nahraje **celý seznam** (`set`, ne merge), takže se v cloudu projeví i „Vrátit doporučenou“;
- hromadný upload jen s neprázdným seznamem – čerstvá instalace nesmaže cloud dřív, než se stáhne;
- stažení po přihlášení lokální pauzy nahradí; když v cloudu dokument není, lokální zůstanou.
Kolekce `data` už v `USER_COLLECTIONS` je, smazání účtu ji pokryje.

## „Viděno“ příznaky
`abyss_lift_ridden` (první jízda výtahem) a `nasledky_videno` (texty po konci) se nesynchronizovaly – po obnově se
úvodní texty ukázaly znovu. Jsou v `STORY_KEYS`. Vývojářské resety je teď mažou jako příznak (i z cloudu), ne jen z prefs.

## Statistiky duchů (dluh z 0084)
Prověřeno: „malá stupnice“ už vyřešilo 0087 (součty 170/240/320 jako ostatní linie, hlídá `StatsBalanceTest`).
Duchové a Serpfin mají dál hodně HP a málo útoku/obrany – to je **záměrný tvar** z 0087 (poměry zachované)
a na něm je simulací naladěný Soulord (lv 13) i Aquavulp. Přerozdělovat bez nové simulace by rozbilo křivku bossů,
proto beze změny.
