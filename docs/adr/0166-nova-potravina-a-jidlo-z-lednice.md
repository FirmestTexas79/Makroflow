# 0166 – Nová potravina z rychlého přidání a jídlo z lednice

## Kontext
Samuel: (1) cestou z gymu koupí novou tyčinku – z rychlého přidání (horní lišta, všude) musí jít zadat něco nového,
(2) má předvařené jídlo v lednici, uložené jako jídlo – chce ho přidat (a jen část).

## Rozhodnutí
- Rychlé přidání: tlačítko **＋ Nové** → formulář suroviny v režimu zápisu (`IngredientFormSheet.forLog`): ručně
  nebo z fotky nutriční tabulky, „Kolik jsi snědl“, rovnou do deníku a (výchozí zaškrtnuté) do špajzky s tímhle
  množstvím jako porcí – příště tyčinka naskočí celá. Čárový kód zůstává v poli hledání.
- **Moje jídla** obsahují i uložená jídla (šablony MEAL, ⭐) vedle složených (🍲); stejný název jednou, novější vyhrává
  (`MealRepeat.myMeals(rows, saved)`, `MealRepeatRepository.mine`). Ve Snackách, v panelu i v rychlém přidání.
- Editor před zápisem (`RepeatEditSheet`) má nahoře **Kolik sníš: Celé / ½ / ⅓ / ¼** – všechny suroviny poměrem
  (`MealRepeat.scaleGroups`), jednotlivé váhy jdou dál upravit.
