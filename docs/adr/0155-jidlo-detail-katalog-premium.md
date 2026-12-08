# 0155 – Jídlo: sůl, cukry a nasycené tuky, katalog ~10 000 potravin, příprava na Premium

Stav: **přijato, v práci** · 8. 12. 2026

## Kontext
Samuel si jídlo začal opravdu zapisovat a narazil na tři věci:
1. Chybí **sůl** a další hodnota. Mají jít později dát **za paywall**, zatím pro všechny.
2. Potravin je jen ~188 (`nutrition/SnackSeed.kt`), chce **~10 000 potravin a surovin**.
3. Jídlo jde přidat jen na stránce jídelního plánu – chce **rychlé přidání odkudkoli**.

Databáze (`snacks`, `consumed_snacks`, Firestore `custom_snacks` a `consumed_history`) zná jen energii,
bílkoviny, sacharidy, tuky a vlákninu, takže ji musíme rozšířit.

## Rozhodnutí: co bude zdarma a co Premium (Samuel: „urči ty“)
Za co lidi platí v podobných aplikacích (MyFitnessPal Premium, Cronometer Gold, Yazio PRO): **víc hodnot
než makra**, **cíle a varování** k nim a **přehledy v čase**. Základ zapisování placený být nemá – bez něj
by aplikaci nikdo nepoužíval.

**Zdarma navždy:** energie, bílkoviny, sacharidy, tuky, vláknina; celý katalog, skenování kódů, rychlé přidání.

**Premium – „Detail z etikety“** (první placená vrstva, data jsou na každé etiketě v EU, takže budou úplná):
- **Sůl** – limit 5 g denně (WHO), varování nad limitem.
- **Cukry** – vodítko ≤ 10 % energie (WHO).
- **Nasycené tuky** – ≤ 10 % energie (WHO / EFSA).

**Premium později – „Mikroživiny“** (z USDA, jen u základních surovin): vitamín D, B12, železo, vápník, hořčík,
draslík – „tenhle týden ti chybí hořčík“. Data se ukládají už teď, zobrazí se v pozdější fázi.

**Technicky:** jediné místo `common/Premium.kt` (`Premium.has(Feature)`), zatím vrací pro všechno `true`.
Zamčená hodnota se později ukáže s visacím zámkem a nabídkou – data se ale počítají a ukládají vždy, takže
po zaplacení jsou vidět i zpětně.

## Rozhodnutí: datový model
- `snacks` a `consumed_snacks` dostanou sloupce **`sugar`, `satFat`, `salt`** (gramy na porci, **nullable** – null =
  neznámé, ne nula; staré záznamy tak nebudou tvrdit „0 g soli“) a **`micros`** (text JSON pro mikroživiny,
  zatím nevyužité). Migrace Room 44 → 45, Firestore pole stejného jména (chybějící pole = null).
- Sken čárového kódu čte z OpenFoodFacts i `sugars_100g`, `saturated-fat_100g`, `salt_100g` (případně sodík × 2,5).

## Rozhodnutí: katalog ~10 000 potravin (Samuel: „kombinace obou“)
- **USDA FoodData Central** (SR Legacy + Foundation, public domain/CC0): základní suroviny se všemi hodnotami
  i mikroživinami, **přeložené do češtiny** (vybraných ~4 000 smysluplných položek).
- **OpenFoodFacts** (ODbL): **české balené výrobky** se značkou a čárovým kódem, jen s úplnými makry (~6 000).
  Podmínka licence: uvést zdroj v aplikaci a extrakt zveřejnit pod ODbL (soubor v repu).
- Katalog je **samostatná přibalená databáze jen pro čtení** (`assets/foods.db`, hodnoty na 100 g, výchozí porce,
  kategorie, hledání bez diakritiky). Do „špajzky“ (`snacks`) se potravina přidá až výběrem – 10 000 řádků
  nezaplaví seznam ani cloud.
- Data se stahují na PC (kontejner na USDA/OFF nedosáhne), zpracovávají skripty v `tools/foods/`.

## Postup (každá část dotažená, než začne další)
1. **Datový model + Premium brána:** migrace, Firestore, sken, formulář vlastní potraviny, denní součty
   s limity (sůl / cukry / nasycené).
2. **Katalog:** stažení a zpracování USDA + OFF, překlad, `foods.db`, hledání v přidávání jídla, uvedení zdrojů.
3. **Rychlé přidání odkudkoli** (tlačítko na hlavní stránce / plovoucí overlay).
4. *(později, Premium)* Mikroživiny.

## Stav fáze 2 – katalog (hotovo)
- `assets/foods.db` (2,8 MB): **16 633 potravin** – 2 468 obecných z USDA s ručními českými názvy
  (`tools/foods/cs/*.tsv`, mléčné, maso, ryby, zelenina, ovoce, pečivo, přílohy, sladkosti, nápoje, polévky …)
  a 14 165 balených výrobků z OFF prodávaných v ČR (značka, čárový kód; sůl má ~14 500 položek, cukry ~15 000).
- OFF se nestahuje po stránkách přes API (503 a limity), ale z celého CSV exportu → `off_filter.py`.
  Postup a pravidla v `tools/foods/README.md`; výtah pod ODbL v `tools/foods/foods_off_odbl.tsv`.
- **Snacky:** od 2 písmen se pod špajzkou ukáže oddíl **„Z katalogu“** (jen co ve špajzce ještě není,
  respektuje vybranou kategorii). Klepnutí = dialog porce jako u špajzky (+ zdroj a „Uložit do špajzky“),
  „+“ = rovnou výchozí porce do deníku. Dole uvedení zdrojů (ODbL).
- Hledání bez diakritiky, všechna slova, koncová samohláska delších slov se ignoruje („chleba“ → Chléb);
  řazení: začíná dotazem → slovo začíná dotazem → obecné před balenými → oblíbenost (skeny) → kratší název.
- **Čárový kód offline:** když OpenFoodFacts neodpoví, sken se dohledá v katalogu.
- Mikroživiny (USDA) se při uložení/zápisu přenášejí do `micros` – pro fázi 4.
- Testy `FoodCatalogTest` spouštějí skutečné SQL nad `foods.db` (sqlite-jdbc jen pro testy).

## Stav fáze 3 – rychlé přidání odkudkoli (hotovo)
- **Tlačítko s miskou a „+“** nahoře vpravo vedle profilu – na všech hlavních obrazovkách (přehled, plán,
  Snacky, historie, profil). Samuel chtěl „něco na hlavní stránce, nebo overlay vidět všude“ – lišta nahoře
  je obojí a nepřekáží spodní navigaci ani tlačítkům na jednotlivých stránkách.
- Otevře **„Přidat jídlo“** (`QuickFoodSheet`): hledání s klávesnicí hned připravenou, bez dotazu
  nejčastěji zapisované potraviny, s dotazem špajzka + katalog, ikonka **čárového kódu** v poli hledání.
- **„+“ zapíše výchozí porci a sheet zůstane otevřený** (snídaně z několika položek bez zavírání), se „Zpět“;
  klepnutí = dialog porce. Dialog porce je teď sdílený (`PortionSheet`) – Snacky i rychlé přidání.
- Dole odkaz na celou špajzku (recepty, složit jídlo, zopakovat …).
