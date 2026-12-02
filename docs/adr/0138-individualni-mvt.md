# 0138 – Individuální minimální rychlost (MVT) z pokusů o maximum

## Kontext
ADR 0006 odhaduje maximum (e1RM) z profilu zátěž–rychlost jako zátěž, při které přímka klesne na **populační** MVT
cviku (dřep 0,30 · bench 0,17 · tlaky 0,19 · MT 0,15 m/s). MVT se ale mezi lidmi liší o ±0,03–0,05 m/s a o tolik se
posune celý odhad – u dřepu se sklonem −0,006 m/s/kg je to ±5–8 kg. ADR 0006 to nechalo „na později“.

## Rozhodnutí
- **Pokus o maximum** = série s jediným opakováním, zátěží aspoň 90 % nejtěžší zátěže cviku za posledního půl roku,
  kvalitou sledování ≥ 0,6 a rychlostí nejvýš o 0,12 m/s nad populační MVT (rychlá „jednička“ na rozcvičení
  maximum není). Rychlost se bere z nejrychlejšího (= jediného) repu.
- **Osobní MVT** (`MvtCalibration.resolve`): medián posledních 3 pokusů, omezený na populační ± 0,08 m/s (chyba kamery
  nesmí odhad rozbít). Jediný pokus se s populační hodnotou průměruje napůl, od dvou pokusů platí celý.
- Profil (`LoadVelocity.fit/strictFit`) bere `PersonalMvt`; výchozí je populační, takže bez pokusů se nic nemění.
  `LoadVelocityProfile` nese `mvt` a `personalMvt`.
- Kde se projeví: odhad maxima a doporučená zátěž v trackeru (osobní MVT z půl roku sérií cviku), PDF report
  (řádek „osobní rychlost maxima … z pokusů o maximum“), odhad RIR 0 při zápisu série do deníku (`CameraToDiary`).
  Rada po sérii to řekne: „Rychlost maxima 0,24 m/s je tvoje – z pokusů o maximum (běžně 0,30 m/s).“

## Důsledky
- Bez změny schématu DB – stačí `barbell_sets.repCount`, `loadKg`, `bestMcv`, `quality`.
- Testy v `LoadVelocityTest` (výběr pokusů, poloviční váha jednoho pokusu, omezení odchylky, posun e1RM).

## Zdroje
- Jidovtseff et al. (2011), *Using the load-velocity relationship for 1RM prediction*, JSCR.
- Weakley et al. (2021), *Velocity-based training: from theory to application*, SCJ (individuální MVT, ±0,03–0,05 m/s).
