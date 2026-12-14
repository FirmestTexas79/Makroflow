# 0189 – Louka a Město kreslené vlastním generátorem (pryč s vloženými obrázky)

## Kontext (Samuel, 14. 12.)
Louka (`meadow.png`) byla jediná venkovní mapa vložená jako hotový obrázek z generátoru obrázků – i s jeho
vodoznakem (hvězdička vpravo dole). Ve storce na Instagramu s trailerem to celé aplikaci dalo nálepku „AI“,
přestože zbytek světa kreslí naše skripty v `tools/mapgen`. Město (`poketown.webp`) taky není z našich
generátorů a připomíná známou hru.

## Rozhodnutí
- **Louka:** nový `tools/mapgen/gen_meadow.py` ve stylu Popelavé pláně, Ozvěny a hostince: dlaždice trávy
  16 × 16 (`ashplain/tiles.py`), hliněné cesty, rybník s lávkou (`tower/water_parts.py`, světlejší voda),
  potok s mostkem u vstupu z Města, stromy a keře jako sprity s obrysem a stínem zleva shora, vpravo skalní
  plošina v barvách Hor s terasami. 172 × 384 art px zvětšené 4× → 688 × 1536 jako Hory.
- **Cesta do Hor** (Samuel: „prkno postavené v cestě“): skála se u bodu `hory` rozestoupí v průrvu, stezka
  v ní stoupá po nízkých hliněných stupních k pravému okraji, u vstupu balvany. Žádné dřevěné schody.
- **Zahrada** (Samuel: „záhony jsou strašný“): vyvýšené záhony s teplým dřevěným rámem a předním prknem,
  kyprá hlína v hřbetech a brázdách, štěrková cestička se šlapáky, plaňkový plot s vrátky (vpravo skála).
  `GardenView` už přes obrázek nekreslí plochou cestičku ani otevřené záhony – jen zamčené záhony, rostliny,
  časovače a kapky.
- **Rozložení se nemění**: uzly `MEADOW_GRAPH`, stůl a záhony `MeadowLayout`, dub ke kácení (kreslí aplikace),
  keře setkání na `krovi1` / `krovi2`, lávka u `voda`, schody u `hory`, most u `vstup_z_town`.
  Kód aplikace se neměnil.
- **Mapa chůze** se už neodhaduje z barev obrázku: generátor kreslí i `meadow_walk.png` (voda, skála, stromy,
  keře neprůchozí) a `gen_walkmask.py` ho bere místo obrázku; cesta lesem dolů pod mostkem je zavřená
  (přechod do Města je bod `vstup_z_town`).
- Přegenerovaná mapa Zóny 1 (`gen_zone.py`): nová Louka; miniatura Hor byla zastaralá od přesunu kovárny
  (28. 11.), opravila se při tom.
- **Město** (Samuel: „je vážně kopie z Pokémonů“): nový `tools/mapgen/gen_town.py`, domy ze stavebnice Ozvěny
  (`city/city_parts.py`) – hrázděný domek s červenou střechou (domov), kamenný dvoupatrový Archiv s měděnkovou
  střechou (uzel `pokedex`), krámek s břidlicovou střechou, markýzou, výlohou s lahvičkami a vývěsním štítem;
  dlážděné uličky, studna na návsi, lampy, nástěnka, lavička a strom v Gudwinově zahrádce, vchod do Krypty
  vzpomínek (kamenný rám, schody do tmy, fialové krystaly), plot, dole rybník s mólem, loďkou, rákosím
  a ostrůvkem s vrbou, kolem les.
  - Obrázek má teď **poměr stran telefonu** (172 × 384 art px → 688 × 1536 jako Louka a Hory), takže zlomky
    `TOWN_GRAPH` = zlomky obrázku; dřív 384 × 624 s ořezem po stranách. Dveře domů leží přesně na uzlech
    `domov`, `pokedex`, `obchod`, schody Krypty na `krypta`. Kód uzlů se neměnil.
  - Soubor se jmenuje `town.png` (dřív `poketown.webp`); `BiomeRegistry`, `activity_pokemon_map.xml`,
    `IntroFlyoverView`, nástroje. Zrušené `town/crypt_entrance.py` a `poketown_orig.png` (Krypta je v generátoru).
  - Mapa chůze z `town_walk.png` (buňka 12 px jako Louka), Zóna 1 přegenerovaná.
  - Konce **Kopí** a **Probuzení** (záběry Města) přerenderované s novým Městem (`ending_spear.py`,
    `ending_wake.py` – nové souřadnice Gudwina, domku, okna a cesty).

## Důsledky
- Úvodní průlet, cutscény a nástroje traileru berou obrázek Louky z `res/drawable` – mají novou Louku samy.
- Starý trailer a storka na Instagramu ukazují starou Louku s vodoznakem; nový záběr až s novými mapami.
