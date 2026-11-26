package pe.favio.ciclo.data

/**
 * Fixed option lists for the daily log and the settings. The saved file stores these exact
 * strings, so renaming one orphans what was logged with it: add new entries instead.
 */
object Catalog {
    /** Emotions of the day; any number can be marked. */
    val FEELINGS = listOf(
        "Irritable", "Sensible", "Ansiosa", "Triste", "Cambios de humor",
        "Estresada", "Sin ganas", "Tranquila", "Feliz", "Con energía",
    )

    /**
     * Where it hurt: stored value to the short label shown under "¿Dónde?". Stored values read on
     * their own because they also feed the symptom insights and the doctor's report. The first
     * three were symptoms before 1.5 and are moved here when old data is read.
     */
    val PAIN_AREAS: Map<String, String> = linkedMapOf(
        "Cólicos" to "Vientre (cólicos)",
        "Dolor de cabeza" to "Cabeza",
        "Dolor de espalda" to "Espalda baja",
        "Migraña" to "Migraña",
        "Dolor de senos" to "Senos",
        "Dolor de piernas" to "Piernas",
        "Dolor articular" to "Articulaciones",
        "Dolor al tener relaciones" to "Al tener relaciones",
    )

    /** Sexual activity and the protection used; one per day. */
    val SEX = listOf("Sin protección", "Con condón", "Otra protección")

    /** Period products; asked only on days with bleeding. */
    val PRODUCTS = listOf("Toalla", "Tampón", "Copa", "Calzón menstrual", "Disco", "Protector diario")

    /** Contraceptive method, a setting rather than a daily log. */
    val METHODS = listOf(
        "Ninguno", "Condón", "Pastilla", "DIU de cobre", "DIU hormonal",
        "Implante", "Inyectable", "Anillo", "Parche", "Otro",
    )

    /**
     * Hormonal methods. Most stop ovulation (the hormonal IUD often does not), and with any of them
     * the protection comes from the method, so the cycle-based fertile window says nothing about
     * pregnancy risk.
     */
    val HORMONAL = setOf("Pastilla", "DIU hormonal", "Implante", "Inyectable", "Anillo", "Parche")

    fun isHormonal(method: String?): Boolean = method in HORMONAL
}
