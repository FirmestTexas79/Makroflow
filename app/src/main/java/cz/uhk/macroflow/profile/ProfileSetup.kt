package cz.uhk.macroflow.profile

import android.content.Context
import cz.uhk.macroflow.data.UserProfileEntity

/**
 * Vyplnil uživatel profil? (docs/adr/0191) Dokud ne, cíle se počítají z výchozích hodnot a Přehled dne
 * ukazuje výzvu „Nastav si profil“.
 */
object ProfileSetup {
    const val PREF = "profile_saved"

    /** Tělesné údaje i cíl jsou pořád výchozí (nebo profil chybí úplně). */
    fun looksDefault(p: UserProfileEntity?): Boolean {
        if (p == null) return true
        val d = UserProfileEntity(id = p.id)
        return p.weight == d.weight && p.height == d.height && p.age == d.age && p.gender == d.gender &&
            p.goal == d.goal && p.activityMultiplier == d.activityMultiplier
    }

    fun needsSetup(ctx: Context, p: UserProfileEntity?): Boolean =
        !ctx.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE).getBoolean(PREF, false) && looksDefault(p)

    fun markSaved(ctx: Context) {
        ctx.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE).edit().putBoolean(PREF, true).apply()
    }
}
