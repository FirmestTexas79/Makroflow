# 0203 – Výdej podle hodinek jako druhý údaj v „Jak jsem to spočítal“

## Kontext (18. 12.)
Ověření v ADR 0202 ukázalo, že na Samuelových datech jsou rovnice aplikace (~3 000 kcal) a Garmin
(~2 850 kcal) blízko. Samuel chtěl hodinky vidět i v panelu, ale: „ne každý bude mít Fit hodinky, takže
by to se zobrazovalo jenom kdyby byly připojený, jinak ne.“

## Rozhodnutí
- V panelu „Jak jsem to spočítal“ je pod kartou „Tvůj výdej“ karta **Výdej podle hodinek (Garmin)**
  (u Health Connect jen „Výdej podle hodinek“) – **jen když jsou hodinky připojené** (`WearableHub.hasAny`).
  Bez hodinek panel vypadá stejně jako dřív.
- Počítá se z posledních 28 dní bez dneška (dnešek není dochozený) a **jen z dní s nasazenými hodinkami**
  (`GarminParser.isWorn`). Bez nich hodinky hlásí jen klidový výdej a průměr by klesl o stovky kcal.
- Srovnává se se stejnými dny: rovnice aplikace bez korekce (`calculateForDate(applyAdaptive = false)`).
  Text: průměr hodinek, rovnice pro ty samé dny, o kolik % víc/míň; do 10 % „Dobrá shoda“, jinak
  „Hodně se liší. Hodinky i rovnice jsou jen odhad, rozhodne vážení a zapsané jídlo.“
- Méně než 7 dní s hodinkami → „–“ a kolik dní chybí.
- **Do cíle se nepočítá**, je jen pro srovnání (stejně jako dosavadní `WearableCompare`, který jen loguje).
  Případné míchání hodinek do výdeje by bylo samostatné rozhodnutí.
- Čistá logika `energy/WatchReference.kt`, testy `WatchReferenceTest`. Karta se doplní až po načtení,
  aby hlavní rozpad nečekal na přepočet 28 dní.

## Oprava 0202 – „Udržování −1 kcal“
V emulátoru se u udržování ukázalo −1 kcal: složky výdeje se zaokrouhlovaly každá zvlášť, jejich součet
vyšel o 1 kcal výš než zaokrouhlený výdej a rozdíl spadl do řádku cíle. Teď se složky zaokrouhlují
metodou největších zbytků (`CalorieExplain.roundToSum`), takže jejich součet je přesně zaokrouhlený výdej,
korekce je dorovnání na zaokrouhlený celkový výdej a řádek cíle je rozdíl zaokrouhlených čísel. Test
projde udržování pro stovky kombinací váhy a výšky, s korekcí i bez.
