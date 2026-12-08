# 0157 – Historie: přeskupení a nový vzhled

Stav: přijato (prosinec 2026) · nahrazuje rozložení z 0020/0022 (obsah projekce a heatmapy zůstává)

## Kontext
Samuel (8. 12. 2026): „Celý HISTORIE je potřeba předělat, jako seskupení tak design tak vše a Symetrii posuň dolů.“
Původně: kalendář → „DNES“ → velká projekce váhy (často prázdná) → pět samostatných karet s čísly
(kcal, typ dne, makra, vláknina, kroky) → velká prázdná Symetrie → tip → heatmapa. Jídla dne nebyla vidět vůbec.

## Rozhodnutí – pořadí podle toho, co člověk u dne hledá
1. **Kalendář** (týden ⇄ měsíc) – pod každým dnem **tečka**: zelená = energie ±10 % a bílkoviny ≥ 90 %,
   oranžová = zapsáno mimo pásmo, červená = víc než 15 % nad cílem. Dny se počítají na pozadí.
2. **DEN** – jedna tmavá karta: datum slovy („Pondělí 30. listopadu“), typ dne, snědená energie velkým
   číslem s cílem a hodnocením („zbývá 1 065“, „v cíli ✓“, „+320 nad cíl“) a pruhem, pod tím pruhy
   bílkovin, sacharidů, tuků a vlákniny, dole kroky.
3. **CO JSI JEDL** – jídla dne po skupinách (snídaně, oběd …, stejné dělení jako Zopakovat jídlo).
4. **TRÉNINK** – jen když je zapsaný: šablona, počet sérií a cviků, objem; klepnutí = výpis.
5. **VÁHA A TREND** – projekce; bez vážení jen jedna věta místo prázdného grafu.
6. **CELÝ ROK** – heatmapa.
7. **TĚLO** – Symetrie **úplně dole**, bez dat jen jeden řádek; „jak číst“ jen u grafu.

Logika bez Androidu v `HistoryDay` (značka, popisek, hodnocení, souhrn tréninku), testy `HistoryDayTest`.
