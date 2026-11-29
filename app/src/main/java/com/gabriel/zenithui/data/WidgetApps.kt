package com.gabriel.zenithui.data

/**
 * The From your apps card near the top of the widget gallery. Other apps' widgets were always in
 * the gallery, but listed at its foot, three screens down on a phone, and people took Zenith for
 * having only its own. The card says how many there are and takes you down to them.
 */
object WidgetApps {

    /** The card's line, for [widgets] widgets from [apps] apps; [apps] is null while they are still being counted. */
    fun line(apps: Int?, widgets: Int): String = when {
        apps == null -> "The widgets your other apps offer."
        apps <= 0 -> "None of your apps offers a widget yet."
        else -> {
            val what = if (widgets == 1) "1 widget" else "$widgets widgets"
            val from = if (apps == 1) "one of your apps" else "$apps of your apps"
            "$what from $from."
        }
    }

    /**
     * Whose icons the card shows, from [apps] in the list's order (A to Z): the [most] that offer
     * the most widgets, the most first, and A to Z among equals.
     */
    fun <T> faces(apps: List<T>, widgets: (T) -> Int, most: Int = 4): List<T> =
        apps.withIndex()
            .sortedWith(compareByDescending<IndexedValue<T>> { widgets(it.value) }.thenBy { it.index })
            .take(most)
            .map { it.value }
}
