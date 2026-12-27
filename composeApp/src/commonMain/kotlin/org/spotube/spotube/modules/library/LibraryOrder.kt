package org.spotube.spotube.modules.library

internal enum class LibraryOrder { Source, Ascending, Descending }

internal fun <T> sortLibrary(items: List<T>, order: LibraryOrder, title: (T) -> String): List<T> =
    when (order) {
        LibraryOrder.Source -> items
        LibraryOrder.Ascending -> items.sortedBy { title(it).trim().lowercase() }
        LibraryOrder.Descending -> items.sortedByDescending { title(it).trim().lowercase() }
    }
