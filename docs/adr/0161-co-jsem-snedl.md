# 0161 – „Co jsem snědl“ znovu a pořádně

Stav: přijato (prosinec 2026) · nahrazuje bod 2 z 0160

## Kontext
Samuel (8. 12. 2026): „Co jsem snědl stojí za hovno, předělej na design a nejde to scrollovat.“
Panel neměl žádný posuvný kontejner (seznam byl přímo v LinearLayoutu), takže s víc položkami
spodek nešel vidět. Položky byly ploché karty se šedým textem a mazalo se jen tahem doleva
(který navíc bral dotyk celé kartě).

## Rozhodnutí
- Panel na 90 % výšky, obsah v `NestedScrollView` – **posouvá se**.
- Nahoře **tmavá karta dne** jako v Historii: snědená energie velkým číslem, cíl, hodnocení
  („zbývá 1 116“), pruh; pod tím bílkoviny, sacharidy, tuky a vláknina s pruhy.
- **Detail z etikety** ve stejném stylu karet (překročený limit červeně).
- **Jídla po skupinách** (snídaně, oběd …, nejnovější nahoře): nadpis se součtem kcal a bílkovin,
  pod ním karta s položkami – dlaždice s časem, název, gramy a makra, kcal a **koš**.
- Smazání je hned, se **„Zpět“** (záznam se vloží zpátky se stejným časem). Tah doleva zmizel.
- Data se sledují živě – smazání i vrácení hned přepočítá souhrn.
