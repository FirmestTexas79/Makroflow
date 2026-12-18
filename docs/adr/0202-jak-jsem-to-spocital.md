# 0202 – „Jak jsem to spočítal“: rozpad denního cíle kalorií + nástroj na ověření na skutečných datech

## Kontext (18. 12.)
Bod C ze Samuelova plánu. Aplikace počítá výdej poctivě (ADR 0002 faktoriální model, ADR 0003 adaptivní
korekce, ADR 0069 predikce kroků), ale uživatel vidí jen „X / Y kcal“ a v Plánu dne „Výdej ≈ X“. Proč je cíl
zrovna takový, se nikde nedozví – a nedá se tak ani poznat, kdy je odhad mimo.

## Rozhodnutí
### C1 – panel „Jak jsem to spočítal“
Klepnutí na kalorie v přehledu dne (prstence nebo pilulka „snědeno / cíl kcal ⓘ“) otevře panel:
1. **pruh složek výdeje** (barvy shodné s řádky),
2. **složky**: bazální metabolismus (Mifflin-St Jeor, s % tuku v Elite módu Katch-McArdle; váha z trendu,
   je-li), běžný pohyb (styl práce × bazál), chůze (odhad kroků na celý den / skutečné kroky), trénink (co
   se počítá – plán, hodinky, deník sérií; jen výdej nad klid), trávení (10 %) → **výdej podle rovnic**,
3. **korekce podle tvých dat** (adaptivní výdej: z kolika vážení a dní, o kolik % víc/míň, tempo váhy;
   při nedostatku dat kolik čeho chybí) → **tvůj výdej**,
4. **cíl** (hubnutí 0,5 % / nabírání 0,25 % váhy týdně v kg, případně „omezeno čtvrtinou výdeje“ nebo
   „nejde pod bazál“) a **úprava podle formy** (přijatý návrh z přehledu) → **denní cíl**.

Výpočet je čistá funkce `energy/CalorieExplain.kt` (bez Androidu): zaokrouhluje na celé kcal tak, aby součty
v tabulce vždy seděly (rozdíl ze zaokrouhlení jde do řádku cíle). `MacroResult.basis` nese, z čeho se cíl
počítal (osoba, cíl, styl, aktivity, nachozené kroky, dnešek). Panel `dashboard/CalorieExplainSheet.kt`.
Testy `CalorieExplainTest` (součty pro všechny cíle × korekce × úpravu podle formy, texty).

### C2 – ověření na skutečných datech
`tools/energy_check/check_energy.py <databáze>` – z databáze staženě z telefonu, nezávisle na kódu aplikace:
kvalita dat (zapsané, nedopsané a prázdné dny, vážení za týden), výdej z bilance lineární regresí váhy
v oknech 14 / 28 / 56 dní s nejistotou, porovnání s modelem aplikace, s její korekcí a s Garminem,
poslední snapshoty `adaptive_tdee` a týdenní přehled. Stažení:
`adb exec-out run-as cz.uhk.macroflow cat databases/macroflow_database > build/macroflow.db`.
Výsledek na Samuelových datech: doplní se sem, až bude PC zapnuté.
