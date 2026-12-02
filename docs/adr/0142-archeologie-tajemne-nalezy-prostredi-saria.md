# 0142 – Archeologie: tajemné nálezy, prostředí podle naleziště, obchod Sarie

Stav: přijato · prosinec 2026 · navazuje na 0123

## Kontext

Samuel po hraní: „Nechci, aby šlo rovnou vidět, jaká je to rarita, ale až to člověk vykope – do té doby stylové
otazníky. Vykopávka potřebuje jiné prostředí pro jiná místa. U Sarie kategorie a různé hodnoty pro zaplacení.“
Současně se dotáhly úpravy z jiného chatu (bedny u Sarie, 3 základní místa na nálezy, barvy nalezišť, cedulka stopy).

## Rozhodnutí

### Vzácnost až po vykopání
- Nad sondou s čekajícím nálezem je kost a **bronzový štítek se zlatým otazníkem** (tučný pixelový glyf, jiskra obíhá),
  záře je neutrálně zlatá – žádný drahokam, tečky ani paprsky podle vzácnosti.
- Hlášky („TIK! … neznámý nález čeká“), Saria („2× ? ? ? – 1× U Žeber, 1× Závětří duny“) ani vykopávka
  („Nález: ? ? ?“, neutrální třpyt hran) vzácnost neprozradí. Barva vzácnosti se ukáže až zářením při vyzvednutí
  a ve výsledku.
- Nová ikona `DigArt.mystery()` 24 × 24 (tools/skillart/dig_finds.py `mystery`): hrouda hlíny se zlatým otazníkem.

### Prostředí vykopávky podle naleziště
`tools/mapgen/gen_excavation.py` má `THEMES` – rozvržení sondy a nářadí je stejné, liší se nebe/strop, dominanta,
písek, vrstvy stěny, dno a světlo (`excavation_bg_*.png`, ExcavationView.sceneFor):

| naleziště | scéna |
|---|---|
| U Žeber | dopoledne v táboře: obří žebra Prastarého se klenou přes oblohu, stan Sarie s praporky, páteř v písku (dřívější soumrak nahrazen) |
| Závětří duny | poledne, bledé nebe, tři vrstvy dun |
| U povalené stély | svítání, obelisk s glyfy a povalená stéla |
| Chrámové schody | odpoledne, stupňovitý chrám a sloupy |
| Kostnice | noc, měsíc a hvězdy, brána z klů, hromady lebek, silnější lampa |
| Prašná rokle | písečná bouře, stěny rokle, prach přes scénu |
| Zapečetěná komora | pod zemí, kvádrová stěna, dveře s pečetí, dvě pochodně |
| Srdce hrobky | jeskyně s krápníky, obří jantarové srdce, žíly jantaru, jiskry |

Hlína a nářadí, které kreslí hra, dostanou stejné „světlo“ jako zem ve scéně (noc modřejší, podzemí tmavší).

### Saria se záložkami
`SariaTrade`: záložky **Nálezy** (čekající nálezy bez vzácnosti, stopy), **Výkup**, **Bedny**, **Dílna** (restaurování).
- Výkup: Stará mince 5 🪙, Drobná kost 1 🪙, Prastarý obratel 4 🪙, Jantar 8 🪙 – po dávkách 1×, 10×, 50× a „Vše“.
  Střepy Saria nevykupuje, jsou to její peníze.
- Bedny i restaurování jdou zaplatit **Střepy, nebo 🪙** (1 Střep = 2 🪙); u beden je přehled cen všech tří.
- Po obchodu se okno otevře znovu na stejné záložce s novými čísly.

## Důsledky
- Debug: `--es debug_dig DIG_OSSUARY`, `--es debug_saria SELL`, `--es debug_arch_seed 1` (MakromonMapActivity).
- Testy: SariaTradeTest (dávky, ceny, platba mincemi), ArchaeologyTest (místa na nálezy s bednami).
