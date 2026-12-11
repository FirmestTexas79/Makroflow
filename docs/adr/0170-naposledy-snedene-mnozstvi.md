# 0170 – Naposledy snědené množství a oprava schopností

## Kontext
Stejnou potravinu (ovesné vločky 65 g, whey 30 g) jíš pořád ve stejném množství, ale dialog porce vždy nabízel výchozí
porci / balení, takže bylo potřeba množství pokaždé přepsat.

## Rozhodnutí
- `ConsumedSnackDao.lastGrams(name)`: gramy posledního zápisu stejné potraviny (bez složených jídel).
- `PortionSheet`: když se poslední množství liší od porce (`Amounts.lastPreset`), přidá volbu „naposledy · X g“ na začátek
  a rovnou ji předvyplní (jen pokud uživatel nezačal psát).
- Oprava ADR 0168: `SkillState.abilities(skill)` vrací všechny schopnosti – s legendární lopatkou i štětcem zároveň se
  Hrobkový čich dřív ztratil (počítala se jen první schopnost). Bonus kusů se sčítá přes všechny.
- `MacroSanity`: prázdné sacharidy / tuky se nekontrolují (dřív cukry bez sacharidů hlásily chybu).
