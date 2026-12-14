# 0190 – Souboj ve stylu Makrosvěta a česky

## Kontext (Samuel, 14. 12.)
Obrazovka souboje byla skoro přesná kopie Pokémonů z Game Boye: „WHAT WILL SPIRRA DO?“, nabídka
FIGHT / MKRM / ITEM / RUN, hranaté závorky u HP, hlášky „WILD X APPEARED!“ a útoky s pokémoními jmény
(TACKLE, GROWL, THUNDERBOLT…). Je to vidět v traileru na Instagramu a uvidí to testeři. Zbytek hry je
česky a ve stylu dřevěných menu Makrosvěta.

## Rozhodnutí
- **Vzhled** (`BattleRender.kt`): HUD Makromonů i spodní panel jsou dřevěný rám s pergamenem
  (`WoodPanelDrawable`, stejný jako dřevěná menu v Kapse). Hlavní nabídka = 4 barevné „kostky“ s ikonou:
  **ÚTOK** (meč), **TÝM** (Makroball), **KAPSA** (brašna), **ÚTĚK** (šipka). Vlevo „Co udělá IGNAROTH?“.
  Útoky: 4 řádky s barevným proužkem typu (barvy jako v Kapse → Útoky), českým názvem a PP, vpravo kostka
  **ZPĚT**. Seznamy (Makrobally, Lékárnička, tým) mají malou kostku Zpět vpravo dole. HP v barvách hry,
  „Lv“ místo „:L“. Pod soubojem tmavé dřevo místo černé, „✕ Zavřít“ a nadpisy „★ SETKÁNÍ ★“, „⚔ ARÉNA ⚔“…
  písmem Jersey.
- **Plátno 2×:** herní plátno 160 × 144 se kreslí do bitmapy 320 × 288 se zvětšením 2 (`GB_HI`). Souřadnice
  i dotykové zóny zůstávají v herních pixelech, ale rámy a hrany kostek mají půl pixelu – stejně jemné jako
  dřevěná menu (≈ 4 px na displeji). Písmo zůstává 1 herní pixel.
- **Písmo s diakritikou** (`PokemonSprites.drawText`): Á É Í Ó Ú Ý (čárka), Č Ď Ě Ň Ř Š Ť Ž (háček), Ů
  (kroužek) se kreslí ze základního písmene a znaménka 1 px nad ním; přibyly `, + ' ( ) < > % ×`. Neznámý
  znak se nakreslí bez diakritiky. Řádky textu jsou od sebe aspoň 11 px, aby se znaménko nedotklo řádku nad.
- **Hlášky česky:** všechny texty souboje (`BattleTurns`, `BattleOutcomes`, `BattleCatch`, `SpecialBattle`),
  Makromon v mužském rodě jako ve zbytku hry („Divoký FLORIND se objevil!“, „OMDLEL!“, „Super účinné!“,
  „Obrana prudce klesla!“). Štítky stavů SPÍ / OCHR / JED / HOŘÍ / ZMAT, stupně Ú / O / R. Mince
  skloňované („3 MINCE“, „5 MINCÍ“), kořist i ligy žebříčku s diakritikou.
- **Útoky česky** (`MoveNames.kt`): všech 190 útoků (i bossů Vzpomínek) má vlastní český název, nejvýš
  13 znaků, žádný se neopakuje (Výpad, Zavrčení, Plamenomet, Blesk, Objemovka, Mrtvý tah…). Klíč v `Moves`
  (anglické jméno) se **nemění** – ukládá se do sady chycených Makromonů, Firestore i výměn. Hráč vidí jen
  `Move.label`: v souboji, v Kapse → Útoky, při evoluci, ve Vzpomínce (raid) i v nabídce výměny.
- Mimo souboj: texty Gudwina a úvodního průvodce místo „Town“, „Meadow“, „Pokedex“, „Market“, „coiny“ říkají
  Město, Louka, Archiv s Makrodexem, Obchod, mince; výřezy průvodce sedí na nové Město (ADR 0189).

## Důsledky
- Pravidla souboje, čísla i uložená data se nemění; testy `MoveNamesTest` hlídají, že každý útok má
  krátký a jedinečný český název.
- Nový útok = přidat i jeho český název do `MoveNames` (jinak test spadne).

## Dodatek – útěk (Samuel, 14. 12.: „strašně často nejde utéct“)
- Útěk počítal vzorec z Game Boye i s přetečením `% 256`: při stejné rychlosti vyšlo ~24 %, proti rychlému
  soupeři skoro nic. Nově (`BattleEngine.escapeChance`): stejně rychlý nebo rychlejší Makromon uteče vždy,
  pomalejší má 60–90 % podle poměru rychlostí a každý nepovedený pokus v tomtéž souboji přidá 15 %.
- Bossové, legendy, Gudwinův zápas a trenéři zůstávají bez útěku (hláška „Odsud se neuteče!“ apod.).
