# 0128 – Oživení u lebky Prastarého: Axlu

## Kontext
Archeologie skládá kostru Prastarého (7 částí), Alchymie umí Elixír života (0125). Lebka v Písečné hrobce zatím
jen počítala díly. Axlu (#031) se dřív dal potkat jako MYTHIC kdekoli po 50 check-inech.

## Rozhodnutí
- Lebka má tři stavy (`story/Revival.state`): chybí díly/elixír → přehled; **připraveno** → Sariin obřad s tlačítkem
  „Vylít Elixír života“; **hotovo** → prázdná prohlubeň pod čelistí.
- Obřad nejdřív zapíše výsledek (spotřebuje `alch_elixir`, nastaví `arch_revived`, vloží Axlu lv. 12 do Makro-kapsy,
  odemkne Makrodex, záznam v oceněních, cloud), pak hraje cutscénu – přerušení tedy nic neztratí.
- Vtip: elixír se vylije na obří lebku, ta zazáří, zatřese pískem… a zhasne. Prastarý spí dál. Zpod čelisti ale vyklouzne
  malinká lebečka axolotla (`axlu_skull`, 30 × 16, ručně po pixelech v měřítku mapy, `tools/skillart/axlu_skull.py`)
  s růžovými kostěnými žábrami – v nich zůstala DNA. Elixír se k ní slétne, nad ní se točí šroubovice, záblesk, Axlu.
- `RevivalCutsceneView` kreslí všechno v měřítku mapy (lahvička 9 × 12, Axlu jako ostatní Makromoni /10).
- Axlu v divočině už není (0127), jediná cesta je oživení. Dev nástroje → Předměty → Oživení připraví kostru + elixír.
