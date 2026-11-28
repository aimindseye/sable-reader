package org.sableos.reader.model

/**
 * The file extensions each Add button offers: Books EPUB and PDF, Comics only CBZ and CBR, Audio only M4B. Android's own
 * picker filters by type, not by name, so the Reader's file list uses this to show only these files.
 */
object SupportedFiles {
    private val epub = setOf("epub", "pdf")
    private val comic = setOf("cbz", "cbr")
    private val audio = setOf("m4b")

    /** [scope] is the shelf tab's kind: Books is the whole library (null) and offers EPUB and PDF. */
    fun extensions(scope: PublicationKind?): Set<String> = when (scope) {
        PublicationKind.COMIC -> comic
        PublicationKind.AUDIOBOOK -> audio
        else -> epub
    }

    fun matches(fileName: String?, scope: PublicationKind?): Boolean {
        val extension = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return extension in extensions(scope)
    }

    /** Words for the list's title and empty message. */
    fun label(scope: PublicationKind?): String = when (scope) {
        PublicationKind.COMIC -> "CBZ or CBR comics"
        PublicationKind.AUDIOBOOK -> "M4B audiobooks"
        else -> "EPUB or PDF books"
    }
}
