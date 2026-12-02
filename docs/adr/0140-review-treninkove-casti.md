# 0140 – Review tréninkové části (prosinec 2026)

Prošel jsem kód celé tréninkové části (`training/*`: plán, výběr tréninku, trénink podle šablony, zápis série,
souhrn, šablony, Atlas, rychlý zápis, pauzy, VBT tracker) a proklikal ji na emulátoru na čisté instalaci.
Kód je v dobrém stavu: logika je v čistém Kotlinu s testy, bez TODO, zdroje se uvolňují. Nálezy a co s nimi:

## Opravené chyby
1. **Tři různé „rekordy“.** Toast po zápisu série počítal 1RM modelem síly (Epley + RIR + tempo), „Rekord (1RM)“
   v Atlasu holým Epleyem a výpis tréninku zase holým Epleyem s prahem 1 % – stejná série mohla být rekord v jednom
   a ne v druhém, a v Atlasu ukazoval o ~6 % nižší 1RM než toast. Teď jedna definice v `Progression`
   (`recordEstimate`, `bestRecord`, `isRecord`): model síly, rozehřívací série se nepočítají, nový rekord = o víc
   než 1 % nad dosavadním. Rozehřívací série už nehlásí „nový rekord“.
2. **Volný den s časem z dřívějška.** Když se den v plánu přepnul na volno, zůstal mu uložený čas tréninku a jídelní
   kontext (Dashboard, výběr jídla) pak na volný den radil „PRE trénink za 30 min“. `getTrainingTimeForToday`
   teď u volného dne čas nevrací (notifikace to už hlídaly samy).
3. **Okno po tréninku podle skutečnosti.** Běžící rychlý trénink = „probíhá“, hotový = okno po tréninku od skutečného
   konce, ne od plánovaného startu + 75 min.
4. **Trénink z Plánu se nezapsal do Makrosvěta.** „Dokončit trénink“ bez rychlého zápisu „Jdu na trénink“ jen ukončil
   pauzu – `WORKOUT_DONE` nevznikl, takže chyběl bonus k útoku a chytání (TrainingBonus), Mistři a týdenní report ho
   neviděli. Teď se zapíše (`QuickWorkout.recordTemplateWorkout`), nejvýš jednou za den.
5. **Délka tréninku „–“.** Bez rychlého zápisu se délka brala od první do poslední série (při jednom cviku 0 min).
   Právě dokončený trénink teď končí „teď“.
6. **Vlastní váha ve výpisu jako „0 × 12“** a jako „nejtěžší série 0 kg“. Teď „12 ×“, rozehřívací a dojížděcí série
   mají zkratku druhu a nejtěžší série je jen ze sérií s vahou.
7. **Odlehčení na 0 kg** u lehkých jednoruček (2 kg − 10 % → 0). Teď se pak váha jen drží.
8. **Prázdná šablona** se po uložení tiše vracela na výchozí cviky – Uložit je teď bez cviků neaktivní.
9. **Úvod pro testery se neukázal** při prvním spuštění (souběh s oprávněními) – ukazuje se z `onResume`.

## Učesání
- Česká množná čísla (1 cvik · 2 cviky · 5 cviků, 1 série · 2 série · 5 sérií) v Plánu, výběru tréninku, tréninku i výpisu.
- „Peck deck“ → „Pec deck“; „0.0g TUKU SPÁLENO“ → „0,0 g“.
- Poznámka pod tréninkem popisovala starý návrh váhy z modelu síly – teď progresivní přetížení (0105).
- U cviku zapsaného poprvé dnes už nesvítí „zatím bez zápisu“, ale „první zápis dnes, odhad 1RM od příště“.
- Text volného dne zná Celé tělo; komentáře a dokumentace PUSH/PULL/LEGS doplněné o FULL; mrtvý kód
  `getMealContextLabel` (navíc s chybou „2h 30minmin zpět“) odstraněn.

## Doporučení (neměnil jsem)
- **Šablony B jsou ve výchozím stavu stejné jako A** (PUSH, PULL, LEGS). Testerům se pak střídá „A/B“, které se neliší.
  Navrhuji pro B jiné cviky na stejné partie – ale tvoje uložené šablony by to u B změnilo, kdybys je nikdy neuložil,
  proto čekám na tvoje rozhodnutí.
- **Stroj „obě strany“ zapisuje váhu na jednu stranu** (0028) – 1RM i „kg celkem“ jsou pak poloviční proti skutečné zátěži.
  Je to konzistentní, ale stojí za zvážení zapisovat celek.
- **Hlavní vlákno:** Plán a trénink načítají celou historii sérií při každém překreslení (`dao.all()`); s roky dat
  to může zpomalit. Zatím bez problému.

## Ověření
869 jednotkových testů (nové: rekordy, odlehčení lehkých vah), na emulátoru prošlé: Plán → Vybrat trénink → PUSH A →
zápis dvou sérií (náčiní, pauza, bublina) → Dokončit → výpis; editor šablony, Jdu na trénink, Atlas svalů.
