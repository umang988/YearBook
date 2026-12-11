package com.bdaycal.app

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Face
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.data.Release
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.data.ThemeMode
import com.bdaycal.app.domain.upcomingList
import com.bdaycal.app.ui.MainScaffold
import com.bdaycal.app.ui.Tab
import com.bdaycal.app.ui.calendar.CalendarContent
import com.bdaycal.app.ui.components.FaceAvatar
import com.bdaycal.app.ui.theme.avatarColor
import com.bdaycal.app.ui.detail.DetailContent
import com.bdaycal.app.ui.edit.EditForm
import com.bdaycal.app.ui.edit.EditState
import com.bdaycal.app.ui.home.UpcomingContent
import com.bdaycal.app.ui.settings.ReminderTimePicker
import com.bdaycal.app.ui.settings.SettingsContent
import com.bdaycal.app.ui.settings.UpdateState
import androidx.compose.material3.rememberTimePickerState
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

/** Renders each screen to build/screenshots so the design can be reviewed without a device. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", application = Application::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 10)
    private var id = 0L
    private fun b(
        name: String, m: Int, d: Int, y: Int?, color: Int, note: String = "",
        kind: Kind = Kind.BIRTHDAY, label: String = "", face: Face? = null, favorite: Favorite = Favorite.NONE,
    ) = Birthday(
        id = ++id, name = name, month = m, day = d, year = y, colorIndex = color, note = note,
        kind = kind, label = label, face = face, favorite = favorite,
    )

    private val people = listOf(
        b("Priya Sharma", 12, 13, 1995, 5, "Loves pottery. Ask about the trip to Lisbon.", face = Face.SWEET),
        b("Rahul & Priya", 12, 18, 2019, 3, kind = Kind.MARRIAGE, face = Face.HAPPY),
        b("Mia Fernandes", 12, 24, null, 2, face = Face.WINK),
        b("Nanaji", 1, 2, 2016, 0, "Light a diya by his photo.", kind = Kind.DEATH),
        b("Ananya Iyer", 1, 19, 2001, 4, face = Face.LASHES),
        b("Kabir & Zoya", 2, 14, 2024, 1, kind = Kind.ENGAGEMENT, face = Face.LOVE),
        b("Sara Khan", 3, 15, 2022, 0, kind = Kind.OTHER, label = "Graduation", face = Face.GRIN),
        b("Leo Martins", 4, 4, 2019, 6),
    )

    @Before fun locale() = Locale.setDefault(Locale.Builder().setLanguage("en").setRegion("IN").build())

    private fun snap(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        rule.setContent { BirthdaysTheme(darkTheme = dark) { content() } }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
        // Draw the window in software: captureToImage waits for a hardware frame Robolectric never produces.
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Home(list: List<Birthday>, allowed: Boolean = true, favouritesOnly: Boolean = false) {
        MainScaffold(Tab.Upcoming, {}, {}, remember { SnackbarHostState() }) {
            UpcomingContent(
                items = upcomingList(list, today), today = today, notificationsAllowed = allowed,
                playConfetti = true, onConfettiDone = {}, onOpen = {}, onAdd = {},
                onImport = {}, onAllowNotifications = {}, onSettings = {},
                modifier = Modifier.fillMaxSize(),
                favouritesOnly = favouritesOnly,
            )
        }
    }

    /** Priya (the next date) and Ananya are heart friends; Mia and Kabir & Zoya star friends. */
    private val loved = people.map {
        when (it.name) {
            "Priya Sharma", "Ananya Iyer" -> it.copy(favorite = Favorite.HEART)
            "Mia Fernandes", "Kabir & Zoya" -> it.copy(favorite = Favorite.STAR)
            else -> it
        }
    }

    /** The same, but Priya (the next date) is a star friend. */
    private val starred = loved.map { if (it.name == "Priya Sharma") it.copy(favorite = Favorite.STAR) else it }

    @Composable
    private fun Calendar() {
        MainScaffold(Tab.Calendar, {}, {}, remember { SnackbarHostState() }) {
            CalendarContent(people, today, {}, Modifier.fillMaxSize())
        }
    }

    @Test fun homeLight() = snap("01_home_light") { Home(people) }

    @Test fun homeDark() = snap("02_home_dark", dark = true) { Home(people) }

    @Test fun homeToday() {
        rule.mainClock.autoAdvance = false
        snap("03_home_today") { Home(people + b("Neha Gupta", 12, 10, 1994, 4), allowed = false) }
    }

    @Test fun calendarLight() = snap("04_calendar_light") { Calendar() }

    @Test fun calendarDark() = snap("05_calendar_dark", dark = true) { Calendar() }

    private val priyaForm = EditState(name = "Priya Sharma", month = 12, day = 13, yearText = "1995", colorIndex = 5)

    @Test fun edit() = snap("06_edit") {
        var s by remember { mutableStateOf(priyaForm) }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    @Test fun editDark() = snap("06b_edit_dark", dark = true) {
        var s by remember { mutableStateOf(priyaForm.copy(id = 1, note = "Loves pottery")) }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    @Test fun detail() = snap("07_detail") {
        DetailContent(upcomingList(people, today).first(), {}, {}, {})
    }

    @Test fun detailDark() = snap("07b_detail_dark", dark = true) {
        DetailContent(upcomingList(people, today).first(), {}, {}, {})
    }

    @Test fun empty() = snap("08_empty") { Home(emptyList()) }

    @Test fun homeRemembranceToday() {
        rule.mainClock.autoAdvance = false
        snap("10_home_remembrance") {
            Home(people + b("Dadaji", 12, 10, 2016, 4, kind = Kind.DEATH))
        }
    }

    @Test fun editOther() = snap("11_edit_other") {
        var s by remember {
            mutableStateOf(
                EditState(
                    name = "Sara Khan", month = 3, day = 15, yearText = "2022", colorIndex = 2,
                    kind = Kind.OTHER, label = "Graduation",
                ),
            )
        }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    @Test fun detailRemembrance() = snap("12_detail_remembrance") {
        DetailContent(upcomingList(people, today).first { it.birthday.kind == Kind.DEATH }, {}, {}, {})
    }

    @Test fun homeTodayDark() {
        rule.mainClock.autoAdvance = false
        snap("14_home_today_dark", dark = true) { Home(people + b("Neha Gupta", 12, 10, 1994, 4, face = Face.GRIN)) }
    }

    @Test fun settingsDark() = snap("15_settings_dark", dark = true) {
        SettingsContent(
            ReminderSettings(daysBefore = setOf(1)), theme = ThemeMode.DARK, notificationsAllowed = true, version = "1.0",
            snackbar = remember { SnackbarHostState() }, onBack = {}, onChange = {}, onTheme = {},
            onAllowNotifications = {}, onImport = {},
        )
    }

    @Test fun settings() = snap("09_settings") {
        SettingsContent(
            ReminderSettings(daysBefore = setOf(1, 7)), theme = ThemeMode.SYSTEM, notificationsAllowed = false, version = "1.0",
            snackbar = remember { SnackbarHostState() }, onBack = {}, onChange = {}, onTheme = {},
            onAllowNotifications = {}, onImport = {},
        )
    }

    // The dialog is its own window, so render the picker body directly.
    @Test fun timePicker() = snap("13_time_picker_dark", dark = true) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(24.dp)) {
                ReminderTimePicker(rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = false))
            }
        }
    }

    @Test fun editMarriage() = snap("16_edit_marriage") {
        var s by remember {
            mutableStateOf(EditState(name = "Rahul & Priya", month = 12, day = 18, yearText = "2019", colorIndex = 5).withKind(Kind.MARRIAGE))
        }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    @Test fun editEngagementDark() = snap("17_edit_engagement_dark", dark = true) {
        var s by remember {
            mutableStateOf(
                EditState(name = "Kabir & Zoya", month = 2, day = 14, yearText = "2024", colorIndex = 3, face = Face.HAPPY)
                    .withKind(Kind.ENGAGEMENT),
            )
        }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    /** Every face at the sizes the app draws them: form, list row, calendar cell. */
    @Test fun faceSheet() = snap("18_face_sheet") {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Everyday" to Face.Everyday, "Wedding" to Face.Wedding, "Engagement" to Face.Engagement).forEach { (title, faces) ->
                    Text(title)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        faces.forEachIndexed { i, f ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FaceAvatar(f, avatarColor(i), 58.dp, seed = i * 1.7f)
                                FaceAvatar(f, avatarColor(i + 3), 42.dp, seed = i * 1.3f)
                                FaceAvatar(f, avatarColor(i + 5), 17.dp, seed = i * 1.1f)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun homeTodayWedding() {
        rule.mainClock.autoAdvance = false
        snap("19_home_today_wedding") { Home(people + b("Arjun & Meera", 12, 10, 2020, 1, kind = Kind.MARRIAGE, face = Face.BRIDE)) }
    }

    // ---- Favourites

    @Test fun homeFavourites() = snap("20_home_favourites") { Home(loved) }

    @Test fun homeFavouritesDark() = snap("21_home_favourites_dark", dark = true) { Home(loved) }

    @Test fun homeFavouritesOnly() = snap("22_home_favourites_only") { Home(loved, favouritesOnly = true) }

    @Test fun homeNoFavourites() = snap("23_home_no_favourites") { Home(people, favouritesOnly = true) }

    @Test fun homeTodayFavourite() {
        rule.mainClock.autoAdvance = false
        snap("24_home_today_favourite") { Home(loved + b("Neha Gupta", 12, 10, 1994, 4, face = Face.GRIN, favorite = Favorite.HEART)) }
    }

    @Test fun homeTodayFavouriteDark() {
        rule.mainClock.autoAdvance = false
        snap("24b_home_today_favourite_dark", dark = true) {
            Home(loved + b("Neha Gupta", 12, 10, 1994, 4, face = Face.GRIN, favorite = Favorite.HEART))
        }
    }

    @Test fun detailFavourite() = snap("25_detail_favourite") {
        DetailContent(upcomingList(loved, today).first(), {}, {}, {})
    }

    @Test fun detailTodayFavouriteDark() {
        rule.mainClock.autoAdvance = false
        snap("26_detail_today_favourite_dark", dark = true) {
            DetailContent(upcomingList(listOf(b("Neha Gupta", 12, 10, 1994, 4, face = Face.GRIN, favorite = Favorite.HEART)), today).first(), {}, {}, {})
        }
    }

    @Test fun calendarFavourites() = snap("27_calendar_favourites") {
        MainScaffold(Tab.Calendar, {}, {}, remember { SnackbarHostState() }) {
            CalendarContent(loved, today, {}, Modifier.fillMaxSize())
        }
    }

    @Test fun editFavourite() = snap("28_edit_favourite") {
        var s by remember { mutableStateOf(priyaForm.copy(id = 1, favorite = Favorite.HEART)) }
        EditForm(s, today, { s = it }, {}, {}, {})
    }

    // ---- Star friends

    @Test fun homeStarNext() = snap("29_home_star_next") { Home(starred) }

    @Test fun homeTodayStar() {
        rule.mainClock.autoAdvance = false
        snap("30_home_today_star") { Home(starred + b("Neha Gupta", 12, 10, 1994, 4, face = Face.GRIN, favorite = Favorite.STAR)) }
    }

    @Test fun detailStarDark() = snap("31_detail_star_dark", dark = true) {
        DetailContent(upcomingList(starred, today).first(), {}, {}, {})
    }

    @Test fun calendarStarsAndHeartsDark() = snap("32_calendar_favourites_dark", dark = true) {
        MainScaffold(Tab.Calendar, {}, {}, remember { SnackbarHostState() }) {
            CalendarContent(loved, today, {}, Modifier.fillMaxSize())
        }
    }

    // App updates sits at the bottom of Settings, so these render the whole page.
    private val nextVersion = Release(
        "1.8", "https://example.invalid/birthdays-1.8.apk", 1_900_000,
        "- The notes written on the version's GitHub release show here.\n- Up to eight lines of them.",
    )

    @Composable
    private fun SettingsWithUpdate(update: UpdateState) = SettingsContent(
        ReminderSettings(daysBefore = setOf(1)), theme = ThemeMode.SYSTEM, notificationsAllowed = true, version = "1.7",
        snackbar = remember { SnackbarHostState() }, onBack = {}, onChange = {}, onTheme = {},
        onAllowNotifications = {}, onImport = {}, update = update,
    )

    @Config(qualifiers = "w400dp-h1180dp-xhdpi")
    @Test fun settingsUpdateAvailable() = snap("34_settings_update") { SettingsWithUpdate(UpdateState.Available(nextVersion)) }

    @Config(qualifiers = "w400dp-h1180dp-xhdpi")
    @Test fun settingsUpdateDownloadingDark() = snap("35_settings_update_downloading_dark", dark = true) {
        SettingsWithUpdate(UpdateState.Downloading(nextVersion, 0.42f))
    }

    @Config(qualifiers = "w400dp-h1180dp-xhdpi")
    @Test fun settingsUpdateFailed() = snap("36_settings_update_failed") {
        SettingsWithUpdate(
            UpdateState.Failed("Couldn't reach GitHub to look for a new version. Check the internet, then tap to try again."),
        )
    }

    @Test fun settingsHeartNote() = snap("33_settings_reminders_off") {
        SettingsContent(
            ReminderSettings(enabled = false), theme = ThemeMode.SYSTEM, notificationsAllowed = true, version = "1.0",
            snackbar = remember { SnackbarHostState() }, onBack = {}, onChange = {}, onTheme = {},
            onAllowNotifications = {}, onImport = {},
        )
    }
}
