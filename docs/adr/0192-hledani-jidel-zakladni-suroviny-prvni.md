# 0192 – Hledání jídel: základní suroviny první

## Kontext (průchod novým uživatelem, ADR 0191)
Na „kure“ vyjely nahoře Kuřecí párky a Kuřecí bratwurst, obyčejná kuřecí prsa až čtvrtá. Obecné potraviny
z USDA mají v katalogu všechny stejnou oblíbenost (`rank` 1000), takže o pořadí rozhodovala délka názvu.
Podobně „tvaroh“ → nejdřív tvarohové koláče.

## Rozhodnutí
- `FoodCatalog.STAPLES`: ~45 základních surovin, které hledá skoro každý (kuřecí a krůtí prsa, vejce, mléko,
  rýže, cottage, řecký jogurt, tvaroh, chléb, banán, ovesné vločky, hovězí ořech, losos, tuňák, brambory,
  těstoviny, ořechy, olivový olej, luštěniny, tofu, zelenina). Obecná potravina se pozná podle celého `norm`,
  balený výrobek podle začátku `norm` (za ním je značka).
- `FoodCatalog.PROCESSED`: párky, klobásy, salámy, koláče, sušenky, tyčinky, polévky, vývary, smažené… jdou až za
  čisté suroviny.
- Řazení: shoda začátku názvu (jako dřív) → základní surovina / běžná / zpracovaná → obecné před balenými →
  oblíbenost → kratší název. Test `zakladniSurovinyPrvni` běží proti skutečné `foods.db`.
