# 0205 – Další dnešní odměny v deníku a zpráva o minulém dni (D1)

## Kontext (18. 12.)
Od ekonomiky v ADR 0200 má většina zdrojů odměn v Makrosvětě denní limit (mince za 5 hodnocených výher a 3 výhry
nad duchy, sparing s Gudwinem 3×, nájezd 2 pokusy + 1 za trénink, XP za šest denních cílů), ale hráč je nikde
neviděl dopředu – na strop narazil až po výhře („DNES UŽ MÁŠ (5/5)“). Kolik za den získal, se nikde nesčítalo.
Samuel schválil plán a k otázkám: řádky **otevírají danou věc přímo**, a **ano** zprávě při prvním otevření Makrosvěta v novém dni.

## Rozhodnutí
- Na stránce **Denní** v deníku (pod denními úkoly, které tam už jsou) je pergamenová karta **Další dnešní odměny**:
  - Hodnocené souboje – mince 3 / 5, kolik výher ještě platí,
  - Duchové v aréně – 1 / 3,
  - Sparing s Gudwinem – 0 / 3,
  - Nájezd party – použité pokusy / 2 (3 v den tréninku); bez party „jde jen s partou“,
  - XP za denní cíle – splněno / celkem a které chybí (viz zjištění níže: zatím jen check-in).
  Vyčerpaný řádek zešedne a má ✓; bez Makromona jsou souboje zamčené. Dole „Dnes získáno: 145 mincí a 38 XP“.
  Denní úkoly v kartě nejsou – jsou hned nad ní. Odpočet nahoře: „Nové úkoly a limity za …“.
- **Klepnutí** (Samuelova volba): souboje a duchové → Aréna, nájezd → Raid (s partou) nebo Parta, sparing →
  zavře deník a otevře Gudwinovu nabídku, denní cíle → zpět do aplikace (cíle se plní tam). Zpět z arény a nájezdu
  vrací do deníku.
- **Součet dne** (`DailyTally` + `DailyTallyStore`, „2026-12-18|145|38“): připočítává se všude, kde se mince nebo XP
  vydělávají – aréna a hodnocené, divocí Makromoni, prodej Saře, truhly party, denní úkoly, úspěchy, XP ze soubojů,
  za první spuštění dne, za denní cíle a za rekordy. Ne ladicí tlačítka a promo kódy. Utrácení se neodečítá.
- **Zpráva o minulém dni**: při prvním otevření Makrosvěta v novém dni „Včera: 120 mincí a 30 XP. Denní limity
  jsou zase na začátku.“ (nebo „Minule (15. 12.): …“, když hráč den vynechal). Jen jednou za den, prázdný den ji nepřepíše.
- **Limity ani odměny se nemění** – karta jen čte existující počítadla (`Ranked.paidWinsLeft`, nové `Arena.ghostPaidToday`,
  `Sparring.leftToday`, `RaidLocal`, nové `PokemonXpEngine.doneToday`). Logika `daily/DailyRewards.kt`, testy `DailyRewardsTest`.
  Ikony existující (`TreeArt`), nic nového kreslené.

## Zjištění při testu na telefonu
- Z šesti `XpGoal` se XP dnes uděluje **jen za ranní check-in** (`DashboardFragment` → `tryAwardGoalXp(CHECK_IN)`).
  `checkAndAwardDailyGoals` (check-in a 3 jídla) se nikde nevolá a makra, voda, trénink a kroky nemají žádné volání.
  Karta proto ukazuje jen check-in (1 cíl) – neukazuje cíle, které nejde splnit. Jestli ostatní cíle začít odměňovat,
  je rozhodnutí o vyvážení pro Samuela (nové ADR).
- Zpět z arény / nájezdu otevřených z karty vrací deník na stránku Denní (dřív by se otevřel na Postavě).
