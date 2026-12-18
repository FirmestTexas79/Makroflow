# 0206 – XP za všech šest denních cílů

## Kontext (18. 12.)
Při testu ADR 0205 se ukázalo, že z šesti denních cílů za XP (`XpRewards` / `PokemonXpEngine.XpGoal`) se uděloval jen
ranní check-in. `checkAndAwardDailyGoals` (check-in a 3 jídla) nikdo nevolal a makra, voda, trénink a kroky neměly
volání vůbec. Samuel: „Ano i na další“ – odměňovat všechny.

## Rozhodnutí
- Přehled dne (`DashboardFragment.refreshAllData`) při každém obnovení zkontroluje cíle a udělí XP za nově splněné,
  každý jednou za den, stejné klíče jako dřív (`PokemonXpPrefs`, „water_2026-12-18“) – nic se neudělí dvakrát.
  Nově splněné cíle přijdou jako jedna karta „+12 XP – Makromon – vodní cíl, denní kroky“.
- Kdy je cíl splněný (`pokemon/DailyGoals.kt`, testy `DailyGoalsTest`), XP beze změny z `XpRewards`:
  - **splněná makra** (10 XP): bílkoviny, sacharidy i tuky aspoň 90 % cíle a kalorie 90–110 % – přejídání se neodměňuje,
  - **ranní check-in** (8 XP): uložený rituál,
  - **vodní cíl** (6 XP): vypito aspoň tolik, kolik je cíl dne,
  - **trénink** (4 XP): odcvičený silový trénink nebo aspoň 20 min kardia (stejně jako bonus nájezdu),
  - **zalogovaná jídla** (5 XP): aspoň 3 zápisy jídla,
  - **denní kroky** (6 XP): aspoň cíl kroků z profilu (výchozí 6 000).
- Dál platí: jen s Makromonem na liště. XP se přičte i do „Dnes získáno“ (ADR 0205); karta Další dnešní odměny
  znovu ukazuje všech šest cílů.
