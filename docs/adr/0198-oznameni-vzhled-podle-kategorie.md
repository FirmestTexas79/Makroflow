# 0198 – Oznámení mají vzhled podle kategorie

## Kontext (17. 12.)
Po ADR 0197 byla všechna oznámení stejná dřevěná karta. Samuel chtěl, aby se kategorie daly rozeznat na první
pohled: „co se týká Makromonů bude hranaté dřevěné, pro rekord lesklé… a takhle u různých kategorií“.

## Rozhodnutí
`GameToast` má vedle druhu (`Kind`) i **vzhled** `GameToast.Skin`. Kartu staví nový `pokemon/skills/ui/ToastSkins.kt`.

| vzhled | kde | jak vypadá | příchod |
|---|---|---|---|
| `WOOD` | Makrosvět, Makromoni, XP, úspěchy v nastavení | hranatý dřevěný panel, pixelové písmo | sjede shora |
| `GOLD` | rekordy a odemčené úspěchy | stupňovitý zlatý rám, přes kartu přeběhne odlesk, v rozích jiskry ✦ | vyskočí s pružením |
| `PAPER` | jídlo, makra, voda | krémový lístek s linkami a mátovou páskou, mírně natočený | dopadne s natočením |
| `STEEL` | trénink | ocelový plát s kartáčovanou texturou a 4 šrouby | cvakne s pružením |
| `ALERT` | chyby všude | tmavě červená karta s žluto-černým pruhem vlevo | zatřese se |
| `APP` | profil, nastavení, přihlášení, přehled dne, hodinky | tmavě zelená zaoblená karta aplikace | sjede shora |

- **Chyba a rekord mají přednost:** `Kind.ERROR` vždy dostane `ALERT` a `Kind.RECORD` vždy `GOLD`
  (`GameToast.skinOf`), ať volající zadal jakýkoli vzhled.
- `GameToast.say(…, skin = …)`: výchozí je `WOOD`. Přiřazení podle balíčku volajícího (54 míst):
  - `nutrition/*` a `dashboard/WaterDialog` → `PAPER`;
  - `training/*` → `STEEL`;
  - `common/*` (kromě `MakromonXpController`, `PromoManager`, `SettingsFragment`), `dashboard/*`, `profile/*`,
    `wearable/*` → `APP`;
  - `pokemon/*` a zbytek → `WOOD`.
- Tlačítko akce (ZPĚT) má barvu podle vzhledu; u dřeva a zlata je to vtlačený dřevěný slot.
- Karta s akcí je dál dole, ostatní nahoře (jako v 0197).

### Ladění
`adb shell am start -n cz.uhk.macroflow/.common.MainActivity --es debug_toasts WOOD|GOLD|PAPER|STEEL|ALERT|APP|UNDO`
ukáže po 2,5 s ukázku daného vzhledu (jen debug build).

### Past
`FrameLayout` dává dětem bez parametrů `MATCH_PARENT`. V okně toastu (`WRAP_CONTENT`) se tak zlatá karta roztáhla
přes celou obrazovku. Řádek se proto přidává jako `WRAP_CONTENT` a pruh odlesku dostane výšku až po rozvržení.

## Důsledky
- Nové oznámení: zvolit vzhled podle části aplikace, ne podle druhu. Druh dál určuje ikonu a barvu nadpisu.
- Ověřeno v emulátoru: všech 6 vzhledů i karta s tlačítkem ZPĚT.
