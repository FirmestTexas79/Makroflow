# Katalog potravin (ADR 0155)

Sestavení `app/src/main/assets/foods.db` – read-only katalog ~16 600 potravin (hodnoty na 100 g).

| Zdroj | Licence | Co dává |
|---|---|---|
| USDA FoodData Central – SR Legacy | public domain | ~2 500 obecných potravin, ručně přeložené názvy (`cs/*.tsv`), porce, mikroživiny |
| Open Food Facts – produkty prodávané v ČR | ODbL 1.0 | ~14 000 balených výrobků se značkou a čárovým kódem, sůl/cukry/nasycené tuky |

## Postup
Kontejner na USDA ani OFF nedosáhne – stahuje se na PC (`build/foods/`).

1. USDA: stáhnout SR Legacy CSV (`FoodData_Central_sr_legacy_food_csv_*.zip`), rozbalit,
   `python usda_extract.py <složka_csv> usda.tsv`.
2. OFF: stáhnout `en.openfoodfacts.org.products.csv.gz` (~1,5 GB),
   `python off_filter.py en.openfoodfacts.org.products.csv.gz off_cz.tsv`.
3. `python build_catalog.py usda.tsv off_cz.tsv out/` → `out/foods.db` a `out/foods_off_odbl.tsv`.
4. `foods.db` zkopírovat do `app/src/main/assets/`, `foods_off_odbl.tsv` sem (zveřejnění odvozené
   databáze podle ODbL). Při změně obsahu zvýšit `FoodCatalogDb.VERSION` (aplikace pak soubor zkopíruje znovu).

## Pravidla
- Přeložené USDA položky: jen to, co se v Česku jí; bez amerických značek a dětské výživy.
- OFF: jen produkty s kcal + bílkovinami + sacharidy + tuky, energie musí sedět s makry (±35 %),
  bez cizojazyčných názvů (azbuka, němčina, polština …), bez krmiv a doplňků; duplicity podle
  názvu+značky i čárového kódu pryč; řazení podle počtu skenů a úplnosti.
- V aplikaci se zobrazuje uvedení zdrojů (`FoodCatalog.ATTRIBUTION`).

Data: © Open Food Facts contributors, https://world.openfoodfacts.org, ODbL 1.0
(https://opendatacommons.org/licenses/odbl/1-0/). USDA FoodData Central, https://fdc.nal.usda.gov.
