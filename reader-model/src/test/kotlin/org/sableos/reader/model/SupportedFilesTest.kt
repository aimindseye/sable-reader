package org.sableos.reader.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportedFilesTest {
    @Test
    fun booksOfferEpubAndPdf() {
        assertTrue(SupportedFiles.matches("Dune.epub", null))
        assertTrue(SupportedFiles.matches("Dune.EPUB", null))
        assertTrue(SupportedFiles.matches("Dune.pdf", null))
        assertFalse(SupportedFiles.matches("Dune.cbz", null))
    }

    @Test
    fun comicsOfferCbzAndCbr() {
        assertTrue(SupportedFiles.matches("Conan 001.cbr", PublicationKind.COMIC))
        assertTrue(SupportedFiles.matches("Conan 001.CBZ", PublicationKind.COMIC))
        assertFalse(SupportedFiles.matches("Conan 001.zip", PublicationKind.COMIC))
        assertFalse(SupportedFiles.matches("Conan.epub", PublicationKind.COMIC))
    }

    @Test
    fun audioOffersOnlyM4b() {
        assertTrue(SupportedFiles.matches("Hobbit.m4b", PublicationKind.AUDIOBOOK))
        assertFalse(SupportedFiles.matches("Hobbit.mp3", PublicationKind.AUDIOBOOK))
    }

    @Test
    fun namesWithoutAnExtensionNeverMatch() {
        assertFalse(SupportedFiles.matches(null, null))
        assertFalse(SupportedFiles.matches("epub", null))
        assertEquals(setOf("epub", "pdf"), SupportedFiles.extensions(PublicationKind.EPUB))
    }
}
