package dev.md3.widgets.utility

import dev.md3.widgets.engine.*
import dev.md3.widgets.widget.Config

/* Something to read, and a name. */

private val FACTS = listOf(
    "A day on Venus is longer than its year.", "An octopus has three hearts.", "Botanically, bananas are berries and strawberries are not.",
    "In summer the Eiffel Tower can be some 15 cm taller than in winter.", "Wombats leave cube-shaped droppings.", "Scotland's national animal is the unicorn.",
    "Sunlight takes a little over eight minutes to reach the Earth.", "Sharks are older than trees.", "People were teaching in Oxford before the Aztecs founded their capital.",
    "Cleopatra lived closer in time to the Moon landing than to the building of the Great Pyramid.", "The shortest war in history, in 1896, was over in less than an hour.",
    "Sea otters sometimes hold paws while they sleep.", "Australia is wider than the Moon.", "Babies are born with more bones than adults have.",
    "Saturn is less dense than water.", "The largest desert on Earth is Antarctica.", "Russia spans eleven time zones.", "The dot over an i is called a tittle.",
    "Butterflies taste with their feet.", "A group of flamingos is called a flamboyance.", "The air around a bolt of lightning gets hotter than the surface of the Sun.",
    "Measured from its foot on the sea floor, Mauna Kea is taller than Mount Everest.", "Cats cannot taste sweetness.", "Hummingbirds can fly backwards.",
    "A pack of cards can be shuffled in more ways than there are atoms on Earth.", "The first computer mouse was made of wood.", "Some bamboo grows almost a metre in a day.",
    "The Pacific Ocean covers more area than all land together.", "Koalas have fingerprints that look much like ours.", "Neptune was found with mathematics before anyone saw it for what it was.",
)

private val PROVERBS = listOf(
    "Fall seven times, stand up eight.", "Little by little, a little becomes a lot.", "The best time to plant a tree was twenty years ago. The second best time is now.",
    "A smooth sea never made a skilled sailor.", "Many hands make light work.", "Where there is a will, there is a way.", "Still waters run deep.",
    "Fortune favours the bold.", "Well begun is half done.", "Slow and steady wins the race.", "Every cloud has a silver lining.", "Actions speak louder than words.",
    "Practice makes perfect.", "Rome was not built in a day.", "Better late than never.", "Constant dripping wears away the stone.", "He who asks is never lost.",
    "A journey of a thousand miles begins with a single step.", "Measure twice, cut once.", "After rain comes sunshine.", "Laughter is the best medicine.",
    "The early bird catches the worm.",
)

/** Old enough to belong to everyone, and with a known source. */
private val QUOTES = listOf(
    "Brevity is the soul of wit." to "William Shakespeare", "We know what we are, but know not what we may be." to "William Shakespeare",
    "We are such stuff as dreams are made on." to "William Shakespeare", "I think, therefore I am." to "René Descartes",
    "The unexamined life is not worth living." to "Socrates", "If I have seen further, it is by standing on the shoulders of giants." to "Isaac Newton",
    "The heart has its reasons, which reason knows nothing of." to "Blaise Pascal", "No man is an island, entire of itself." to "John Donne",
    "Hope is the thing with feathers that perches in the soul." to "Emily Dickinson", "Our life is frittered away by detail. Simplify, simplify." to "Henry David Thoreau",
    "To err is human, to forgive divine." to "Alexander Pope", "Chance favours only the prepared mind." to "Louis Pasteur",
    "A thing of beauty is a joy for ever." to "John Keats", "I am no bird; and no net ensnares me." to "Charlotte Brontë",
    "I’m not afraid of storms, for I’m learning how to sail my ship." to "Louisa May Alcott", "Adopt the pace of nature: her secret is patience." to "Ralph Waldo Emerson",
    "Well done is better than well said." to "Benjamin Franklin", "What we anticipate seldom occurs; what we least expected generally happens." to "Benjamin Disraeli",
)

/** Another one each day, and after each tap. */
private fun <T> Pen.pick(all: List<T>): T {
    val step = set.text("step").toIntOrNull() ?: 0
    zone(0f, 0f, width, height, put("step=${(step + 1) % 1000}"), "Another one")
    // A step that shares no divisor with the length goes round all of them.
    val stride = listOf(7, 11, 13).first { all.size % it != 0 }
    return all[((at.now.toLocalDate().toEpochDay() + step) * stride).mod(all.size)]
}

val Facts = tool("facts", "Did you know", 492f, own = listOf(hidden("step"))) {
    card(Rounding.VERY_LARGE)
    shape("Sunny", 350f, 14f, 128f, colors.pillFill)
    icon(Sym.lightbulb, 56f, colors.onPillFill, 414f, 78f, 1)
    text("Did you know?", Type(18f, 650, 100, 100), colors.accent, 26f, 22f)
    lines(fitted(pick(FACTS), Type(34f, 700, 95, 100), minOf(316f, 380 - 64 / ease.kx), 160f, 16f, 1.02f), colors.text, 26f, 58f, 1.02f)
}

val Proverb = tool("proverb", "Proverb", own = listOf(hidden("step"))) {
    card(Rounding.VERY_LARGE, tint(colors.accent))
    icon(Sym.format_quote, 54f, colors.onAccent, 42f, 38f, 1, 0.55f)
    lines(fitted(pick(PROVERBS), Type(30f, 650, 95, 100), 196f, 156f, 14f, 1.05f), colors.onAccent, 22f, 66f, 1.05f)
}

val QuoteOfTheDay = tool("quote_day", "Quote of the day", own = listOf(hidden("step"), toggle("author", "Who said it"))) {
    card(Rounding.VERY_LARGE)
    badge("Cookie9Sided", 16f, 16f, 60f, colors.accent, Sym.format_quote, 34f, colors.onAccent)
    val (words, author) = pick(QUOTES)
    val named = set.bool("author")
    lines(fitted(words, Type(28f, 650, 95, 100), 200f, if (named) 104f else 136f, 13f, 1.05f), colors.text, 20f, 86f, 1.05f)
    if (named) {
        val style = fit(author, Type(16f, 550, 100, 100), 178f, 1000f, 11f)
        rect(20f, 211f, 14f, 4f, 2f, colors.accent)
        text(author, style, colors.subtext, 42f, 213f, 0f, 0.5f)
    }
}

/** A lamp that hangs over a fact. */
val FactLamp = tool("facts_lamp", "Fact under a lamp", own = listOf(hidden("step"))) {
    card(Rounding.VERY_LARGE)
    rect(cx - 2, 0f, 4f, 30f, 0f, colors.subtext)
    still(cx, 58f) {
        for (i in -2..2) turned(i * 38f + 180, cx, 58f) { rect(cx - 2.5f, 12f, 5f, 13f, 2.5f, colors.accent) }
        turned(180f, cx, 54f) { icon(Sym.lightbulb, 62f, colors.accent, cx, 54f, 1) }
    }
    val (style, all) = fitted(pick(FACTS), Type(24f, 650, 95, 100), 204f, 110f, 13f, 1.05f)
    val step = style.height * 1.05f
    all.forEachIndexed { i, line -> center(line, style, colors.text, cx, 166 + (i - (all.size - 1) / 2f) * step) }
}

/** A name in large letters; the one from the settings unless it has its own. */
val NamePlate = WidgetSpec(
    "name_plate", "Name", width = 492f, height = 120f, pace = Pace.DAY, opens = Opens.APP,
    own = listOf(
        Setting.Input("name", "Name or text", "This widget"),
        choice("style", "Letters", "round", "round" to "Round", "wide" to "Wide", "slanted" to "Slanted", "mono" to "Typewriter"),
        toggle("plain", "Without a card", false), Setting.App("app", "App a tap opens"),
    ),
) {
    val bare = set.bool("plain")
    if (!bare) card(60f)
    val name = set.text("name").ifBlank { Config.name(context) }.ifBlank { "Hello" }
    val style = when (set.choice("style")) {
        "wide" -> Type(66f, 850, 150, 100)
        "slanted" -> Type(70f, 750, 100, 100, slnt = -10)
        "mono" -> mono(56f)
        else -> Type(72f, 800, 95, 100)
    }
    val room = if (bare) 480f else 372f
    val fitted = fit(name, style, room, 92f, 18f)
    if (!bare) {
        shape("Flower", 26f, 34f, 52f, colors.pillFill)
        shape("Cookie4Sided", 416f, 34f, 52f, colors.pillFill)
    }
    center(elide(name, fitted, room), fitted, colors.accent, cx, cy)
    val app = set.text("app")
    when {
        set.choice("tap") == "none" -> Unit
        app.isEmpty() || set.choice("tap") == Action.SETTINGS -> zone(0f, 0f, width, height, Action(Action.SETTINGS), name)
        else -> zone(0f, 0f, width, height, Action(Action.APP, app), name)
    }
}
