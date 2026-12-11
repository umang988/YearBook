package com.bdaycal.app

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.data.Release
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.data.ThemeMode
import com.bdaycal.app.domain.upcomingList
import com.bdaycal.app.ui.MainScaffold
import com.bdaycal.app.ui.Tab
import com.bdaycal.app.ui.calendar.CalendarContent
import com.bdaycal.app.ui.detail.DetailContent
import com.bdaycal.app.ui.edit.EditForm
import com.bdaycal.app.ui.edit.EditState
import com.bdaycal.app.ui.home.UpcomingContent
import com.bdaycal.app.ui.settings.SettingsContent
import com.bdaycal.app.ui.settings.UpdateState
import com.bdaycal.app.ui.theme.BirthdaysTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * Every screen must open on narrow phones too: many ship at 360dp wide (OnePlus, Samsung),
 * and a bigger "Display size" setting narrows any phone further. Tests at 320dp cover that.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi", application = Application::class)
class NarrowScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 10)
    private val people = listOf(
        // A favourite, so the heart stickers and the hearted card are checked at narrow widths too.
        Birthday(id = 1, name = "Priya Sharma", month = 12, day = 13, year = 1995, colorIndex = 5, favorite = Favorite.HEART),
        Birthday(id = 3, name = "Rahul & Priya", month = 12, day = 18, year = 2019, colorIndex = 3, kind = Kind.MARRIAGE, favorite = Favorite.STAR),
        Birthday(id = 2, name = "Alexandria Montgomery-Fitzgerald", month = 1, day = 2, year = 2016, colorIndex = 0, kind = Kind.DEATH),
    )

    @Before fun locale() = Locale.setDefault(Locale.Builder().setLanguage("en").setRegion("IN").build())

    private fun snap(name: String, content: @Composable () -> Unit) {
        rule.setContent { BirthdaysTheme(darkTheme = false) { content() } }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun NewForm(kind: Kind = Kind.BIRTHDAY) {
        var s by remember { mutableStateOf(EditState(month = 12, kind = kind)) }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    /** With a new version on offer, so the pink update box and its notes are laid out at narrow widths too. */
    @Composable
    private fun Settings() = SettingsContent(
        ReminderSettings(daysBefore = setOf(1)), theme = ThemeMode.SYSTEM, notificationsAllowed = true, version = "1.7",
        snackbar = remember { SnackbarHostState() }, onBack = {}, onChange = {}, onTheme = {},
        onAllowNotifications = {}, onImport = {},
        update = UpdateState.Available(
            Release("12.10.3", "https://example.invalid/birthdays-12.10.3.apk", 1_900_000, "- The notes written on the version's GitHub release show here.\n- Up to eight lines of them."),
        ),
    )

    @Test fun add() = snap("narrow360_add") { NewForm() }

    @Test fun addRemembrance() = snap("narrow360_add_remembrance") { NewForm(Kind.DEATH) }

    @Test fun detail() = snap("narrow360_detail") {
        DetailContent(upcomingList(people, today).first(), {}, {}, {})
    }

    @Test fun settings() = snap("narrow360_settings") { Settings() }

    @Test fun home() = snap("narrow360_home") {
        MainScaffold(Tab.Upcoming, {}, {}, remember { SnackbarHostState() }) {
            UpcomingContent(
                items = upcomingList(people, today), today = today, notificationsAllowed = true,
                playConfetti = false, onConfettiDone = {}, onOpen = {}, onAdd = {},
                onImport = {}, onAllowNotifications = {}, onSettings = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    @Config(qualifiers = "w320dp-h720dp-xxhdpi")
    @Test fun add320() = snap("narrow320_add") { NewForm() }

    @Config(qualifiers = "w320dp-h720dp-xxhdpi")
    @Test fun detail320() = snap("narrow320_detail") {
        DetailContent(upcomingList(people, today).first { it.birthday.kind == Kind.DEATH }, {}, {}, {})
    }

    @Config(qualifiers = "w320dp-h720dp-xxhdpi")
    @Test fun settings320() = snap("narrow320_settings") { Settings() }

    // Tall enough to show App updates at the bottom.
    @Config(qualifiers = "w320dp-h1320dp-xxhdpi")
    @Test fun settingsUpdate320() = snap("narrow320_settings_update") { Settings() }

    @Config(qualifiers = "w320dp-h720dp-xxhdpi")
    @Test fun calendar320() = snap("narrow320_calendar") {
        MainScaffold(Tab.Calendar, {}, {}, remember { SnackbarHostState() }) {
            CalendarContent(people, today, {}, Modifier.fillMaxSize())
        }
    }

    @Config(qualifiers = "w320dp-h720dp-xxhdpi")
    @Test fun home320() = snap("narrow320_home") {
        MainScaffold(Tab.Upcoming, {}, {}, remember { SnackbarHostState() }) {
            UpcomingContent(
                items = upcomingList(people, today), today = today, notificationsAllowed = true,
                playConfetti = false, onConfettiDone = {}, onOpen = {}, onAdd = {},
                onImport = {}, onAllowNotifications = {}, onSettings = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
