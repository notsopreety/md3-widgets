package dev.md3.widgets.people

import dev.md3.widgets.engine.*
import dev.md3.widgets.photo.Photos

/* Someone to call or to write to with one tap. */

private val WHO = Setting.Contact("contact", "Contact")
private val DOES = choice("does", "A tap", "call", "call" to "Calls", "message" to "Writes", group = "Behaviour")

private fun contact(id: String, name: String, width: Float, height: Float, own: List<Setting>, flow: Flow = Flow.SPREAD, draw: Pen.(Contact?, Person) -> Unit) =
    WidgetSpec(id, name, width = width, height = height, own = listOf(WHO) + own, pace = Pace.DAY, opens = Opens.APP, flow = flow) {
        val chosen = Contact.of(set.text("contact"))
        draw(chosen, chosen?.let { Person(it.name, Photos.load(context, it.photo), it.number) } ?: Person(if (placed) "Choose" else "Mia Larsen", null, ""))
    }

private fun Pen.reach(chosen: Contact?, does: String, x: Float, y: Float, w: Float, h: Float) = when {
    set.choice("tap") == "none" -> Unit
    chosen == null || set.choice("tap") == Action.SETTINGS -> zone(x, y, w, h, Action(Action.SETTINGS), "Choose a contact")
    does == "message" -> zone(x, y, w, h, Action(Action.MESSAGE, chosen.number), "Write to ${chosen.name}")
    else -> zone(x, y, w, h, Action(Action.DIAL, chosen.number), "Call ${chosen.name}")
}

/** The face, name and two buttons. */
val ContactCard = contact("contact_card", "Contact", 240f, 240f, own = emptyList()) { chosen, person ->
    card(Rounding.VERY_LARGE)
    face(person, 18f, 18f, 96f)
    val style = fit(person.name, Type(26f, 700, 100, 100), 204f, 40f, 16f)
    text(elide(person.name, style, 204f), style, colors.text, 20f, 124f)
    reach(chosen, "call", 0f, 0f, 240f, 164f)
    button(14f, 170f, 122f, 56f, Sym.call, "Call", colors.accent, colors.onAccent, null, right = JOINED)
    reach(chosen, "call", 14f, 170f, 122f, 56f)
    button(140f, 170f, 86f, 56f, Sym.sms, "", colors.pillFill, colors.onPillFill, null, left = JOINED, right = 28f)
    reach(chosen, "message", 140f, 170f, 86f, 56f)
}

/** The face in a shape. */
val ContactShape = contact(
    "contact_shape", "Contact in a shape", 240f, 240f, flow = Flow.WHOLE, own = listOf(
        choice(
            "plate", "Shape", "Cookie12Sided", "Cookie12Sided" to "12-sided cookie", "Cookie7Sided" to "7-sided cookie", "Clover8Leaf" to "8-leaf clover",
            "Flower" to "Flower", "Sunny" to "Sunny", "Arch" to "Arch", "Circle" to "Circle",
        ),
        DOES,
    ),
) { chosen, person ->
    val outline = placed(Shapes.unit(set.choice("plate")), 0f, 0f, 240f)
    masked(outline) {
        path(outline, colors.accent)
        if (person.photo != null) image(person.photo, 0f, 0f, 240f, 240f)
        else center(initials(person), Type(92f, 700, 100, 100), colors.onAccent, cx, cy)
    }
    val writes = set.choice("does") == "message"
    circle(198f, 198f, 40f, colors.card)
    badge("Cookie9Sided", 164f, 164f, 68f, colors.pillFill, if (writes) Sym.sms else Sym.call, 32f, colors.onPillFill)
    reach(chosen, set.choice("does"), 0f, 0f, 240f, 240f)
}

/** The face and name on a pill. */
val ContactPill = contact("contact_pill", "Contact pill", 240f, 120f, own = listOf(DOES)) { chosen, person ->
    card(60f)
    val size = minOf(92f, 92 * ease.kx)
    face(person, 60 - size / 2, 60 - size / 2, size)
    val name = person.name.substringBefore(' ')
    val style = fit(name, Type(26f, 700, 100, 100), 112f, 50f, 14f)
    val small = Type(15f, 500, 100, 100)
    val top = 60 - (style.height + small.height) / 2
    text(elide(name, style, 112f), style, colors.text, 118f, top)
    text(if (set.choice("does") == "message") "Message" else "Call", small, colors.accent, 118f, top + style.height)
    reach(chosen, set.choice("does"), 0f, 0f, 240f, 120f)
}
