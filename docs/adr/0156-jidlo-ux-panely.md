# 0156 – Jídlo: spodní panely, nabídka Přidat a opakování s úpravou

Stav: přijato (prosinec 2026) · navazuje na 0021, 0027, 0068, 0155

## Kontext
Samuelovy připomínky po používání (8. 12. 2026):
1. **Složit jídlo** se zavřelo, stačilo lehce táhnout dolů při scrollování – rozdělané jídlo zmizelo.
2. Nabídka **Přidat**: šest stejných béžových dlaždic splývá, „celkově meh“.
3. **Zopakovat jídlo** přidávalo jídlo rovnou; chybí okno, kde je jídlo rozepsané na suroviny a jejich
   váhy a dají se upravit. Spodní panely celkově působí nejednotně.

## Rozhodnutí
- **Jednotná hlavička panelů** `include_sheet_header` + `common/SheetChrome`: titulek, podtitulek,
  volitelný štítek nad titulkem a kulatý **křížek**. Bez „madla“.
- **Panely s rozdělanou prací** (Složit jídlo, úprava opakovaného jídla) nejdou stáhnout tahem ani zavřít
  klepnutím vedle; zavírá je křížek / tlačítko zpět, se zeptáním „Zahodit rozdělané jídlo?“, když je co ztratit.
- **Nabídka Přidat**: nahoře dvě inspirace vedle sebe (Fitness recepty s fotkou, Ideální den), pod nimi
  dva seznamy podle účelu – *Zapsat, co jíš* (Zopakovat, Složit, Vyfotit, Swipe) a *Nová potravina do špajzky*
  (Čárový kód, Ručně). Každá volba má vlastní barevnou ikonu, popisek a šipku.
- **Zopakovat jídlo**: jídla po dnech v kartách, u jídla dlaždice s časem (barva podle denní doby).
  Klepnutí (jídlo, šablona i „Celý den“) otevře **úpravu**: suroviny s váhou (± 10 g, nebo přepsat), koš
  na odebrání, dole součet a „Přidat do deníku · X kcal“.
- **Data:** `consumed_snacks` má nově `grams` (snědené gramy) a `parts` (suroviny složeného jídla),
  migrace 45 → 46, synchronizace do cloudu. Složené jídlo (Složit jídlo, recepty) se tak dá rozepsat
  zpátky na suroviny. Šablony nesou gramy i suroviny (staré šablony fungují dál).
  Záznamy z doby před v46 gramy neznají → upravují se **v porcích** (po ¼).
- Logika bez Androidu v `MealRepeat` (`Part`, `Group`, `groups()`, `items()`, `encodeParts()`), testy `RepeatEditTest`.

## Složit jídlo: vlastní surovina a fotka nutriční tabulky
- Třetí tlačítko **„Vlastní“** vedle „Najít“ a „Skenovat“ (a odkaz „Nenašel jsi? …“ ve vyhledávání).
  „Najít“ hledá nově ve **špajzce i v katalogu** potravin (ADR 0155).
- `IngredientFormSheet`: název, kolik gramů jde do jídla, hodnoty **na 100 g** (energie, makra, vláknina,
  cukry; nasycené tuky a sůl za bránou Premium), energie se dopočítá z maker, když chybí.
  Zaškrtnuté „Uložit i do špajzky“ (výchozí) ji uloží i jako potravinu na 100 g.
- **„Vyfotit nutriční tabulku“**: fotka → ML Kit rozpoznání textu přímo v telefonu (bez internetu,
  model přes Play služby) → `LabelOcr` najde hodnoty: páruje názvy s čísly podle výšky řádku (tabulka bývá
  rozpadlá na sloupce), bere první sloupec (na 100 g), přeskočí % RI, umí kJ→kcal, „kJ/kcal 1520/362“,
  mg soli, česky/slovensky/anglicky/německy, ignoruje složení. Nesmysly (cukry > sacharidy) zahodí.
  Vždy se ukáže, kolik hodnot se přečetlo, a uživatel je zkontroluje. Testy `LabelOcrTest`.
