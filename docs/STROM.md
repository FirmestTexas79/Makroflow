# Strom aplikace – kam která cesta vede (29. 12. 2026)

Sestaveno průchodem kódu (`MainActivity`, listenery, `*.show(…)`), ne klikáním na telefonu.

## Fitness část
```
Přehled dne (střed lišty)
├ Ranní rituál ............... váha, energie, spánek, hlad
├ Kalorie .................... Jak jsem to spočítal
├ Snědeno .................... upravit / smazat jídlo
├ Co dnes sníst? ............. návrh na zbytek dne
├ Voda ....................... přidat vodu
├ Trénink (dlaždice) ......... JEN hodiny – na trénink nevede  ⚠
├ Trenér s kamerou
└ Metabolický architekt ...... tuk, protokol, makra
Plán (0207)
├ Začít / Pokračovat ......... Trénink → Zapsat sérii → Výpis
│                              └ Technika / Náhrada / Vývoj
├ Jiný trénink ............... Push/Pull/Nohy/Celé tělo → Kardio, partie, čas
├ Tvůj týden → den ........... co a kdy
├ Taška do gymu
└ Týden na těle → Atlas → Cvik → Zapsat sérii   ⚠ 3 okna na sobě
Snacky
├ Hledat / oddíl → porce
└ Přidat ..................... 8 možností   ⚠
Historie
└ jedna dlouhá stránka: kalendář, den, váha, rok, tělo
Profil
├ tělo, cíl, aktivita, kroky, obvody
├ Týdenní report, Co se aplikace naučila
└ účet
Boční menu
└ Profil*, Úspěchy, Nastavení (7 skupin), PDF report, Makrodex*, Batoh*, Odhlásit*
+ Přidat jídlo (na každé stránce) → Složit / Zopakovat / Nové
```
`*` = druhá cesta na stejné místo.

## Makrosvět
```
Mapa: Deník · Aréna · Parta → Nájezd · Zvuk · Nápověda · Odejít
└ Deník: 10 záložek (Postava, Příběh, Denní, Suroviny, Ocenění, Zóna, Spisy, Kapsa, Batoh, Makrodex)   ⚠
```

## Moc hluboko
1. Atlas → sval → cvik → zapsat sérii: pět klepnutí, tři okna na sobě a série se uloží bez tréninku, do kterého patří.
2. Snacky → Přidat → Složit jídlo → surovina → nová surovina.
3. Deník Makrosvěta: 10 záložek v jedné řadě.

## Opakuje se
1. Přidání jídla: horní tlačítko (`QuickFoodSheet`) a Snacky → Přidat mají Složit, Zopakovat i novou potravinu.
2. „Co dnes sníst?“ (Přehled) = „Ideální den“ (Snacky → Přidat): stejné okno, dvě jména.
3. Hodnocení na čtyřech místech: Historie, Týdenní report, Co se aplikace naučila, PDF report.
4. Makrodex a Kapsa/Batoh v bočním menu i v Deníku Makrosvěta.
5. Profil a odhlášení: lišta / stránka Profil i boční menu.
6. Váha jde zadat v rituálu i v Profilu.

## Chyby nalezené cestou
- Dlaždice Trénink na Přehledu píše „TRÉNINK HOTOVÝ · dobrá práce“ jen podle hodin (čas + 75 min), i když se necvičilo.
- Mrtvý kód bez cesty: `CheckInFragment`, `DisclaimerFragment`, `PieChartView`.
