# 0191 – První spuštění: co zarazilo nového uživatele

## Kontext (14. 12.)
Před náborem testerů jsme na emulátoru prošli aplikaci od čisté instalace jako nový člověk (offline, bez účtu):
úvod, Přehled dne, zápis jídla, Plán, Profil, první vstup do Makrosvěta. Sepsané nálezy a opravy:

## Rozhodnutí
- **Oprávnění až po úvodu.** Dřív hned po „Pokračovat bez účtu“ vyskočily dva systémové dotazy (pohyb,
  notifikace) dřív, než člověk věděl, co je to za aplikaci. Teď se `MainActivity` při prvním spuštění zeptá až
  po zavření úvodu pro testery (`TesterIntro.onDismiss` → `onTesterIntroClosed`). Oslava „Vítej v Makroflow!“
  taky čeká, až úvod skončí (dřív vyskočila před ním).
- **Offline volba se pamatuje.** Kdo zvolil „Pokračovat bez účtu“, tomu se přihlášení při spuštění z ikony
  už neukazuje (`UserPrefs.guest_mode`). Z Nastavení („Přihlásit se“) se přihlášení otevře dál; odhlášení
  a smazání účtu UserPrefs mažou, takže se pak přihlášení zase ukáže.
- **Výzva k profilu.** Bez vyplněného profilu se cíle počítají z výchozích hodnot (75 kg, 175 cm, 22 let)
  a nový uživatel o tom nevěděl. Na Přehledu dne je karta „Nastav si profil“ → Profil; zmizí po první změně
  v Profilu nebo když tělesné údaje / cíl už nejsou výchozí (`ProfileSetup`).
- **Přehled dne se obnoví hned po zápisu jídla** přes misku nahoře (`QuickFoodSheet`): karta energie
  sleduje dnešní zápisy (Flow z `consumedSnackDao`). Dřív zůstala na 0 kcal, dokud se nepřeplo jinam.
- **Zpět vede na Přehled dne.** Z Profilu, Plánu, Snacků, Historie i obrazovek z bočního menu systémové
  „zpět“ dřív zavřelo celou aplikaci.
- **Gudwinova prohlídka Města hned po úvodním letu** Makrosvětem (dřív jen pod „?“ a nový hráč nevěděl, kam
  jít). Výřezy prohlídky sedí na nové Město (ADR 0189).
- Drobnosti česky: „⚡ SÍLA“ místo „POWER“ v Plánu, „Úspěch odemčen“ místo „Achievement“.

## Nechané na Samuelovi
- Hledání „kure“ dává nahoru párky a bratwurst, prostá kuřecí prsa až čtvrtá – řazení katalogu by chtělo
  upřednostnit základní suroviny (návrh, neměněno).
