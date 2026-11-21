package uz.alien.dictup.core.model

/**
 * Matn "yo'q"mi. Ilova ichidagi JSON'da yo'q qiymat `null_of_...` belgisi bilan,
 * serverdan esa bo'sh qiymat bo'lib keladi: ikkalasi bir xil talqin qilinadi.
 */
fun String?.isMissingContent(): Boolean = isNullOrBlank() || startsWith("null_of_")
