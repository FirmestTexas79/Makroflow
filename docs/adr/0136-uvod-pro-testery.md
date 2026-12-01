# 0136 – Úvod pro testery

## Kontext
Testeři z Google Play dostanou appku bez vysvětlení: neví, že funkční část pohání hru, co mají zkoušet a kam psát.

## Rozhodnutí
- Při prvním spuštění `MainActivity` (po přihlášení) se přes celou obrazovku ukáže **úvod v šesti stránkách**
  (`TesterIntro`, obsah v čistém `TesterIntroPages`): Vítej · Zapisuj den · Trénuj podle plánu · Makrosvět ·
  Co testovat · Jak dát vědět.
- Nahoře **pixelová scénka** (`IntroSceneView`): obloha v pruzích s ditherem, mráčky (v noci hvězdy), dvě vrstvy kopců,
  tráva se stébly, stoupající jiskry a 1–3 Makromoni zvětšení celým násobkem (ostré pixely), kteří se pohupují, mají stín
  a při změně stránky postupně vyskočí. Každá stránka má vlastní barvy (Makrosvět je noční).
- Dole tečky, „Přeskočit“ a „Dál“ / „Jdu na to“; listovat jde i tahem prstu. Poslední stránka má odkaz
  „Napsat zpětnou vazbu“ (stejný e-mail s verzí a telefonem jako v Nastavení).
- Úvod se ukáže jednou pro každou `TesterIntroPages.VERSION` (zvýšit, když se obsah podstatně změní) a kdykoli
  jde otevřít v Nastavení → O aplikaci → „Úvod pro testery“. Debug: `--ez debug_tester_intro true`.

## Důsledky
- `TesterIntroTest` hlídá délky textů, počet bodů a že všechny sprity existují.
