# 0193 – Krátká videa do sítí

## Kontext (Samuel, 15. 12.)
Účet potřebuje pravidelný obsah, který ukazuje skutečnou aplikaci, a každé video má vést k přihlášce testera.

## Rozhodnutí
- `tools/trailer/shorts.py <id> <záznam> <out>`: video 1080 × 1920 na 10–13 s. Pozadí je rozmazaná mapa hry,
  nahoře štítek a nadpis, uprostřed telefon se záznamem z emulátoru, u telefonu vyjíždějí 2–3 popisky, dole
  „HLEDÁM TESTERY / odkaz v profilu“. Hudba je ze hry (`res/raw/music_*.ogg`).
- Videa: `food` (zápis kuřete), `forge` (Výheň), `battle` (nový souboj z ADR 0190), `dex` (odhalení Makromonů
  generované přímo ze spritů: Spirra, Mydrus, Aquavulp, Mechirra, Nutt; startovní trojici záměrně vynecháváme).
- Záznamy: `adb shell screenrecord --size 720x1606`, uložené na PC v `build/shots` (food, forge, rec4n). Záznam se
  stahuje až po uplynutí `--time-limit`, jinak se nedá přehrát (chybí moov atom).
- Plán v Metricoolu (navazuje na denní sérii jiného chatu do 20. 12.): 10:00 Reel na Instagram + TikTok + YouTube
  Shorts, 18:00 tentýž klip jako Instagram Story. 21. 12. souboj, 23. 12. jídlo, 27. 12. Výheň, 29. 12. Makrodex.
  Soubory leží na Google Disku ve složce Makro.
