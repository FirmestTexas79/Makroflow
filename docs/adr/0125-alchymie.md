# 0125 – Alchymie (minihra regionu 2), Bludná bažina a věž Charmirry

**Stav:** přijato · 2026-11-30

## Kontext
Region 2 má tři sběrná povolání (Sadařství 0119, Rybaření 0120/0122, Archeologie 0123) a minihru. Princip je stejný
jako u Výhně (0118): vlastní měna a nekonečná vylepšení, transmutace s relikviemi, trvalé pasivní bonusy do celé hry
za měnu a suroviny regionu. Bez chvilkových efektů. Samuel vybral variantu B: kotel lahvičky vaří sám, hráč je slévá.

## Rozhodnutí
**Logika (`pokemon/alchemy/Alchemy.kt`, testy `AlchemyTest`).**
- Měna esence; od 100 mil. stříbrná esence (1 = 1 mil.), od 100 mil. stříbrných zlatá.
- Kotel vaří lahvičky (10 s, Rychlý var zrychluje) a staví je na první volné místo police; při plné polici čeká.
  Klepnutí na kotel = zamíchat (+3 % varu).
- Police: 5 sloupců × 5 polic, na začátku 8 míst, Další police +1 až 25. Zamčená místa mají pavučinu a zámeček.
- Dvacet tierů lahviček (`tools/skillart/alch_flasks.py`): od Zkumavky po Elixír mudrců, každý tier zdobnější
  (zátka → kovové objímky → pečeť → filigránová klec → drahokamy → křídla → koruna → záře). Lahvička tieru t dává
  2^(t−1) esence/s × násobiče, takže slití hlavně uvolní místo – místo na polici je to, co se hlídá.
- Přetažení: stejná + stejná = o tier vyšší (Dvojitá destilace: šance až 15 % přeskočit tier), jiná = prohodí se,
  prázdné místo = přesun. Učeň slévá sám nejnižší dvojici (i mimo hru). Elixíry mudrců slévá jen hráč.
- 9 vylepšení (odemykají se podle esence vydělané v kole, bar jako u Výhně): Rychlý var, Další police, Katalyzátor
  (+10 %), Silnější var (kotel vaří o tier výš, max 4), Dvojitá destilace, Učeň, Věčný plamen (mimo hru 10 % → ~100 %,
  max 24 h), Bonus za kroky, Bonus za spánek.
- Mimo hru: police vydělává podle Věčného plamene, kotel dovaří do volných míst a učeň slévá.
- Transmutace 10 mld. / 1 bil. / 100 bil. (hrubá simulace při ~10 min denně: ~10 / ~20 / ~45 dní): vynuluje esenci,
  vylepšení i polici, nechá pasivní bonusy a Elixír života. Relikvie: Kámen mudrců (×10 esence), Věčný alembik
  (pasivní bonusy ×2), Ouroboros (kotel vaří o dva tiery výš).
- Pasivní bonusy (esence + ovoce, ryby, nálezy z hrobky; user_items `alch_p_*`): Bylinkový odvar (+5 % XP),
  Šupinový olej (voda −10 %), Protijed (jed −10 %), Elixír síly (+5 % útok), Ochranný lektvar ×5 (5 % odraz stavu
  za stupeň), Kostěný talisman (duch −10 %), Jantarová mysl (psychika −10 %), Lektvar štěstí (+10 % kořist),
  Velmistrovská destilace ×5 (+3 % XP). Stropy: odolnost 40 %, XP 50 %, útok 30 %, odraz 50 %, kořist 50 %.
- V souboji: odolnosti se násobí s Výhní, útok při startu, odraz stavu („ALCHEMY WARD“) po makro štítu,
  XP v `awardXpToActiveMakromon`, kořist v `grantDrops`.
- **Elixír života**: slitím dvou Elixírů mudrců vznikne jednou za hru (`alch_elixir`, `alch_elixir_made`).
  U lebky v Písečné hrobce se ukazuje vedle kostry; vzkříšení Prastarého potřebuje obojí (sprite Prastarého zatím chybí).

**Obrazovka (`AlchemyActivity`, `AlchemyViews.kt`).** Stejné rozvržení jako Výheň: nahoře laboratoř (60 %), bar
odemykání, švestkový panel se 3 × 3 kartami (`ForgeCardView` s tématem `MinigameTheme.ALCHEMY`), dole Zpět /
Transmutace / Bonusy (seznam pasivních bonusů místo karet, bez popupu).
- Grafika `tools/mapgen/gen_alchemy.py` – „laboratoř ve věži nad bažinou, v noci“: válcová zeď z fialově šedých kvádrů,
  pět dubových polic s mosaznými konzolami a drobnostmi na koncích, svíčky, byliny a česnek ze stropního trámu, gotické
  okno s měsícem nad bažinou, destilační kolona, knihy s lebkou, kamenná podlaha s křídovým kruhem, ohniště, litinový
  kotel a tři kamenné podstavce na relikvie. Pozadí, kotel, lahvičky i relikvie mají stejné celočíselné měřítko.
- Živě: hladina v barvě tekutiny tieru, který kotel vaří, vlnky, bublinky a pára; čarovný růžový oheň; svíčky blikají;
  lahvička letí z kotle na polici; slití pulzne, rozstříkne jiskry a ukáže název; vysoké tiery svítí; relikvie se vznáší
  nad podstavcem; transmutace: kotel vzkypí, relikvie vystoupá a přeletí na podstavec; Elixír života má vlastní scénu.
- Ikony `tools/skillart/alch_icons.py` (vylepšení, esence, pasivní bonusy, relikvie 32 × 32, Elixír života).

**Bludná bažina (`cave/Swamp.kt`, `tools/mapgen/gen_swamp.py`, `swamp/swamp_parts.py`).** Z Mlžného jezera hráče
převeze Merrinova loďka (nový uzel `lodka` na molu). Pěšina, dřevěný chodník přes protoku, tůně s okřehkem
a lekníny, orobinec, mrtvé stromy s vousy lišejníku, svítící houby, runový kámen; setkání u bludiček a v ostřici
(voda, duch, jed). Dole nakloněná kamenná věž s břidlicovou střechou, vikýřem, komínem, balkonkem, kůlnou se
sušícími se bylinami a kulatými dveřmi. Charmirra (Makromon 017) hráče poprvé uvede (příznak `swamp_charmirra`),
pak dveře rovnou otevírají Alchymii. `SwampFxView`: bludičky nad tůněmi, světlušky, růžovo-tyrkysový dým, dýchající okna.
Mapa zóny 2 má bažinu vpravo od jezera.

## Důsledky
Ceny a tempo jsou z hrubé simulace – je potřeba je odzkoušet na telefonu. Ve vývojářských nástrojích je vstup
do Alchymie a +1 mld. esence pro testování. Oživení u lebky Prastarého je hotové (docs/adr/0128 – Axlu).

## Dodatek: kruhy pasivních bonusů (dvojnásobek Výhně)
Stejná stavba jako Výheň (docs/adr/0118), ale v každém kruhu **dvakrát víc bonusů a dvakrát silnějších** (39 celkem):
- **Kruh I** (po 1. transmutaci, 2–50 mld.): Elixír zuřivosti (+6 % útok, 5×), Elixír moudrosti (+6 % XP, 5×),
  Životabudič (+6 % HP, 5×), Lepkavý sliz (−6 % únik z ballu, 5×), Rtuťový lektvar (+20 % rychlost), Lektvar bdělosti,
  Hadí olej, Lektvar jasnosti (50 % odraz spánku / paralýzy / zmatení), Jedová čepel (20 % otrávit při zásahu),
  Mlžný a Korový lektvar (−20 % voda / tráva), Lektvar hojnosti (+20 % kořist).
- **Kruh II** (po 2., 100 mld.–3 bil.): Krvavý lektvar (20 % poškození jako HP), První doušek (první útok +100 %),
  Lektvar přesnosti (10 % kritický zásah), Éterický plášť, Jasná mysl, Dračí krev, Vílí prach (−20 % duch / psychika /
  drak / víla), Žhavá krev (20 % popálit), Zrcadlový lektvar (20 % poškození zpět), Lektvar odolnosti (super účinné −30 %),
  Lektvar regenerace (+4 % HP na konci kola), Midasův dotek (+20 % mincí).
- **Kruh III** (po 3., 50–500 bil.): Fénixův elixír (jednou za souboj vstane s 50 % HP), Esence titánů (+20 % útok),
  Zlatá kapka (+20 % XP), Všelék (+20 % odraz všech stavů), Elixír nesmrtelnosti (+20 % HP),
  Velmistrovské dílo (odolnosti z alchymie ×2, strop 40 → 60 %).
Věčný alembik zdvojí i nové bonusy. Stropy jsou vyšší než u Výhně (útok 60 %, XP 100 %, HP 60 %, odraz 70 %, kořist 60 %).
Ikony 21–50 v `alch_icons.py` (sklo 20 × 20 přes `glass20`, tvary baněk + znaky `stamp`).

