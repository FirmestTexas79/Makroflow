# 0188 – Zápis série na jednu obrazovku, štítky jako dlaždice

## Kontext (Samuel z posilovny, 14. 12.)
„Štítky jsou hnusné, řadí se pod sebe … tlačítko Uložit sérii je až dole mimo obrazovku, uživatele nemusí
napadnout scrollovat – chtělo by to být na jedné obrazovce.“ Štítky (0185) byly Material chipy s emoji ve dvou
řádcích, pod nimi zbytek formuláře; s obrázkem náčiní a pauzou se Uložit dostalo pod okraj displeje.

## Rozhodnutí
- **Uložit sérii je pevně dole** (s odhadem 1RM nad ním). Formulář nad ním je v `NestedScrollView`
  s `wrap_content` + vahou – když se vejde, neposouvá se nic; když ne (malý displej, klávesnice), posouvá se jen
  formulář a tlačítko zůstane vidět.
- **Kratší formulář**, ať se na běžný telefon vejde celý i s pauzou:
  - řádek „Automatický převod“ zmizel – převod kg ⇄ lb přepíná jednotka u váhy (pilulka „kg ⇄“, toast řekne co se děje);
  - „Pomalé spouštění“ už není samostatný řádek, ale dlaždice „pomalu“ v řadě štítků;
  - obrázek náčiní 150 → 118 dp, pole váhy a opakování 64 → 60 dp, menší mezery.
- **Štítky jako jedna řada pěti stejně širokých dlaždic** (`SetToggleTile`): pomalu · bolest · technika · lehké ·
  selhání. Linkové ikony ve stylu aplikace místo emoji (přesýpací hodiny, náplast, terč, pírko, plamen),
  herní „kostka“ jako v Makrosvětu – spodní hrana o tón tmavší, zapnutá je tmavá a „zamáčknutá“.
  Chování štítků se nemění („do selhání“ dál nastaví RIR 0).

## Důsledky
- Kdo převod do liber nikdy nepoužil, už o něm nečte text; pilulka s ⇄ u jednotky ale ukazuje, že jde přepnout.
