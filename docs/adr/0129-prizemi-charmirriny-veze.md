# 0129 – Přízemí Charmirřiny věže (meziprostor Alchymie)

## Kontext
Alchymie (0125) se otevírala rovnou ze dveří věže v Bludné bažině a Charmirra stála venku. Výheň má Starou kovárnu
(0118) – místnost, kde hráč potká kováře a u výhně minihru otevře. Alchymie chtěla stejný meziprostor.

## Rozhodnutí
- Nová lokace `ALCH_TOWER` (zóna 2, interiér): `cave/AlchTower.kt`, obraz a mapa chůze z `tools/mapgen/gen_alch_tower.py`
  (díly `tools/mapgen/alchtower/alchtower_parts.py`). 176 × 352 jako kovárna, předměty v měřítku postavy.
- Kulatá věž: zadní zeď je válec (pata i koruna se ke krajům stáčí dolů, kvádry se zužují), věnec s visícími bylinami,
  gotické okno s měsícem a bludičkou, police s lahvičkami, obraz spirály nakřivo (věž se naklání), svícny.
- Podlaha z kamenných desek v soustředných prstencích, uprostřed křídový kruh se spirálou a pěti svícemi.
- Vlevo kotel na krbu s růžovým ohněm pod měděným kloboukem (uzel `cv_kotel` → Alchymie), destilace, sušák bylin,
  spíž surovin (jablka ze sadu, ryby z jezera, kosti z hrobky); vpravo tři podstavce na relikvie, knihovna s grimoárem
  a schody po zdi nahoru do tmy; u dveří koště, svítící houby a rohožka.
- Charmirra stojí uvnitř u kotle (`placeMakromonNpc`, otočená ke kotli); venku už není. Dveře věže v bažině vedou dovnitř.
- `AlchTowerFxView`: bubliny a pára z kotle, blikání svící, prach v měsíčním světle, bludička za oknem.
- Relikvie z transmutace stojí na podstavcích; nová vyletí z kotle (společné `placePedestalRelics` s kovárnou).
