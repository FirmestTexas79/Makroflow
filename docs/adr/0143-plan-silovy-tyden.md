# 0143 – Plán: silový týden pod sebou a list „Co budeš cvičit?“

Stav: přijato · prosinec 2026 · nahrazuje část 0024 (výběr dne v Plánu, režim Power)

## Kontext

„V posilovací části, tam kde rozklikáme den a vybíráme, co cvičíme, bych to celé předělal.“ Výběr dne byl až
pod Taškou a Týdnem na těle: pásek sedmi malých dlaždic, pod ním karta jednoho dne s tlačítky Celé tělo / Push /
Pull / Nohy a nad tím pět dlaždic s počty. Týden nebyl vidět najednou a volba typu neříkala, co se procvičí.

## Rozhodnutí

Režim **Power** (Kardio zůstává po staru):
- Hned pod Dnešním tréninkem je **Tvůj týden** (`PowerWeekView`): rozsah týdne, souhrn („3 tréninky · 4 dny volna“),
  barevné počty typů a **sedm řádků pod sebou** – den a datum (dnešek tmavý štítek a „DNES“), barevný proužek,
  typ a hlavní partie, čas tréninku, „✓ Odcvičeno · N sérií“ podle zapsaných sérií v tom dni, malá postava
  s rozsvícenými partiemi. Volno je nízký řádek s „+“, prošlý nenaplněný den je přitlumený.
- Klepnutí na řádek otevře list **Co budeš cvičit?** (`DayPlanSheet`): velké dlaždice Push / Pull / Nohy / Celé tělo
  s postavou a partiemi, Volno přes celou šířku, pod tím čas tréninku (bez času nepřijde připomínka). Volba
  se ukládá hned do TrainingPrefs (`type_<Den>`, čas přes TrainingTimeManager), přepočítá souhrn, Týden na těle,
  Dnešní trénink, notifikaci a připomínky.
- Pět dlaždic s počty, pásek dnů a karta dne se v Power skrývají (Kardio je dál používá).
- Barvy typů sjednocené v `PowerWeek.TYPES` (Push olivová, Pull okrová, Nohy rezavá, Celé tělo hnědá).

## Důsledky
- Data se nemění – stejné klíče v TrainingPrefs, takže plán, notifikace i Makrosvět fungují dál.
- Testy: PowerWeekTest (týden od pondělí, rozsah, souhrn s českými tvary, počty, partie).
