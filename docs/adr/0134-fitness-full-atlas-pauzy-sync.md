# 0134 – FULL šablona, Atlas → trénink, vlastní pauza cviku, game_events v cloudu

## Kontext
Z ADR 0024 a 0065 zbyly čtyři dluhy: Plán zná den „full“, ale šablona pro něj nebyla; z Atlasu (detail cviku)
nešlo cvik dát do tréninku; délka pauzy šla nastavit jen globálně („později per cvik“); a `game_events`
(most mezi funkční částí a Makrosvětem) žily jen v telefonu – po přeinstalaci se questy a ocenění za tréninky
počítaly od nuly.

## Rozhodnutí
- **FULL:** `WorkoutTemplates.Kind.FULL` (planType „full“) se šablonami A a B. A = leg press, chest press, stahování,
  RDL, tlaky na ramena, veslování, crunch na kladce; B = jiné cviky na stejné partie (bulharský dřep, šikmé jednoručky,
  široké veslování, hip thrust, upažování, úzké stahování, Pallof). Výběr tréninku, Plán a rychlý zápis ho nabízejí samy
  (iterují přes `Kind.entries`). Rychlý zápis navrhne FULL jen tehdy, když výběr partií míchá horní a dolní polovinu
  těla a do žádného dílčího dne se nevejde.
- **Atlas → trénink:** v detailu cviku je karta „V mém tréninku“ s čipy všech osmi šablon (PUSH A … FULL B).
  ✓ = cvik v šabloně je, ★ = kam se podle hlavních partií nejvíc hodí (`WorkoutTemplates.bestKind`; celé tělo jen,
  když nesedí žádný dílčí den). Klepnutí přidá cvik na konec šablony, další klepnutí ho odebere; ukládá se přes
  `WorkoutRepository.saveTemplate`, takže i do cloudu.
- **Vlastní pauza cviku:** ve stejné kartě −15 s / +15 s (30 s – 10 min) a „Vrátit doporučenou“. Pořadí
  (`RestTimes.resolve`): vlastní pauza cviku > pevná pauza z Nastavení > doporučená podle cviku (0069). Řídí se jí
  lišta pauzy v okně sérií i odpočet v Makrosvětu (obojí volá `AppSettings.restSecondsFor`). Podtitul detailu ukazuje
  platnou pauzu.
- **game_events → Firestore:** `users/{uid}/game_events/{timestamp}_{type}` (typ, čas, den, payload). Zápis
  `GameEvents.record` nahrává hned, hromadný upload je v `syncLocalDataToCloud`. Stažení události **slučuje**
  (`GameEvents.missing` – podle času a typu, nic lokálního nemaže, protože mohly vzniknout offline). Kolekce je
  v `USER_COLLECTIONS`, takže ji maže i smazání účtu. Pravidla Firestore pokrývá `users/{userId}/{document=**}`.

## Důsledky
- Vlastní pauzy jsou zatím jen v telefonu (SharedPreferences), stejně jako ostatní nastavení.
- Pokryto `FitnessPlanTest` (+ upravené `QuickWorkoutTest`, `StrengthModelTest`).
