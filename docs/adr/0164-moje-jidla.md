# 0164 – Moje jídla

## Kontext
Samuel si skládá vlastní jídla (shake, bowl) a další den chce totéž s jinými vahami surovin („něčeho víc,
něčeho míň“). „Zopakovat jídlo“ sice umí suroviny upravit (0156), ale jen u posledních 7 dní a jídlo se
hledá mezi vším snědeným. Starší složená jídla (před v46) suroviny uložené nemají.

## Rozhodnutí
- Ve Snackách karta **Moje jídla** 🍲 hned za Oblíbenými – jen když existuje složené jídlo se surovinami.
- Otevře panel Zopakovat jídlo v režimu jen Moje jídla (`MealRepeatSheet(mineOnly = true)`): každé složené jídlo
  jednou (podle názvu bez diakritiky), v poslední podobě, se surovinami a gramy, „naposledy včera · 3×“.
- Klepnutí = editor surovin a vah (`RepeatEditSheet`), zápis na dnešek, Snackbar se Zpět; záložka uloží šablonu.
- Zdroj: `consumed_snacks` s vyplněnými `parts` (`ConsumedSnackDao.composedMeals`, `MealRepeat.myMeals`).
  Jídla bez surovin (zapsaná před v46) tam nejsou – stačí je jednou složit znovu.
