# 0168 – Legendární nástroje a schopnosti

## Kontext
Makromonova sekera a krumpáč (Gudwin, ADR 0040) byly jediné artefakty. Samuel chtěl stejný druh nástroje pro každé
povolání, se všemi staty zvednutými a se zvláštní schopností.

## Rozhodnutí
- Devět legendárních nástrojů (`Gear.legendary`, kódy 7, 8, 125–131): sekera, krumpáč, síťka, česák, prut, lopatka,
  štětec, srp a rýč. Síla 1200, +150 % XP, +400 efektivity, +30 % dvojitý kus, AFK +16 h; štětec: pásmo tempa +100 %.
- Každý padá z poraženého Gudwina s 5% šancí (jen jednou, `BattleOutcomes`), ikony 16 × 16 ve stylu artefaktů (`MaterialArt`).
- `Ability` (schopnost) na `Gear.ability`: za každý odpracovaný kus šance na kusy navíc (`Gathering.abilityExtra`,
  v Archeologii na nálezy navíc); štětec `STEADY_HAND` = `Excavation.safe` (nález se nepoškodí); prut `GOLDEN_CATCH`
  zvedne strop AFK na 14 dní, takže „ryba nikdy neuteče“ (úlovek nepropadá).
- Debug: `adb … --ez seed_legend true` dá všechny.

## Důsledky
- Česák: v AFK modelu sadu žádný stav stromu nemá, „znovudozrání“ je proto kus navíc (15 %).
- Prut (Zlatý úlovek): bonusová ryba je vždy nejvzácnější druh místa (`Gathering.rarest`, nejnižší šance v tabulce).
- Nové legendární nástroje stačí přidat do `Gear` s `legendary = true` a `ability`; drop, texty a testy je vezmou samy.
