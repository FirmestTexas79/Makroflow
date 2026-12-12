# 0174 – Klobouky (kosmetika hlavy)

## Kontext
Legendární odměna z truhel party je kosmetika. Klobouk musí sedět na hlavě ve všech animacích (chůze, běh, kácení,
těžba, rybaření…) a hráč ho musí moci kdykoli vyměnit.

## Rozhodnutí
- `tools/sprites/gen_hero.py` ukládá do `hero.json` ke každému snímku kotvu `head` = [x, y] (střed vrstvy vlasů
  v Aseprite a spodek krempy) a pro animace, kde nástroj zasahuje nad hlavu, pás `tools_<animace>.png` jen s nástroji.
  Pásy postavy zůstaly pixelově stejné.
- `Hat` = data: id, kód (nikdy se nemění), název, paleta a pohledy `front` / `side` / `back` (+ kotva krempy);
  šikmé směry berou front/back, levé strany zrcadlí. `HeroSprite` při skládání snímku přilepí klobouk na kotvu a přes něj
  nakreslí vrstvu nástrojů. Výměna klobouku jen změní `Hats.version` – snímky se poskládají znovu, nic se nepřegenerovává.
- Vlastnictví = předmět v batohu (`hat_*`, synchronizuje se, v batohu se neukazuje), nasazení = `equip_hat` s kódem.
  Výběr: deník → Postava → řádek „🎩 Klobouk“. Klobouky nemají žádné staty.
- První tři: Cylindr, Kovbojský klobouk, Rybářský klobouk (vlastní pixel art). Debug: `--ez seed_hats true`.

## Důsledky
- Nový klobouk = nakreslit pohledy v `Hats.kt`; postava, portrét v deníku i mapa ho vezmou samy.
- Duch v Aréně zatím klobouk nenese (další krok, aby ho viděli i ostatní hráči).
