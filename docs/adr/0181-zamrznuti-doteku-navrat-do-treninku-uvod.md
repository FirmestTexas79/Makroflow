# 0181 – Zamrznutí doteků na mapě, návrat z Makrosvěta do tréninku, sprity v úvodu

## Kontext (hlášení 13. 12.)
1. Při vaření v Makrosvětě občas (dnes 3×) přestalo reagovat úplně všechno – menu, posouvání, ✕ i HUD.
   Pomohlo jen zabít aplikaci. Log z telefonu už byl přepsaný, příčinu jde určit jen z kódu.
2. „Konec pauzy · Zpět ▸“ v Makrosvětě vrátil hráče na Dashboard místo do rozdělaného tréninku.
3. Úvod pro testery, str. 4/6: tři Makromoni přes sebe, každý přes třetinu šířky.

## Rozhodnutí
1. `MakromonMapActivity.dispatchTouchEvent` během přechodu spolkne každý dotek (`transitionRunning`). Příznak se
   vracel jen na konci animace (`withEndAction`), který se při zrušené animaci nezavolá → zámek navždy.
   - Zámek si pamatuje čas; `TransitionLock.stale` ho po 12 s (nejdelší obřad ~5 s) při dalším doteku uvolní,
     uklidí zbytky překryvů přechodu a zapíše do logu `MapTouch`, jak dlouho držel.
   - Přechod do/z jeskyně končí přes listener `onAnimationEnd` (volá se i po zrušení), ne přes `withEndAction`.
2. `MainActivity.openMakromonBattle` si zapamatuje argumenty otevřeného `WorkoutSessionSheet` (i z vnořeného
   FragmentManageru Plánu, uloží se i do `onSaveInstanceState`); po návratu z Makrosvěta ho otevře znovu,
   pokud mezitím zmizel.
3. Sprity v úvodu jsou 640 px: měřítko „aspoň 1×“ je nechávalo v plné velikosti. Velké se teď zmenší (s vyhlazením),
   malé dál celým násobkem.
