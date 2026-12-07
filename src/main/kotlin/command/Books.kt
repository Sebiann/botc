package command

import game.Game
import game.Role
import game.Seat
import net.kyori.adventure.inventory.Book
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BookMeta

const val SEAT_BOOK = "Seats"
const val ROLES_BOOK = "Roles"
const val BLUFFS_BOOK = "Bluffs"

// shortcut: books are matched by title, so a book a player signs as "Seats" also counts; tag it with a PDC key if that matters
val ItemStack?.bookTitle get() = if (this?.type != Material.WRITTEN_BOOK) null
    else (itemMeta as BookMeta).title()?.let(PlainTextComponentSerializer.plainText()::serialize)

fun Book.toItem() = ItemStack.of(Material.WRITTEN_BOOK).apply {
    editMeta(BookMeta::class.java) { it.title(title()); it.author(author()); it.pages(pages()) }
}

/** A book whose pages are MiniMessage strings. Use dark colours, because white and gray are unreadable on book paper. */
fun book(title: String, pages: List<String>) =
    Book.book(Component.text(title), Component.text("Storyteller"), pages.map(mm::deserialize))

/** One role per page. The longest ability (Fortune Teller) still fits on one page. */
private fun rolePage(r: Role) = "<bold>${r.label}</bold>\n<dark_gray>${r.type.name.lowercase()}</dark_gray>\n\n${r.ability}"

fun roleBook() = book(ROLES_BOOK, Role.entries.map(::rolePage))

/** Seat numbers, 12 per page (a page holds about 14 lines). */
fun Game.seatBook(dead: Set<Seat> = emptySet()) = book(SEAT_BOOK, seats.mapIndexed { i, s ->
    val line = "${i + 1}. ${s.name}"
    if (s in dead) "<st>$line</st>" else line
}.chunked(12).map { it.joinToString("\n") })

/** The Demon's bluffs, one per page, in the order given. */
fun bluffBook(bluffs: Collection<Role>) = book(BLUFFS_BOOK, bluffs.map(::rolePage))
