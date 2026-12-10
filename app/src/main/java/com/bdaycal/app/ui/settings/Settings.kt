package com.bdaycal.app.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.data.ThemeMode
import com.bdaycal.app.ui.components.Bar
import com.bdaycal.app.ui.components.BoxLabel
import com.bdaycal.app.ui.components.ChoiceChip
import com.bdaycal.app.ui.components.CloudTitle
import com.bdaycal.app.ui.components.Doodle
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.HeartIcon
import com.bdaycal.app.ui.components.NotebookPage
import com.bdaycal.app.ui.components.PaperSnackbarHost
import com.bdaycal.app.ui.components.RoundButton
import com.bdaycal.app.ui.components.WonkyPillShape
import com.bdaycal.app.ui.components.WonkyShape
import com.bdaycal.app.ui.components.softShadow
import com.bdaycal.app.ui.components.squishSelect
import com.bdaycal.app.ui.components.squishToggle
import com.bdaycal.app.ui.theme.DarkPaper
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LightPaper
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Paper
import com.bdaycal.app.ui.theme.Type
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val leadOptions = listOf(1 to "The day before", 3 to "3 days before", 7 to "A week before")

private val SettingsDoodles = listOf(
    Doodle(star = true, x = 20.dp, y = 118.dp, size = 16.dp, rotation = -8f),
    Doodle(star = false, x = 22.dp, y = 132.dp, size = 18.dp, rotation = 10f, fromRight = true),
    Doodle(star = false, x = 8.dp, y = 520.dp, size = 16.dp, rotation = -12f),
    Doodle(star = true, x = 10.dp, y = 640.dp, size = 14.dp, fromRight = true),
)

@Composable
fun SettingsContent(
    settings: ReminderSettings,
    theme: ThemeMode,
    notificationsAllowed: Boolean,
    version: String,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onChange: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onAllowNotifications: () -> Unit,
    onImport: () -> Unit,
) {
    val paper = LocalPaper.current
    var pickTime by remember { mutableStateOf(false) }
    val time = LocalTime.of(settings.hour, settings.minute)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    NotebookPage(
        SettingsDoodles,
        overlay = { PaperSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp)) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                CloudTitle(
                    "Settings",
                    Modifier.align(Alignment.TopCenter).padding(horizontal = 44.dp),
                    style = Type.cloud.copy(fontSize = 25.sp),
                    minWidth = 210.dp,
                    height = 88.dp,
                )
                RoundButton("Back", seed = 51f, onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                    Drawn.Back(paper.label)
                }
            }

            if (!notificationsAllowed) {
                Section("Notifications are blocked") {
                    Bar(seed = 77f, color = androidx.compose.ui.graphics.Color(0xFFFCE39A), minHeight = 60.dp, onClick = onAllowNotifications) {
                        Spacer(Modifier.width(14.dp))
                        Drawn.Bell(on = false, stroke = Kawaii.CardInk)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Reminders can't reach you. Tap to allow notifications.",
                            style = Type.line,
                            color = Kawaii.CardInk,
                            modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                    }
                }
            }

            Section("Reminders") {
                Bar(
                    seed = 31f,
                    minHeight = 60.dp,
                    modifier = Modifier.squishToggle(settings.enabled) { on -> onChange { it.copy(enabled = on) } },
                ) {
                    Spacer(Modifier.width(14.dp))
                    Drawn.Bell(on = settings.enabled, stroke = paper.label)
                    Spacer(Modifier.width(12.dp))
                    Text("A notification on the day", style = Type.field, color = paper.barInk, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = paper.sheet,
                            checkedTrackColor = paper.label,
                            checkedBorderColor = paper.label,
                            uncheckedThumbColor = Kawaii.Star,
                            uncheckedTrackColor = paper.sheet,
                            uncheckedBorderColor = Kawaii.Star,
                        ),
                    )
                    Spacer(Modifier.width(14.dp))
                }
                Row(
                    Modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeartIcon(filled = true, stroke = paper.label, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Heart friends are always reminded, even with this off: a week, 3 days and a day ahead, then twice on the day.",
                        style = Type.small,
                        color = paper.ink.copy(alpha = 0.8f),
                    )
                }
            }

            Section("Time") {
                Bar(
                    seed = 32f,
                    minHeight = 52.dp,
                    onClick = if (settings.enabled) ({ pickTime = true }) else null,
                    onClickLabel = "Change the reminder time",
                    modifier = Modifier.alpha(if (settings.enabled) 1f else 0.5f),
                ) {
                    Spacer(Modifier.width(14.dp))
                    Drawn.Clock(hands = paper.sheet)
                    Spacer(Modifier.width(12.dp))
                    Text(time, style = Type.field, color = paper.barInk, modifier = Modifier.weight(1f))
                    Text("Change", style = Type.label, color = paper.label)
                    Spacer(Modifier.width(16.dp))
                }
            }

            Section("Also remind me") {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    leadOptions.forEachIndexed { i, (days, label) ->
                        val on = days in settings.daysBefore
                        ChoiceChip(
                            label, on, seed = i * 4.7f + 2f, toggle = true, enabled = settings.enabled,
                            onClick = {
                                onChange { s -> s.copy(daysBefore = if (on) s.daysBefore - days else s.daysBefore + days) }
                            },
                        )
                    }
                }
            }

            Section("Theme") {
                ThemeChoices(theme, onTheme)
            }

            Section("Contacts") {
                Bar(seed = 33f, minHeight = 60.dp, onClick = onImport) {
                    Spacer(Modifier.width(14.dp))
                    Drawn.Contacts()
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text("Import from contacts", style = Type.name, color = paper.barInk)
                        Text(
                            "Adds birthdays and anniversaries saved in your phone's contacts. Ones already here are skipped.",
                            style = Type.line,
                            color = paper.barSoft,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                }
            }

            Section("About", top = 22.dp) {
                Text("Birthdays $version", style = Type.body, color = paper.ink, textAlign = TextAlign.Center)
            }
        }
    }

    if (pickTime) {
        val context = LocalContext.current
        val state = rememberTimePickerState(
            initialHour = settings.hour,
            initialMinute = settings.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { pickTime = false },
            containerColor = paper.sheet,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Reminder time", style = Type.name.copy(fontSize = 20.sp), color = paper.ink) },
            text = { ReminderTimePicker(state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onChange { it.copy(hour = state.hour, minute = state.minute) }
                        pickTime = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = paper.label),
                ) { Text("Set time", style = Type.button) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pickTime = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = paper.label),
                ) { Text("Cancel", style = Type.button) }
            },
        )
    }
}

private val themeChoices = listOf(
    ThemeMode.LIGHT to "Light",
    ThemeMode.DARK to "Dark",
    ThemeMode.SYSTEM to "Match phone",
)

/** Three hand-cut tiles, each holding a tiny notebook page in that theme. */
@Composable
private fun ThemeChoices(mode: ThemeMode, onPick: (ThemeMode) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        themeChoices.forEachIndexed { i, (choice, label) ->
            ThemeTile(
                label,
                selected = mode == choice,
                seed = 61f + i * 3.3f,
                onClick = { onPick(choice) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                when (choice) {
                    ThemeMode.LIGHT -> MiniNotebook(LightPaper)
                    ThemeMode.DARK -> MiniNotebook(DarkPaper)
                    ThemeMode.SYSTEM -> Box {
                        MiniNotebook(LightPaper)
                        MiniNotebook(DarkPaper, Modifier.clip(LowerRightHalf))
                    }
                }
            }
        }
    }
}

/** Everything below the diagonal from top right to bottom left. */
private val LowerRightHalf = GenericShape { size, _ ->
    moveTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun ThemeTile(
    text: String,
    selected: Boolean,
    seed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyShape(seed) }
    Column(
        modifier
            .squishSelect(selected, onClick = onClick)
            .background(if (selected) Kawaii.Cloud else paper.bar, shape)
            .then(if (selected) Modifier.border(2.dp, paper.label, shape) else Modifier)
            .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        preview()
        Spacer(Modifier.height(8.dp))
        Text(
            text,
            style = Type.label.copy(fontSize = 14.sp),
            color = if (selected) Kawaii.CardInk else paper.barInk,
            textAlign = TextAlign.Center,
        )
    }
}

/** The home screen in miniature: pink cloud, big card and two lavender boxes on a sheet of grid paper. */
@Composable
private fun MiniNotebook(paper: Paper, modifier: Modifier = Modifier) {
    val page = RoundedCornerShape(10.dp)
    val sheet = RoundedCornerShape(2.dp)
    Box(
        modifier
            .clearAndSetSemantics {}
            .size(60.dp, 80.dp)
            .background(paper.page, page)
            .border(1.dp, paper.label.copy(alpha = 0.25f), page),
    ) {
        Column(
            Modifier
                .padding(start = 6.dp, end = 5.dp, top = 6.dp, bottom = 14.dp)
                .fillMaxSize()
                .softShadow(sheet, paper.pageShadow, (-2).dp, 2.dp, 2.dp)
                .clip(sheet)
                .drawBehind {
                    drawRect(paper.sheet)
                    val step = 7.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawRect(paper.grid, Offset(x, 0f), Size(1f, size.height))
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawRect(paper.grid, Offset(0f, y), Size(size.width, 1f))
                        y += step
                    }
                }
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(24.dp, 8.dp).background(Kawaii.Cloud, remember { WonkyPillShape(5f) }))
            Spacer(Modifier.height(4.dp))
            Box(Modifier.size(40.dp, 13.dp).background(Kawaii.Card, RoundedCornerShape(3.dp)))
            repeat(2) { k ->
                Spacer(Modifier.height(if (k == 0) 4.dp else 3.dp))
                Box(Modifier.size(12.dp, 2.dp).background(paper.label, CircleShape))
                Spacer(Modifier.height(1.5.dp))
                Box(Modifier.size(38.dp, 7.dp).background(paper.bar, remember(k) { WonkyPillShape(8f + k) }))
            }
        }
        // The tab bar with its pink + button.
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
                .size(46.dp, 8.dp)
                .background(paper.sheet, CircleShape)
                .padding(1.5.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(Modifier.size(5.dp).background(Kawaii.Cloud, CircleShape))
        }
    }
}

/** A lilac heading over its box. */
@Composable
private fun Section(title: String, top: Dp = 18.dp, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = top), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxLabel(title, Modifier.semantics { heading() })
        Spacer(Modifier.height(6.dp))
        content()
    }
}

/**
 * M3's TimePicker sets its hour and minute digits in typography.displayLarge and sizes their boxes
 * in dp, so scope a picker-sized style that doesn't grow with the system font scale, and the notebook's colours.
 */
@Composable
internal fun ReminderTimePicker(state: TimePickerState) {
    val paper = LocalPaper.current
    val type = MaterialTheme.typography
    val digits = with(LocalDensity.current) {
        type.displayLarge.copy(fontSize = 50.dp.toSp(), lineHeight = 58.dp.toSp(), letterSpacing = 0.sp)
    }
    MaterialTheme(typography = type.copy(displayLarge = digits)) {
        TimePicker(
            state = state,
            colors = TimePickerDefaults.colors(
                clockDialColor = paper.bar,
                clockDialSelectedContentColor = paper.sheet,
                clockDialUnselectedContentColor = paper.barInk,
                selectorColor = paper.label,
                containerColor = paper.sheet,
                periodSelectorBorderColor = Kawaii.Star,
                periodSelectorSelectedContainerColor = Kawaii.Cloud,
                periodSelectorUnselectedContainerColor = paper.sheet,
                periodSelectorSelectedContentColor = Kawaii.CardInk,
                periodSelectorUnselectedContentColor = paper.ink,
                timeSelectorSelectedContainerColor = Kawaii.Cloud,
                timeSelectorUnselectedContainerColor = paper.bar,
                timeSelectorSelectedContentColor = Kawaii.CardInk,
                timeSelectorUnselectedContentColor = paper.barInk,
            ),
        )
    }
}
