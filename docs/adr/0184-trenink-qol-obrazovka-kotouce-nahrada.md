# 0184 – Trénink: obrazovka nezhasne, osa a kotouče, náhrada za obsazený stroj

## Kontext (Samuelovo rozhodnutí 13. 12., QOL Q2–Q4)
- Při zápisu sérií zhasínal displej (nezhasínal jen u kamery).
- Kalkulačka kotoučů už existuje (obrázek „Na stranu 20 + 5 kg“ u zápisu série, ADR 0028), ale počítala jen
  s osou 20 kg a kotouči 20/10/5/2,5/1,25.
- Když je stroj obsazený, šlo jen cvik přeskočit.

## Rozhodnutí
- **Nezhasínat obrazovku** (Nastavení → Trénink, výchozí zapnuto): okno tréninku má `FLAG_KEEP_SCREEN_ON`,
  se zavřením okna příznak zmizí.
- **Osa a kotouče** (Nastavení → Trénink): osa 20 / 15 / 10 kg a vlastní výběr kotoučů (25, 20, 15, 10, 5, 2,5,
  1,25, 0,5). `GymSetup` drží volbu, `RigMath` z ní počítá kotouče na stranu, popisek pole váhy se řídí osou.
- **Náhrada** u každého cviku v tréninku: až tři cviky se stejnou hlavní partií (`Substitutes.score`: překryv
  hlavních partií, jiné vybavení, vedlejší partie, úroveň). Platí jen dnes a jen v tomhle tréninku, šablona
  zůstane; série se zapíší k náhradě, takže se nemíchá historie a odhad 1RM dvou různých cviků. U náhrady jde
  „Zpět na původní“.
