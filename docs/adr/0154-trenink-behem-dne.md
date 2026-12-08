# 0154 – Trénink „někdy během dne“ místo povinné hodiny

Stav: **přijato** · 8. 12. 2026

## Kontext
Ne každý chodí do posilovny přesně v danou hodinu. Plán dne (DayPlanSheet, ADR 0143) ale nabízel jen „Čas tréninku“
s výběrem hodiny; bez hodiny psal „připomínka nepřijde“, takže kdo čas nenastavil, nedostal žádnou připomínku.

## Rozhodnutí (Samuel 8. 12.)
- V plánu dne je pod typem tréninku otázka **„Kdy?“** se dvěma velkými volbami:
  **🌤 Během dne** (výchozí) a **🕐 V určitý čas** – teprve ta otevře výběr hodiny.
- Uložení se nemění: „během dne“ = žádná hodina (`TrainingTimeManager` bez `time_<den>`). Nové dny jsou tak
  automaticky „během dne“ a dny s už nastavenou hodinou zůstávají „v určitý čas“ – žádná migrace ani změna v cloudu.
- **Večerní připomínka „Ještě jsi necvičil“** (`Reminder.NOT_TRAINED`, výchozí 19:00, čas i vypnutí v Nastavení):
  jen v silový den bez pevné hodiny, bez dnešního rychlého tréninku a bez odcvičené série
  (`ReminderSchedule.notTrainedNudge`, NotTrainedNudgeTest). Den s pevnou hodinou má dál připomínky 30 min před a po.
- Na stránce Plán má silový den bez hodiny štítek **„🌤 BĚHEM DNE“** (zmizí, když je odcvičeno); kardio pilulka
  bez času ukazuje „🌤 Během dne“.
