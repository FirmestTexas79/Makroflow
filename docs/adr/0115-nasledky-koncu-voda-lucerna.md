# 0115 – Následky konců, Kořeny které pijí, Signální lucerna

**Následky konců (`story/Aftermath`).** Po dohrání (Finale.played) se Makrosvět změní podle konce:
- při prvním příchodu na místo po konci se jednou ukáže, co je jinak (GamePrefs `nasledky_videno` = navštívené biomy),
  Město má větu u každého konce, dál Ozvěna, čekárna Věže, Les pod korunou, Kmen, Svah, Louka, Chrám podle konce;
- pět postav mluví jinak: Brann, Lio, Sept, Kesh, Gudwin v lese. Postava přepne až po dokončení svého vedlejšího
  úkolu (Lio dopisy, Kesh lucerny, Gudwin jména) – následky nikdy neblokují úkol.
Kopí: svět zapomněl, kdo jsi (Sept nemá spis 213, tabule 214). Den kvetení: řeka v Ozvěně, voda ve Věži, květy na Svahu.
Poslední přání: Makromoni si pamatují (jediný konec, kde to smí zaznít). Probuzení: svět jde spát, nikdo další není na řadě.

**Kořeny, které pijí (`story/SlopeWater`, vedlejší úkol na Svahu bezejmenných).** Fáze kap. VI z návrhu zóny 3:
vodočetná lať u vypité tůňky → cíl vody ve 2 dnech (tůňka se naplní, vyplave pouzdro) → jídlo 2 dny po sobě
(„NEJDŘÍV SE NAJEZ“) → u devíti z V7 přečíst jména z docházky. Odměňuje pití a jídlo podle osobního cíle, ne hladovění.
Desáté jméno (nosič lucerny) je rozmazané – nic neprozradí, že Makromoni byli lidé. Portrét `npc_lat` z `tools/mapgen/gen_npc_lat.py`.

**Signální lucerna místo zamčeného slotu.** Čtvrtý slot nástrojů („Přijde později…“) je teď Lucerna. Kesh ji dá
po dokončení Cesty zpátky (+10 % XP za chytání, +10 % kořist, −10 % útěk z ballu); kdo úkol dokončil dřív, dostane
ji při otevření slotu v deníku.

## Dodatek (3. 12.): Signální lucerna zrušena
Slot Lucerna působil jako zástupný a Samuelovi se nelíbil. Lucerna jako vybavení zmizela (`Gear` kód 32 se už nepoužívá),
Kesh ji na konci úkolu nedává. Na její místo v záložce TOOLS přešel Česák; TOOLS 2 = prut, lopatka, štětec, srp
(záložka TOOLS 3 zanikla). Příběh luceren (sedm luceren výprav, lucerna výpravy 7) zůstává.

