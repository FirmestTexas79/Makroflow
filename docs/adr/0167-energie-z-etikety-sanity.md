# 0167 – Nesmyslná energie z etikety

## Kontext
Samuel měl na konci dne „zbývá 144 kcal“, ač podle maker byl nad cílem. Příčina: „Racio Cornies“ (sken čárového
kódu, Open Food Facts) mělo energii 30 kcal/100 g při 74 g sacharidů – zápis 65 g se počítal za 20 kcal místo ~250.
Aplikace dávala energii z etikety vždy přednost před makry.

## Rozhodnutí
- `FoodEnergy.labelPlausible`: etiketa pod 50 % energie z maker = chyba → počítá se z maker (výš může být – alkohol;
  mírně níž taky – polyoly). U potravin téměř bez maker se nehodnotí.
- Sken z OFF: z kJ, kcal a `energy_100g` se vezme hodnota, která sedí k makrům (`FoodEnergy.bestLabelKj`).
- `EnergyRepair` při startu jednou opraví špajzku i zápisy s nesmyslnou energií a nahraje je do cloudu.
