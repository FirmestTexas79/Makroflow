# 0204 – Graf síly u cviku v tréninku (B2)

## Kontext (18. 12.)
Bod B2 ze Samuelova plánu. U cviku v tréninku je odhad 1RM jen textem („1RM ≈ 82,5 kg (±4) · +1,2 % týdně“),
detail trofeje v Domově ukazuje jen poslední rekord. Vývoj síly v čase nebylo nikde vidět. Samuel vybral:
graf **v tréninku, klepnutím na cvik**, a **odhad 1RM v čase** (ne schody rekordů, ne v Domově).

## Rozhodnutí
- Řádek „1RM ≈ … · graf ▾“ v kartě cviku rozbalí pod hlavičkou graf (▴ ho zase sbalí). Klepnutí na název
  cviku dál otevírá detail cviku. Rozbalení drží i po zápisu série (karty se kreslí znovu).
- Graf za posledních **12 týdnů** (nebo od prvního tréninku v nich): **bod** = nejlepší série tréninku
  (stejné pozorování jako v modelu, `StrengthModel.observations`, bez rozcvičky), **čára** = odhad 1RM den
  po dni, **pásmo** = 95% nejistota. Odhad v každém dni je jen z tréninků do toho dne – ukazuje, co model
  věděl tehdy, zpětně nic nevyhlazuje. Starší tréninky odhad zpřesňují, ale body jsou jen z okna.
- Mřížka v kg s hezkým krokem (1 / 2,5 / 5 / 10 / 20 / 25 / 50), dole datum začátku a „dnes“.
- Pod grafem věta „Za 12 týdnů: 1RM 80 → 87,5 kg (+9 %), 11 tréninků“ a vysvětlivka bod / čára / pásmo.
- Méně než 2 tréninky v okně → místo grafu „Graf ukážu od 2 tréninků za posledních 12 týdnů.“
  Cviky bez odhadu 1RM (vlastní váha) graf nemají.
- Logika `training/log/StrengthChart.kt` (testy `StrengthChartTest`), kreslení `StrengthChartView`.
  Bez nových závislostí.
- Ladění: `adb shell am start -n cz.uhk.macroflow/.common.MainActivity --es debug_screen session`.
