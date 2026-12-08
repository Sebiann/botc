package command

import kotlin.test.Test
import kotlin.test.assertEquals

class BooksTest {
    @Test
    fun wrapsLikeABookPage() {
        assertEquals(1, bookRows("1. Steve: Imp"))
        assertEquals(2, bookRows("1. Steve: Fortune Teller")) // "Teller" wraps to row 2
        assertEquals(2, bookRows("a".repeat(20))) // a word longer than a row is split
    }

    @Test
    fun packsLinesWithoutOverflowing() {
        val lines = List(15) { "${it + 1}. Steve: <gold>Fortune Teller</gold>" } // 2 rows each, so 7 per page
        val pages = bookPages(lines)
        assertEquals(listOf(7, 7, 1), pages.map { it.lines().size })
        assertEquals(listOf("only page"), bookPages(listOf("only page")))
    }
}
