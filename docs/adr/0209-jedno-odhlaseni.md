# 0209 – Jedno odhlášení, které nic neztratí

**Stav:** hotovo v kódu, větev `zjednoduseni`; samotné odhlášení na telefonu nevyzkoušeno · **Datum:** 2026-12-29

## Kontext
Odhlášení bylo na dvou místech a každé dělalo něco jiného: boční menu smazalo data z telefonu (i když nahrání selhalo),
Profil je nechal ležet pro další účet. Při kontrole vyšlo najevo, že část stavu v cloudu vůbec není (Výheň, Alchymie,
pouto se Spirrou, denní úkoly, taška do gymu, viděné druhy), takže smazání by ji ztratilo.

## Rozhodnutí
- Odhlašuje se jen v Profilu. Zeptá se, nahraje, a teprve po potvrzení serverem odhlásí a smaže (`data/LocalState.kt`).
  Když nahrání selže nebo se nestihne (20 s spojení, 5 min celek), nesmaže se nic a uživatel zůstane přihlášený.
- Stav z preferencí jde do jednoho dokumentu `users/{uid}/data/local_state` (JSON, u hodnoty je uložený typ). Pravidla
  Firestore se nemění. Nahrává se i průběžně, nejvýš jednou denně. Obnovuje se jen při ručním přihlášení, před stažením
  kolekcí, takže novější data z kolekcí mají přednost.
- Smazání účtu maže telefon stejnou funkcí.
- Nastavení telefonu a klíč ke Garminu se nenahrávají ani nemažou.

## Důsledky
Rozbory sérií z kamery (`BarbellSet`, `BarbellRep`) v cloudu nejsou, dialog to říká. Nová preference s postupem hráče musí
přibýt do `LocalState.PREFS`.
