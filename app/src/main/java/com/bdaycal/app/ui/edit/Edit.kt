package com.bdaycal.app.ui.edit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Face
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.domain.AVATAR_COLOR_COUNT
import com.bdaycal.app.domain.faceOrDefault
import com.bdaycal.app.domain.maxDaysIn
import com.bdaycal.app.domain.validateDate
import com.bdaycal.app.ui.components.Bar
import com.bdaycal.app.ui.components.BoxLabel
import com.bdaycal.app.ui.components.ChoiceChip
import com.bdaycal.app.ui.components.CloudTitle
import com.bdaycal.app.ui.components.Doodle
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.FaceAvatar
import com.bdaycal.app.ui.components.FriendPicker
import com.bdaycal.app.ui.components.NotebookPage
import com.bdaycal.app.ui.components.PillButton
import com.bdaycal.app.ui.components.RoundButton
import com.bdaycal.app.ui.components.WonkyPillShape
import com.bdaycal.app.ui.components.WonkyShape
import com.bdaycal.app.ui.components.blob
import com.bdaycal.app.ui.components.squishClick
import com.bdaycal.app.ui.components.squishSelect
import com.bdaycal.app.ui.theme.AvatarColorNames
import com.bdaycal.app.ui.theme.AvatarColorOrder
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import com.bdaycal.app.ui.theme.avatarColor
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.random.Random

@Immutable
data class EditState(
    val id: Long = 0,
    val name: String = "",
    val month: Int,
    val day: Int = 0,
    val yearText: String = "",
    val note: String = "",
    val colorIndex: Int = 5,
    val kind: Kind = Kind.BIRTHDAY,
    /** The occasion's name, for [Kind.OTHER]. */
    val label: String = "",
    /** Kept in the kind's set by [withKind]; read it through [shownFace]. */
    val face: Face = Face.SWEET,
    val favorite: Favorite = Favorite.NONE,
) {
    val isNew get() = id == 0L
    val year: Int? get() = yearText.trim().toIntOrNull()

    fun error(today: LocalDate): String? {
        if (yearText.isNotBlank() && year == null) return "Enter the year as four digits."
        return if (day == 0) null else validateDate(month, day, year, today)
    }

    fun canSave(today: LocalDate) =
        name.isNotBlank() && day != 0 && error(today) == null && (kind != Kind.OTHER || label.isNotBlank())

    /** A wedding or an engagement swaps in its own face, at the same place in the picker. */
    fun withKind(kind: Kind) = copy(kind = kind, face = face.forKind(kind))

    /** The face in the kind's set, even for a state built with a face from another set. */
    val shownFace: Face get() = face.forKind(kind)

    fun toBirthday() = Birthday(
        id = id, name = name.trim(), month = month, day = day, year = year,
        note = note.trim(), colorIndex = colorIndex, kind = kind,
        label = if (kind == Kind.OTHER) label.trim() else "",
        face = shownFace, favorite = favorite,
    )

    companion object {
        /** A blank birthday with a face and colour picked at random, so each new person starts different. */
        fun fresh(month: Int, random: Random = Random.Default) = EditState(
            month = month,
            colorIndex = random.nextInt(AVATAR_COLOR_COUNT),
            face = Face.Everyday.random(random),
        )

        fun from(b: Birthday) = EditState(
            id = b.id, name = b.name, month = b.month, day = b.day,
            yearText = b.year?.toString().orEmpty(), note = b.note,
            colorIndex = b.colorIndex, kind = b.kind, label = b.label,
            face = b.faceOrDefault, favorite = b.favorite,
        )
    }
}

val EditStateSaver = listSaver<EditState?, Any>(
    save = { s ->
        if (s == null) emptyList()
        else listOf(s.id, s.name, s.month, s.day, s.yearText, s.note, s.colorIndex, s.kind.name, s.label, s.face.name, s.favorite.name)
    },
    restore = { l ->
        if (l.isEmpty()) null
        else EditState(
            id = l[0] as Long, name = l[1] as String, month = l[2] as Int, day = l[3] as Int,
            yearText = l[4] as String, note = l[5] as String, colorIndex = l[6] as Int,
            kind = Kind.valueOf(l[7] as String), label = l[8] as String, face = Face.valueOf(l[9] as String),
            favorite = Favorite.valueOf(l[10] as String),
        )
    },
)

private val Kind.title: String
    get() = when (this) {
        Kind.BIRTHDAY -> "birthday"
        Kind.MARRIAGE, Kind.ENGAGEMENT -> "anniversary"
        Kind.DEATH -> "remembrance"
        Kind.OTHER -> "date"
    }

private val Kind.yearHint: String
    get() = when (this) {
        Kind.BIRTHDAY -> "The year of birth is optional. Add it to see their age."
        Kind.MARRIAGE -> "The year of the wedding is optional. Add it to count the years."
        Kind.ENGAGEMENT -> "The year of the engagement is optional. Add it to count the years."
        Kind.DEATH -> "The year they passed away is optional. Add it to count the years."
        Kind.OTHER -> "The year it started is optional. Add it to count the years."
    }

private val EditDoodles = listOf(
    Doodle(star = true, x = 14.dp, y = 120.dp, size = 18.dp, rotation = -8f),
    Doodle(star = false, x = 18.dp, y = 136.dp, size = 18.dp, rotation = 10f, fromRight = true),
    Doodle(star = false, x = 6.dp, y = 470.dp, size = 16.dp, rotation = -12f),
    Doodle(star = true, x = 6.dp, y = 560.dp, size = 16.dp, fromRight = true),
    Doodle(star = false, x = 160.dp, y = 782.dp, size = 16.dp),
)

@Composable
fun EditForm(
    state: EditState,
    today: LocalDate,
    onChange: (EditState) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    val paper = LocalPaper.current
    var confirmDelete by remember { mutableStateOf(false) }
    val error = state.error(today)
    val remembrance = state.kind == Kind.DEATH

    NotebookPage(EditDoodles, aboveKeyboard = true) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                CloudTitle(
                    (if (state.isNew) "New " else "Edit ") + state.kind.title,
                    Modifier.align(Alignment.TopCenter).padding(horizontal = 44.dp),
                    style = Type.cloud.copy(fontSize = 25.sp),
                    minWidth = 220.dp,
                    height = 88.dp,
                )
                RoundButton("Back", seed = 51f, onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                    Drawn.Back(paper.label)
                }
            }
            Spacer(Modifier.height(6.dp))
            FaceAvatar(
                if (remembrance) null else state.shownFace,
                if (remembrance) Kawaii.Remembrance else avatarColor(state.colorIndex),
                80.dp, seed = 1.3f, modifier = Modifier.rotate(-5f),
            )

            if (!remembrance) {
                BoxLabel("Pick a face", Modifier.padding(top = 12.dp, bottom = 6.dp))
                FacePicker(Face.setFor(state.kind), state.shownFace, avatarColor(state.colorIndex)) {
                    onChange(state.copy(face = it))
                }
                Spacer(Modifier.height(10.dp))
                ColorPicker(state.colorIndex) { onChange(state.copy(colorIndex = it)) }
            }

            BoxLabel("What is it?", Modifier.padding(top = 16.dp, bottom = 6.dp))
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Kind.entries.forEachIndexed { i, k ->
                    ChoiceChip(k.label, k == state.kind, seed = i * 5.3f + 3f, onClick = { onChange(state.withKind(k)) })
                }
            }

            BoxLabel("Favourite?", Modifier.padding(top = 16.dp, bottom = 6.dp))
            FriendPicker(state.favorite, { onChange(state.copy(favorite = it)) })

            if (state.kind == Kind.OTHER) {
                Labeled("Occasion") {
                    PaperField(
                        state.label, { onChange(state.copy(label = it)) }, seed = 16f, label = "Occasion", modifier = Modifier.fillMaxWidth(),
                        placeholder = "Graduation, housewarming…",
                        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    )
                }
            }
            Labeled("Name") {
                PaperField(
                    state.name, { onChange(state.copy(name = it)) }, seed = 11f, label = "Name", modifier = Modifier.fillMaxWidth(),
                    placeholder = if (state.kind == Kind.MARRIAGE || state.kind == Kind.ENGAGEMENT) "Rahul & Priya" else "Their name",
                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
            }

            Labeled("Date", top = 14.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperField(
                        if (state.day == 0) "" else "${state.day}",
                        { t -> onChange(state.copy(day = t.filter(Char::isDigit).take(2).toIntOrNull() ?: 0)) },
                        seed = 12f, label = "Day", placeholder = "Day",
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.width(62.dp),
                    )
                    MonthField(
                        state.month,
                        onMonth = { m -> onChange(state.copy(month = m, day = state.day.coerceAtMost(maxDaysIn(m)))) },
                        modifier = Modifier.weight(1f),
                    )
                    PaperField(
                        state.yearText,
                        { t -> onChange(state.copy(yearText = t.filter(Char::isDigit).take(4))) },
                        seed = 14f, label = "Year", placeholder = "Year",
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.width(82.dp),
                    )
                }
                Text(
                    error ?: state.kind.yearHint,
                    style = Type.small,
                    color = if (error != null) paper.error else paper.ink.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
                )
            }

            Labeled("Note", top = 12.dp) {
                PaperField(
                    state.note, { onChange(state.copy(note = it)) }, seed = 15f, label = "Note", modifier = Modifier.fillMaxWidth(),
                    placeholder = "Gift ideas, how you met…", singleLine = false,
                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }

            Spacer(Modifier.height(22.dp))
            PillButton(
                "Save", seed = 52f, onClick = onSave, enabled = state.canSave(today),
                modifier = Modifier.fillMaxWidth(),
            )
            if (!state.isNew) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .squishClick { confirmDelete = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Drawn.Trash(paper.label, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete", style = Type.button, color = paper.label)
                }
            }
        }
    }

    if (confirmDelete) {
        val what = if (state.kind == Kind.OTHER) state.label.trim().ifEmpty { "occasion" } else state.kind.noun
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = paper.sheet,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete ${state.name.trim()}'s $what?", style = Type.name.copy(fontSize = 20.sp), color = paper.ink) },
            text = { Text("It will be removed from your calendar and reminders.", style = Type.body, color = paper.ink) },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = paper.error),
                ) { Text("Delete", style = Type.button) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = paper.label),
                ) { Text("Keep", style = Type.button) }
            },
        )
    }
}

/** A lilac label over its field. */
@Composable
private fun Labeled(label: String, top: Dp = 16.dp, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = top), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxLabel(label)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

/** A text field cut out of lavender paper, typed in the middle. */
@Composable
private fun PaperField(
    value: String,
    onValueChange: (String) -> Unit,
    seed: Float,
    label: String,
    keyboard: KeyboardOptions,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyShape(seed) }
    val style = Type.field.copy(color = paper.barInk, textAlign = TextAlign.Center)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .background(paper.bar, shape)
            .semantics { contentDescription = label },
        textStyle = style,
        singleLine = singleLine,
        minLines = 1,
        maxLines = if (singleLine) 1 else 5,
        keyboardOptions = keyboard,
        cursorBrush = SolidColor(paper.label),
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    Text(placeholder, style = style.copy(color = paper.barSoft.copy(alpha = 0.6f)), maxLines = 1)
                }
                inner()
            }
        },
    )
}

/** The month, in a lavender box that opens a list of months. */
@Composable
private fun MonthField(month: Int, onMonth: (Int) -> Unit, modifier: Modifier = Modifier) {
    val paper = LocalPaper.current
    val locale = Locale.getDefault()
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Bar(seed = 13f, onClick = { open = true }, onClickLabel = "Choose the month") {
            Text(
                Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, locale),
                style = Type.field,
                color = paper.barInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = paper.sheet,
            shape = RoundedCornerShape(18.dp),
        ) {
            (1..12).forEach { m ->
                DropdownMenuItem(
                    text = {
                        Text(
                            Month.of(m).getDisplayName(TextStyle.FULL_STANDALONE, locale),
                            style = Type.field,
                            color = if (m == month) paper.label else paper.ink,
                        )
                    },
                    onClick = { onMonth(m); open = false },
                )
            }
        }
    }
}

/** The kind's six [faces] in hand-cut boxes, in the person's colour. The chosen one is pink with a lilac outline. */
@Composable
private fun FacePicker(faces: List<Face>, selected: Face, color: androidx.compose.ui.graphics.Color, onPick: (Face) -> Unit) {
    val paper = LocalPaper.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val n = faces.size
        val cell = min(44.dp, (maxWidth - 6.dp * (n - 1)) / n)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            faces.forEachIndexed { i, face ->
                val on = face == selected
                val shape = remember(i) { WonkyShape(i * 2.9f + 5f) }
                Box(
                    Modifier
                        .squishSelect(on) { onPick(face) }
                        .semantics { contentDescription = face.label }
                        .size(cell)
                        .background(if (on) Kawaii.Cloud else paper.bar, shape)
                        .then(if (on) Modifier.border(2.dp, paper.label, shape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    FaceAvatar(face, color, cell * 0.77f, seed = i * 1.7f)
                }
            }
        }
    }
}

/** Seven pastel blobs; the chosen one gets a hand-drawn lilac ring. */
@Composable
private fun ColorPicker(selected: Int, onPick: (Int) -> Unit) {
    val paper = LocalPaper.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val n = AvatarColorOrder.size
        val cell = min(38.dp, (maxWidth - 6.dp * (n - 1)) / n)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AvatarColorOrder.forEachIndexed { i, index ->
                val on = index == selected
                val ring = remember(i) { WonkyPillShape(i * 3.3f + 7f) }
                Box(
                    Modifier
                        .squishSelect(on) { onPick(index) }
                        .semantics { contentDescription = AvatarColorNames[index] }
                        .size(cell)
                        .then(if (on) Modifier.border(2.5.dp, paper.label, ring) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(cell * 0.78f)) { blob(i * 2.1f + 0.4f, avatarColor(index)) }
                }
            }
        }
    }
}
