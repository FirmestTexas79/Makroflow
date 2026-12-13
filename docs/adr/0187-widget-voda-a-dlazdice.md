# 0187 – Widget Voda a dlaždice v rychlém nastavení

## Kontext (QOL Q6, Samuel 13. 12. – „Vše co napsal schvaluju“)
Napít se a začít trénink jsou nejčastější drobné akce dne; obě dnes chtějí otevřít aplikaci a proklikat se.
Schválené pořadí Q6: Voda 1×1 + dlaždice → Rychlé přidání 1×1 → Trénink 2×1 (po pauze 0186) → Parťák 2×2.

## Rozhodnutí
- **Widget Voda 1×1**: sklenice s dnešní hladinou (po splnění cíle zlatá), pod ní litry „1,25 l / z 2,5 l“,
  vpravo nahoře „+250“. Klepnutí přidá sklenici bez otevření aplikace. Kreslí se do bitmapy jako widget Makra
  (`WaterWidgetRenderer`, světlo zleva shora – odlesk na levé stěně), světlý i tmavý motiv. Obnova po zápisu vody,
  po odchodu z aplikace, chvíli po půlnoci a systémově jednou za 30 min.
- **Sklenice v Nastavení** (Data → „Sklenice vody“, 150–500 ml, výchozí 250 ml).
- **Jediný zápis vody `water/WaterLog`**: okno Vody, widget i dlaždice. Do cloudu se nahrává stejný záznam
  (stejný čas) – dřív Dashboard nahrával kopii s jiným časem než lokální záznam.
- **Dlaždice „+1 voda“**: klepnutí přidá sklenici, podtitulek „1,25 l z 2,5 l“; po splnění cíle zhasne.
- **Dlaždice „Začít trénink“**: otevře aplikaci v Plánu a sama klepne na „Začít trénink“ (ve volný den „Vybrat
  trénink“). Běží-li pauza z rozdělaného tréninku, jmenuje se „Zpět na trénink“ a vrátí do něj. Na zamčeném
  telefonu si nejdřív řekne o odemčení.
- Model widgetu (`WaterWidgetModel`) je čistý a testovaný.

## Důsledky
- Achievementy za vodu z widgetu/dlaždice se vyhodnotí až při další návštěvě aplikace.

## Doplněk (13. 12.): widget Rychlé přidání 1×1
- Miska s plusem na oranžovém kolečku a „Přidat jídlo“; klepnutí otevře aplikaci rovnou v Rychlém přidání
  (`QuickFoodSheet`). Obsah se nemění, takže widget nic nepočítá ani neobnovuje.
- Barvy widgetů na ploše jsou v `widget_bg` / `widget_fg` (krémová ve dne, tmavě olivová v noci).

## Doplněk (13. 12.): widget Trénink 2×1
- Čte společnou pauzu (0186), tři stavy (`TrainingWidgetModel`, testy):
  - **pauza běží**: „PAUZA · CVIK“, živý odpočet (systémový Chronometer – bez služby a bez častého překreslování),
    „minule 80 kg × 9“, tlačítka „+30 s“ a „↻ Znovu“ (Zopakovat předešlou sérii, stejně jako v notifikaci);
  - **pauza doběhla, trénink běží** (do 45 min od poslední série): „Další série“ s cvikem a minulou sérií, stejná tlačítka;
  - **jinak**: dnešní trénink z plánu („Push A“ / „Dnes volno“, počet dnešních sérií) – klepnutí jako dlaždice
    „Začít trénink“.
- Klepnutí během tréninku otevře rozdělaný trénink. Překreslení: každá změna pauzy, konec pauzy (budík pauzy
  i vlastní nepřesný budík widgetu), konec okna tréninku, odchod z aplikace, půlnoc.

## Doplněk (13. 12.): widget Parťák 2×2 – tím je Q6 kompletní
- Aktivní Makromon jako ostrý pixel art (ořez průhledných okrajů, celé násobky zvětšení, stín vpravo dole –
  světlo zleva shora), jméno, „Lv 30“, lišta XP a „do levelu 31: 1 250 XP“.
- **Jen s Herní částí** (0183): vypnutá → tichá karta „Herní část je vypnutá“; bez parťáka → „Parťáka najdeš
  v Makrosvětě“. Přepnutí Herní části widget hned překreslí.
- Klepnutí otevře aplikaci – do Makrosvěta se dál vstupuje portálem (podržení), widget ho neobchází.
- Obnova: odchod z aplikace (XP, výměna parťáka), přepnutí Herní části, systémově jednou za 30 min.
