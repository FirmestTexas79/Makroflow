# 0135 – Průchod hrou jako tester: vyvážení regionu 2 a 3

## Co jsem prošel
Celou cestu levelů od regionu 1 po Střed kořenů: rozpětí divokých Makromonů (`WildLevels`), losování druhů
(`SpawnManager`, typová patra Věže a Hlubiny), bossy (`SpecialBattle`), Mistry Arény (škálují se podle hráče),
křivku XP (`PokemonLevelCalc`) a příznaky příběhu, které se synchronizují (`StoryProgress.STORY_KEYS`).

## Nálezy
1. **Flori lv 35 v Hlubině.** Patra Hlubiny jsou typová (`TYPED_FLOORS`): losuje se z *všech* druhů daného typu,
   včetně základních stádií. Flori se vyvíjí na lv 4, a přesto chodil jako jelínek na lv 35. Totéž Věž (lv 14–20).
2. **Strop hráče lv 30, Hlubina až lv 38 a Drakirra na Prahu lv 42.** Hráčův Makromon nad 30 neroste (křivka XP
   končila na 30), takže konec hry stál na Makromonech chycených v Hlubině, ne na vlastním týmu.
3. **Zeď mezi regiony:** region 2 končí na lv 20, Hlubina začínala na lv 28.
4. Příběhové brány: všechny klíče, na kterých stojí postup, jsou v `STORY_KEYS` (přežijí přeinstalaci). Mimo jsou jen
   „viděno“ příznaky (`abyss_lift_ridden`, `nasledky_videno`) – po obnově se jen znovu ukáže úvodní text, soft-lock to není.
   Drakirra na Prahu jde porazit (statistiky 45/60/45/60, týmem šesti zvládnutelné), Legenda na vrcholu je neporazitelná záměrně.

## Rozhodnutí
- **Dospívání divokých** (`WildLevels.mature`): od lv 15 se divoký Makromon, který je aspoň 5 levelů nad svým levelem
  vývoje, objeví rovnou vyvinutý (i dvakrát: Flori lv 16+ → Florindra). Jen vývoj levelem, ne výměnou. Region 1 (< 15)
  beze změny. Platí pro všechna divoká setkání včetně typových pater.
- **Strop hráče 50.** Prvních 30 levelů křivky XP je beze změny, nad 30 roste krok jen o 100 (ne o 200) – konec hry
  nemá být nekonečný grind. Mistři, Aréna, výměny i Bonbóny se řídí `MAX_LEVEL`, takže jdou s ním.
- **Hlubina o 4 levely níž:** Pozorovatelna 24–28, Tábor na svahu a Signální útes 26–30, Kořenový most a Svah
  bezejmenných 28–32, hluboké lokace 30–35. **Drakirra na Prahu lv 40** (5 nad nejhlubší divočinou).
- Hlídá `WildBalanceTest`: všechno divoké i bossové jsou do stropu, vstup do Hlubiny je 1–6 levelů nad regionem 2,
  Drakirra 3–8 nad nejhlubší divočinou, dospívání nikdy nevrátí neexistující druh a pod lv 15 nic nemění, křivka XP
  do 30 sedí na bajt.

## Pro testery
Masters chtějí tréninky za posledních 7 dní a Sept (Kalibrace) 7 dní zapsaného jídla – to je záměr (hra stojí na fitness
části). Na zkrácení slouží vývojářské akce; úvod pro testery to vysvětluje (docs/adr/0136).
