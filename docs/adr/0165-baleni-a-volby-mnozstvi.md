# 0165 – Výchozí množství podle balení a rychlé volby

## Kontext
Suroviny ve „Složit jídlo“ (a položky z katalogu všude) začínaly na 100 g nebo na porci z USDA („hrnek 247 g“).
Samuel: jogurt má být rovnou celé balení, mléko a nápoje 100 ml, a pod tím rychlé volby 50 / 100 / 250 / 500.

## Rozhodnutí
- Katalog v5: sloupce `package_g` (balení z OFF `quantity`, u multipacku jeden kus) a `liquid` (jednotka ml/l
  nebo nápoj podle názvu – mléko, kefír, nápoj, džus …; ne sušené/prášek). 7 348 výrobků má balení.
- Výchozí množství (`Amounts.default`): tekutina 100 ml; balení do 300 g celé; jinak porce; jinak 100 g.
  Platí pro katalog všude (`FoodCatalog.toSnack`) i pro sken čárového kódu (OFF `quantity`).
- Ve „Složit jídlo“ pod každou surovinou pilulky: „balení 140 g“ (když se liší) + podle druhu – tekutiny
  50/100/250/500 ml, tuky 5/10/20/30 g, ořechy a sladkosti 20/30/50/100 g, proteiny 15/30/45/60 g, jinak 50/100/250/500 g.
  U špajzky je první volba uložená porce. Jednotka (g/ml) i krok ±10 podle suroviny.
