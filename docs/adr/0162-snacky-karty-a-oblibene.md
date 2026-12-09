# 0162 – Snacky: velké karty místo nekonečného seznamu, oblíbené hvězdičkou

## Kontext
Snacky byly jeden dlouhý seznam (pás kategorií nahoře + všechny potraviny pod sebou). Samuel:
„nekonečný scroll mě sere“. Oblíbené se navíc počítaly samy z počtu zápisů (top 5) – nedaly se
ovlivnit a jinde v aplikaci (rychlé přidání, Složit jídlo) neexistovaly.

## Rozhodnutí
- **Hlavní obrazovka = mřížka 2 sloupců velkých karet na výšku** (196 dp): velká barevná ikona
  (emoji v kruhu v barvě kategorie – „normální“ styl, pixel art tady nepoužit), název, počet,
  náhled tří potravin. Pořadí: **Oblíbené** (tmavá karta, vždy – i prázdná s nápovědou),
  **Nejčastěji** (top 12 podle zápisů, jen když je historie), pak kategorie, ve kterých něco je.
- Klepnutí na kartu otevře oddíl – hlavička se šipkou zpět, pod ní potraviny (oblíbené první).
  Zpět vrací systémové tlačítko i hlavička. Hledání dál ukazuje seznam napříč vším + katalog.
- Pás kategorií zrušen (karty ho nahrazují). Přepínač Vše / Před / Po zůstává.
- **Oblíbené = explicitní hvězdička** (`snacks.isFavorite`, DB v47, synchronizace do Firebase):
  - hvězdička v každém řádku potraviny – Snacky, rychlé přidání, Složit jídlo (spíž i katalog),
  - hvězdička v dialogu porce vedle názvu,
  - položka „Přidat do / Odebrat z oblíbených“ v nabídce po podržení,
  - u položky z katalogu hvězdička potravinu rovnou uloží do špajzky jako oblíbenou.
- Oblíbené jsou **všude první**: `getAllSnacksSmart` řadí `isFavorite DESC` před skóre používání
  (Snacky, rychlé přidání, Složit jídlo, plán dne). Rychlé přidání má oddíl Oblíbené nad Nejčastěji
  (bez opakování). Úprava potraviny hvězdičku zachová.
- Jedno místo pro přepnutí: `nutrition/Favorites.toggle`.

## Důsledky
- Dřívější automatické „Oblíbené“ podle počtu zápisů je teď karta „Nejčastěji“.
- Testy: `SnackCatalogTest.tilesAndSections`, `QuickFoodTest.oblibenePrvniANeopakujiSe`.
