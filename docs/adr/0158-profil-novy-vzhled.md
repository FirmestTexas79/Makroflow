# 0158 – Profil: nový vzhled a ukládání hned

Stav: přijato (prosinec 2026) · navazuje na 0075

## Kontext
Samuel (8. 12. 2026): „Předěláme Můj profil, aby to taky bylo design. Takhle je to nevýrazné a meh.“
Všechno béžové a stejné, v kartě Tělo se míchala pole s odkazy (report, obvody), míry byly dvakrát
(v souhrnu i v polích) a dole plovoucí „Uložit“ přes obsah.

## Rozhodnutí
- **Souhrnná karta** zůstává (jméno, míry, cíl, denní příjem a rozpad maker). Míry jsou v ní jen jednou
  a **klepnutím se upravují** v panelu „Tělo“ (pohlaví, váha, výška, věk; kontrola rozsahů).
- **Tvůj cíl**: tři barevné dlaždice s ikonou (hubnutí = tmavě oranžová, udržení = zelená, nabírání =
  oranžová); vybraná je vyplněná. Pod nimi **vysvětlení v číslech** z `MacroPlanner` („+0,25 % váhy týdně,
  asi 214 kcal nad výdejem“).
- **Aktivita**: životní styl v kartě s ikonami (vybraný = zelená ikona + fajfka), krokový cíl v samostatné kartě.
- **Přehledy** (Týdenní report, Co se aplikace naučila, Moje obvody) a **Účet** jako seznamy s barevnými
  ikonami – stejný vzor jako nabídka Přidat (0156).
- **Ukládá se hned** po změně cíle, stylu, kroků nebo těla; souhrn se hned přepočítá. Plovoucí „Uložit“ zmizelo.
- Texty bez Androidu v `ProfileText`, testy `ProfileTextTest`.
