package com.example.ui.components

/**
 * Normalizes the many toxicity strings the app can produce into a single
 * boolean. Toxicity may arrive as a Gemini enum ("none/mild/moderate/severe"),
 * as free-form French from the fallback generators ("Modérée", "Aucune
 * (comestible)", "Toxique pour les animaux domestiques"…), or as an unknown
 * placeholder. This is the one place that decides "should we warn the user?".
 *
 * When in doubt we err on the side of caution and treat a plant as toxic, since
 * this drives a safety warning — except for values that explicitly say it is
 * safe or that we simply don't know.
 */
fun isPlantToxic(toxicity: String): Boolean {
    val t = toxicity.lowercase().trim()
    if (t.isBlank()) return false

    // Explicit "safe" or "unknown" markers mean we do not raise a warning.
    val safeOrUnknown = listOf(
        "none", "aucun", "non toxique", "non-toxique", "sans danger",
        "comestible", "inoffensif", "sûr", "safe", "inconnu"
    )
    if (safeOrUnknown.any { t.contains(it) }) return false

    // Anything that signals even mild toxicity raises the warning.
    val toxicMarkers = listOf(
        "toxi", "mild", "moderate", "severe", "modér", "élevé", "eleve",
        "faible", "irrit", "poison", "danger", "latex", "oxalate"
    )
    return toxicMarkers.any { t.contains(it) }
}
