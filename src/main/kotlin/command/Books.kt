package command

import game.Game
import game.Role
import game.Seat
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.inventory.Book
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BookMeta
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.processing.CommandContainer

const val GRIMOIRE = "Grimoire" // the Storyteller's read-only view of every seat's true role and state
const val SEAT_BOOK = "Seats"
const val ROLES_BOOK = "Roles"
const val BLUFFS_BOOK = "Bluffs"
val BOOK_TITLES = setOf(SEAT_BOOK, ROLES_BOOK, BLUFFS_BOOK, GRIMOIRE)

// shortcut: books are matched by title, so a book a player signs as "Seats" also counts; tag it with a PDC key if that matters
val ItemStack?.bookTitle get() = if (this?.type != Material.WRITTEN_BOOK) null
    else (itemMeta as BookMeta).title()?.let(PlainTextComponentSerializer.plainText()::serialize)

const val CLOCK = "Day / Night"

/** The Storyteller's clock: right-click to switch between day and night. */
fun clockItem() = ItemStack.of(Material.CLOCK).apply { editMeta { it.customName(Component.text(CLOCK)) } }

// shortcut: matched by name like the books, so a renamed clock counts too; tag it with a PDC key if that matters
val ItemStack?.isClock get() = this?.type == Material.CLOCK &&
    itemMeta.customName()?.let(PlainTextComponentSerializer.plainText()::serialize) == CLOCK

fun Book.toItem() = ItemStack.of(Material.WRITTEN_BOOK).apply {
    editMeta(BookMeta::class.java) { it.title(title()); it.author(author()); it.pages(pages()) }
}

/** A book whose pages are MiniMessage strings. Use dark colours, because white and gray are unreadable on book paper. */
fun book(title: String, pages: List<String>) =
    Book.book(Component.text(title), Component.text("Storyteller"), pages.map(mm::deserialize))

/** One role per page. The longest ability (Fortune Teller) still fits on one page. */
private fun rolePage(r: Role) = "<bold>${r.label}</bold>\n<dark_gray>${r.type.name.lowercase()}</dark_gray>\n\n${r.ability}"

fun roleBook() = book(ROLES_BOOK, Role.entries.map(::rolePage))

/** One seat in the Storyteller's grimoire, numbered from 1. Dark colours so it reads in a book as well as in chat. */
fun Seat.grimoireLine(i: Int): String {
    val drunk = believes?.let { " (thinks ${it.label})" } ?: ""
    val state = if (alive) "" else if (ghostVote) " <dark_red>dead</dark_red>" else " <dark_red>dead, voted</dark_red>"
    val tokens = if (reminders.isEmpty()) "" else " <dark_aqua>$reminders</dark_aqua>"
    return "${i + 1}. $name: <gold>${role.label}</gold>$drunk$state$tokens"
}

/** The true state of every seat, as many seats per page as fit. */
fun Game.grimoire() = book(GRIMOIRE, bookPages(seats.mapIndexed { i, s -> s.grimoireLine(i) }))

// shortcut: assumes every glyph is 6px wide (19 per 114px row); bold or wide glyphs can still overflow, measure real widths if that bites
private const val ROW_CHARS = 19
private const val PAGE_ROWS = 14

/** How many rows [text] takes on a book page once the client word-wraps it. */
internal fun bookRows(text: String): Int {
    var rows = 1
    var col = 0
    for (word in text.split(' ')) {
        if (col > 0 && col + 1 + word.length > ROW_CHARS) { rows++; col = 0 }
        col += (if (col > 0) 1 else 0) + word.length
        while (col > ROW_CHARS) { rows++; col -= ROW_CHARS } // a word longer than a row is split mid-word
    }
    return rows
}

/** Packs MiniMessage [lines] onto pages without splitting a line across two pages. */
internal fun bookPages(lines: List<String>): List<String> {
    val pages = mutableListOf(mutableListOf<String>())
    var used = 0
    for (line in lines) {
        val rows = bookRows(mm.stripTags(line))
        if (used > 0 && used + rows > PAGE_ROWS) { pages += mutableListOf<String>(); used = 0 }
        pages.last() += line
        used += rows
    }
    return pages.map { it.joinToString("\n") }
}

/** Seat numbers, struck through for the dead. */
fun Game.seatBook(dead: Set<Seat> = emptySet()) = book(SEAT_BOOK, bookPages(seats.mapIndexed { i, s ->
    val line = "${i + 1}. ${s.name}"
    if (s in dead) "<st>$line</st>" else line
}))

/** The Demon's bluffs, one per page, in the order given. */
fun bluffBook(bluffs: Collection<Role>) = book(BLUFFS_BOOK, bluffs.map(::rolePage))

@Suppress("unused", "UnstableApiUsage")
@CommandContainer
class Books {
    @Command("botc book roles")
    fun roles(css: CommandSourceStack) = css.reply { css.player().openBook(roleBook()); "Opened the role book." }

    @Command("botc book roles give")
    fun rolesGive(css: CommandSourceStack) = css.reply { css.player().inventory.addItem(roleBook().toItem()); "Gave the role book." }

    @Command("botc book seats")
    fun seats(css: CommandSourceStack) = css.reply { css.player().openBook(game().seatBook()); "Opened the seat book." }

    @Command("botc book seats give")
    fun seatsGive(css: CommandSourceStack) = css.reply { css.player().inventory.addItem(game().seatBook().toItem()); "Gave the seat book." }
}
