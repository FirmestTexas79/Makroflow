package cz.uhk.macroflow.training.log

/**
 * Šablony tréninkových dnů PUSH/PULL/LEGS/FULL ve dvou variantách A a B, které se střídají
 * (rytmus 1/1/1 a pak znovu) – čistý Kotlin, pokryto testy. docs/adr/0024.
 */
object WorkoutTemplates {

    enum class Kind(val label: String, val planType: String) {
        // stejná jména jako v týdenním plánu (PowerWeek) – jeden trénink nesmí mít dvě jména (docs/adr/0207)
        PUSH("Push", "push"), PULL("Pull", "pull"), LEGS("Nohy", "legs"),
        /** Celé tělo (docs/adr/0134) – plán má den „full“, dřív se pro něj šablona nenabízela. */
        FULL("Celé tělo", "full");

        companion object {
            fun fromPlanType(type: String?): Kind? = entries.firstOrNull { it.planType == type?.lowercase() }
        }
    }

    val VARIANTS = listOf('A', 'B')

    fun key(kind: Kind, variant: Char) = "${kind.name}_$variant"
    fun parse(key: String?): Pair<Kind, Char>? {
        val parts = key?.split('_') ?: return null
        val kind = Kind.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: return null
        val v = parts.getOrNull(1)?.singleOrNull()?.takeIf { it in VARIANTS } ?: return null
        return kind to v
    }
    /** „Push A“; vlastní výběr cviků („OTHER“, „OTHER:hrudník,…“) jako v „Jdu na trénink“ – dřív prosakovalo „OTHER“ do deníku a reportu. */
    fun label(key: String) = parse(key)?.let { (k, v) -> "${k.label} $v" }
        ?: if (key == WorkoutSessionSheet.CUSTOM_TEMPLATE || key.startsWith(WorkoutSessionSheet.CUSTOM_TEMPLATE + ":")) "Jiný trénink" else key

    // Výchozí cviky (id z ExerciseLibrary). A = Samuelův trénink, B = jiné cviky na stejné partie (jiný úhel,
    // jiné náčiní), docs/adr/0141 – střídáním A/B sval dostane pestřejší podnět.
    private val PUSH = listOf("machine_chest_press", "incline_machine_press", "skull_crusher", "lateral_raise", "triceps_kickback", "pec_deck")
    private val PUSH_B = listOf("incline_db_press", "machine_shoulder_press", "overhead_extension", "cable_lateral_raise", "triceps_pushdown", "cable_fly")
    private val PULL = listOf("lat_pulldown", "close_grip_pulldown", "wide_cable_row", "seated_cable_row", "single_arm_supported_curl", "hammer_curl", "ez_bar_curl", "reverse_pec_deck")
    private val PULL_B = listOf("pull_up", "straight_arm_pulldown", "machine_row", "db_row", "preacher_curl", "incline_db_curl", "face_pull")
    private val LEGS = listOf("seated_leg_curl", "rdl", "single_leg_press", "standing_calf_raise", "leg_extension")
    private val LEGS_B = listOf("lying_leg_curl", "hip_thrust", "hack_squat", "seated_calf_raise", "walking_lunge")
    // Celé tělo: nohy první (nejtěžší), pak tlak a tah střídavě, nakonec core. B = jiné cviky na stejné partie.
    private val FULL_A = listOf("leg_press", "machine_chest_press", "lat_pulldown", "rdl", "machine_shoulder_press", "seated_cable_row", "cable_crunch")
    private val FULL_B = listOf("bulgarian_split_squat", "incline_db_press", "wide_cable_row", "hip_thrust", "lateral_raise", "close_grip_pulldown", "pallof_press")

    /** Výchozí šablony; vlastní úprava v editoru šablony má přednost (uloží se do DB i do cloudu). */
    val DEFAULTS: Map<String, List<String>> = mapOf(
        "PUSH_A" to PUSH, "PUSH_B" to PUSH_B,
        "PULL_A" to PULL, "PULL_B" to PULL_B,
        "LEGS_A" to LEGS, "LEGS_B" to LEGS_B,
        "FULL_A" to FULL_A, "FULL_B" to FULL_B
    )

    /** Všechny klíče šablon (PUSH_A … FULL_B) – výběr šablony v Atlasu. */
    val KEYS: List<String> = Kind.entries.flatMap { k -> VARIANTS.map { key(k, it) } }

    /**
     * Šablona, kam cvik nejspíš patří (Atlas → trénink, docs/adr/0134): typ dne, který nejvíc pokrývá hlavní
     * partie cviku. Celé tělo jen tehdy, když se cvik nevejde do žádného dílčího dne.
     */
    fun bestKind(primary: Collection<cz.uhk.macroflow.training.body.Muscle>): Kind? {
        if (primary.isEmpty()) return null
        fun score(k: Kind) = cz.uhk.macroflow.training.body.TrainingMuscles.of(k.planType).let { m -> primary.sumOf { m[it] ?: 0.0 } }
        val split = Kind.entries.filter { it != Kind.FULL }.maxByOrNull { score(it) }?.takeIf { score(it) > 0 }
        return split ?: Kind.FULL.takeIf { score(it) > 0 }
    }

    /** Přidá cvik na konec šablony, nebo ho odebere, když tam už je. */
    fun toggle(ids: List<String>, exerciseId: String): List<String> =
        if (exerciseId in ids) ids - exerciseId else ids + exerciseId

    /**
     * Varianta pro dnešek: opak té, se kterou se tenhle typ dne cvičil naposledy (A → B → A…).
     * Když se dnes už podle šablony cvičilo, zůstane dnešní. Bez historie A.
     */
    fun variantFor(kind: Kind, history: List<LoggedSet>, today: Int): Char =
        variantForDays(kind, TemplateDay.of(history), today)

    /** Totéž nad [TemplateDay] (z DAO bez načtení celého deníku, docs/adr/0141). */
    fun variantForDays(kind: Kind, days: List<TemplateDay>, today: Int): Char {
        val mine = days.mapNotNull { s -> parse(s.template)?.takeIf { it.first == kind }?.let { s.day to it.second } }
        mine.filter { it.first == today }.maxByOrNull { it.first }?.let { return it.second }
        val last = mine.filter { it.first < today }.maxByOrNull { it.first }?.second ?: return 'A'
        return if (last == 'A') 'B' else 'A'
    }
}
