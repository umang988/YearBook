package com.bdaycal.app.domain

import android.provider.ContactsContract.CommonDataKinds.Event
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.ContactDate
import com.bdaycal.app.data.ContactsImport
import com.bdaycal.app.data.Face
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.reminders.eveningRemindersFor
import com.bdaycal.app.reminders.hasEveningNudge
import com.bdaycal.app.reminders.remindersFor
import com.bdaycal.app.ui.edit.EditState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

// Robolectric because reminder text formats dates with android.text.format.DateFormat.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BirthdayMathTest {
    private val today = LocalDate.of(2026, 12, 10)
    private fun b(
        name: String, m: Int, d: Int, y: Int? = null, id: Long = 0,
        kind: Kind = Kind.BIRTHDAY, label: String = "", favorite: Favorite = Favorite.NONE,
    ) = Birthday(id = id, name = name, month = m, day = d, year = y, kind = kind, label = label, favorite = favorite)

    @Test fun ordinals() {
        assertEquals(
            listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "101st", "111th"),
            listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 101, 111).map(::ordinal),
        )
    }

    @Test fun describesEachKind() {
        val dec13 = LocalDate.of(2026, 12, 13)
        val day = dec13.longDay()
        assertEquals("Turns 31 on $day", b("Priya", 12, 13, 1995).describe(dec13, today))
        assertEquals(day, b("Priya", 12, 13).describe(dec13, today))
        assertEquals("5th marriage anniversary on $day", b("R & P", 12, 13, 2021, kind = Kind.MARRIAGE).describe(dec13, today))
        assertEquals("Death anniversary on $day", b("Dadaji", 12, 13, kind = Kind.DEATH).describe(dec13, today))
        assertEquals(
            "6 years since Graduation on $day",
            b("Asha", 12, 13, 2020, kind = Kind.OTHER, label = "Graduation").describe(dec13, today),
        )
        assertEquals("1 year since Housewarming today", b("Us", 12, 10, 2025, kind = Kind.OTHER, label = "Housewarming").describe(today, today))
        assertEquals("3rd engagement anniversary today", b("A", 12, 10, 2023, kind = Kind.ENGAGEMENT).describe(today, today))
        val dec1 = LocalDate.of(2026, 12, 1)
        assertEquals("Turned 36 on ${dec1.longDay()}", b("A", 12, 1, 1990).describe(dec1, today))
        assertEquals("21st death anniversary on ${dec1.longDay()}", b("A", 12, 1, 2005, kind = Kind.DEATH).describe(dec1, today))
    }

    @Test fun remindersSpeakForEachKind() {
        val people = listOf(
            b("Rahul & Priya", 12, 10, 2021, id = 1, kind = Kind.MARRIAGE),
            b("Dadaji", 12, 10, 2016, id = 2, kind = Kind.DEATH),
            b("Asha", 12, 11, 2020, id = 3, kind = Kind.OTHER, label = "Graduation"),
            b("Dev", 12, 11, id = 4, kind = Kind.ENGAGEMENT),
        )
        val msgs = remindersFor(people, today, ReminderSettings(daysBefore = setOf(1)))
        assertEquals(listOf(2L, 1L, 3L, 4L), msgs.map { it.birthdayId })
        assertEquals("Remembering Dadaji today", msgs[0].title)
        assertEquals("10th death anniversary.", msgs[0].text)
        assertEquals("Rahul & Priya's marriage anniversary is today", msgs[1].title)
        assertEquals("Send Rahul & Priya your wishes.", msgs[1].text)
        assertEquals("Asha's Graduation is tomorrow", msgs[2].title)
        assertEquals("6 years since Graduation on ${LocalDate.of(2026, 12, 11).longDay()}.", msgs[2].text)
        assertEquals("Dev's engagement anniversary is tomorrow", msgs[3].title)
    }

    @Test fun contactEventsMapToKinds() {
        assertEquals(Kind.BIRTHDAY to "", ContactsImport.kindFor(Event.TYPE_BIRTHDAY, null))
        assertEquals(Kind.MARRIAGE to "", ContactsImport.kindFor(Event.TYPE_ANNIVERSARY, null))
        assertEquals(Kind.OTHER to "Graduation", ContactsImport.kindFor(Event.TYPE_CUSTOM, " Graduation "))
        assertNull(ContactsImport.kindFor(Event.TYPE_CUSTOM, "  "))
        assertNull(ContactsImport.kindFor(Event.TYPE_OTHER, null))
    }

    @Test fun importKeepsDifferentKindsOnTheSameDay() {
        val existing = listOf(b("Rahul", 2, 14))
        val found = listOf(b("Rahul", 2, 14, kind = Kind.MARRIAGE), b("rahul", 2, 14))
        assertEquals(listOf(Kind.MARRIAGE), ContactsImport.newOnly(found, existing).map { it.kind })
    }

    @Test fun todayCountsAsZeroDays() {
        val u = b("A", 12, 10, 1990).next(today)
        assertEquals(0, u.daysUntil)
        assertEquals(36, u.years)
        assertEquals(today, u.date)
    }

    @Test fun passedBirthdayRollsToNextYear() {
        val u = b("A", 12, 9, 1990).next(today)
        assertEquals(LocalDate.of(2027, 12, 9), u.date)
        assertEquals(364, u.daysUntil)
        assertEquals(37, u.years)
    }

    @Test fun leapDayFallsOnFeb28InCommonYears() {
        val u = b("Leap", 2, 29, 1996).next(today)
        assertEquals(LocalDate.of(2027, 2, 28), u.date)
        val leapYear = b("Leap", 2, 29).next(LocalDate.of(2028, 1, 1))
        assertEquals(LocalDate.of(2028, 2, 29), leapYear.date)
    }

    @Test fun unknownYearHasNoAge() {
        assertNull(b("A", 1, 1).next(today).years)
    }

    @Test fun listIsSoonestFirstThenByName() {
        val list = upcomingList(listOf(b("zed", 12, 11), b("Amy", 12, 11), b("Bo", 12, 10)), today)
        assertEquals(listOf("Bo", "Amy", "zed"), list.map { it.birthday.name })
    }

    @Test fun calendarPlacesLeapBirthdaysOn28thInCommonYears() {
        val byDay = birthdaysByDay(listOf(b("Leap", 2, 29)), YearMonth.of(2027, 2))
        assertEquals(setOf(28), byDay.keys)
    }

    @Test fun validation() {
        assertNull(validateDate(2, 29, 1996, today))
        assertEquals("1995 had no 29 February.", validateDate(2, 29, 1995, today))
        assertEquals("The year can't be in the future.", validateDate(1, 1, 2030, today))
        assertEquals("That date hasn't happened yet.", validateDate(12, 25, 2026, today))
        assertNull(validateDate(12, 25, null, today))
    }

    @Test fun initialsHandleOneOrManyWords() {
        assertEquals("PS", initials("Priya  Sharma"))
        assertEquals("M", initials("mia"))
        assertEquals("AC", initials("Ana de la Cruz"))
        assertEquals("?", initials("  "))
    }

    @Test fun parsesContactDates() {
        assertEquals(ContactDate(12, 14, 1995), ContactsImport.parse("1995-12-14"))
        assertEquals(ContactDate(12, 14, null), ContactsImport.parse("--12-14"))
        assertEquals(ContactDate(3, 5, 1988), ContactsImport.parse("19880305"))
        assertEquals(ContactDate(3, 5, null), ContactsImport.parse("1604-03-05"))
        assertEquals(ContactDate(7, 1, 2000), ContactsImport.parse("2000-07-01T00:00:00Z"))
        assertNull(ContactsImport.parse("2000-13-01"))
        assertNull(ContactsImport.parse("someday"))
    }

    @Test fun importSkipsPeopleAlreadySaved() {
        val existing = listOf(b("Priya Sharma", 12, 13))
        val found = listOf(b("priya sharma ", 12, 13), b("Arjun", 1, 2), b("Arjun", 1, 2))
        assertEquals(listOf("Arjun"), ContactsImport.newOnly(found, existing).map { it.name })
    }

    @Test fun remindersOnTheDayAndAhead() {
        val people = listOf(
            b("Neha Gupta", 12, 10, 1994, id = 1),
            b("Priya", 12, 11, id = 2),
            b("Arjun", 12, 13, id = 3),
            b("Mia", 12, 17, id = 4),
        )
        val msgs = remindersFor(people, today, ReminderSettings(daysBefore = setOf(1, 7)))
        assertEquals(listOf(1L, 2L, 4L), msgs.map { it.birthdayId })
        assertEquals("Neha Gupta turns 32 today", msgs[0].title)
        assertEquals("Priya's birthday is tomorrow", msgs[1].title)
        assertEquals("Mia's birthday is in 7 days", msgs[2].title)
        assertTrue(remindersFor(people, today, ReminderSettings(enabled = false)).isEmpty())
    }

    @Test fun couplesGetTheirOwnFaces() {
        // An everyday face moves to the same place in the wedding or engagement set, and back.
        assertEquals(Face.KISS, Face.HAPPY.forKind(Kind.MARRIAGE))
        assertEquals(Face.STARRY, Face.HAPPY.forKind(Kind.ENGAGEMENT))
        assertEquals(Face.STARRY, Face.KISS.forKind(Kind.ENGAGEMENT))
        assertEquals(Face.HAPPY, Face.KISS.forKind(Kind.BIRTHDAY))
        Kind.entries.forEach { k -> Face.entries.forEach { f -> assertTrue("$f for $k", f.forKind(k) in Face.setFor(k)) } }
        assertEquals(Face.entries.toSet(), (Face.Everyday + Face.Wedding + Face.Engagement).toSet())

        // A couple saved with an everyday face is drawn with a wedding one.
        val couple = Birthday(name = "A & B", month = 1, day = 1, kind = Kind.MARRIAGE, face = Face.LOVE)
        assertEquals(Face.HUG, couple.faceOrDefault)
        // Rows saved without a face keep the everyday face their name has always given them.
        assertTrue(b("Priya", 1, 1).faceOrDefault in Face.Everyday)
        assertTrue(b("Rahul & Priya", 1, 1, kind = Kind.ENGAGEMENT).faceOrDefault in Face.Engagement)
    }

    @Test fun newFormsStartWithARandomFaceAndColour() {
        val forms = (1..40).map { EditState.fresh(12, Random(it)) }
        assertTrue(forms.map { it.face }.toSet().size > 3)
        assertTrue(forms.map { it.colorIndex }.toSet().size > 3)
        assertTrue(forms.all { it.face in Face.Everyday && it.colorIndex in 0 until AVATAR_COLOR_COUNT })

        // Switching to a wedding swaps in a wedding face; switching back restores the first pick.
        val first = forms.first()
        val wedding = first.withKind(Kind.MARRIAGE)
        assertTrue(wedding.face in Face.Wedding)
        assertEquals(first.face, wedding.withKind(Kind.BIRTHDAY).face)
        assertEquals(wedding.face, wedding.toBirthday().face)
    }

    @Test fun heartsThenStarsComeFirstOnASharedDay() {
        val list = upcomingList(
            listOf(
                b("Amy", 12, 11), b("Bea", 12, 11, favorite = Favorite.STAR), b("zed", 12, 11, favorite = Favorite.HEART),
                b("Bo", 12, 10), b("Cy", 12, 10, favorite = Favorite.STAR),
            ),
            today,
        )
        assertEquals(listOf("Cy", "Bo", "zed", "Bea", "Amy"), list.map { it.birthday.name })
        val byDay = birthdaysByDay(
            listOf(b("Amy", 12, 11), b("Bea", 12, 11, favorite = Favorite.STAR), b("zed", 12, 11, favorite = Favorite.HEART)),
            YearMonth.of(2026, 12),
        )
        assertEquals(listOf("zed", "Bea", "Amy"), byDay[11]!!.map { it.name })
    }

    @Test fun favouritesGetAPartyInTheNotification() {
        val people = listOf(
            b("Neha Gupta", 12, 10, 1994, id = 1, favorite = Favorite.HEART),
            b("Rahul & Priya", 12, 10, 2019, id = 2, kind = Kind.MARRIAGE),
            b("Dadaji", 12, 10, 2016, id = 3, kind = Kind.DEATH, favorite = Favorite.HEART),
            b("Priya", 12, 11, id = 4, favorite = Favorite.HEART),
            b("Sam", 12, 10, id = 5, favorite = Favorite.STAR),
        )
        val msgs = remindersFor(people, today, ReminderSettings(daysBefore = setOf(1))).associateBy { it.birthdayId }
        assertEquals("Neha Gupta turns 32 today! 🎉💖", msgs[1]!!.title)
        assertEquals("One of your heart friends! Send Neha lots of love.", msgs[1]!!.text)
        assertTrue(msgs[1]!!.urgent)
        // Not a favourite: unchanged.
        assertEquals("Send Rahul & Priya your wishes.", msgs[2]!!.text)
        // A remembrance stays quiet, even for a heart friend, but still comes on the louder channel.
        assertEquals("Remembering Dadaji today", msgs[3]!!.title)
        assertTrue(msgs[3]!!.urgent)
        assertEquals("Priya's birthday is tomorrow 💖", msgs[4]!!.title)
        // A star friend gets the party, on the ordinary channel.
        assertEquals("Sam's birthday is today! 🎉🌟", msgs[5]!!.title)
        assertEquals("One of your star friends! Send Sam your wishes.", msgs[5]!!.text)
        assertTrue(!msgs[5]!!.urgent)
    }

    @Test fun heartFriendsAreRemindedWhateverTheSettings() {
        val people = listOf(
            b("Heart", 12, 17, id = 1, favorite = Favorite.HEART), // in 7 days
            b("Star", 12, 17, id = 2, favorite = Favorite.STAR),
            b("Plain", 12, 17, id = 3),
            b("Heart3", 12, 13, id = 4, favorite = Favorite.HEART), // in 3 days
            b("Heart2", 12, 12, id = 5, favorite = Favorite.HEART), // in 2 days: no reminder
        )
        // Reminders off: only heart friends, a week and 3 days ahead.
        val off = remindersFor(people, today, ReminderSettings(enabled = false))
        assertEquals(listOf(4L, 1L), off.map { it.birthdayId })
        // Reminders on with no heads-ups: still the same for heart friends.
        assertEquals(listOf(4L, 1L), remindersFor(people, today, ReminderSettings(daysBefore = emptySet())).map { it.birthdayId })
        // A week ahead asked for: everyone due in 7 days, hearts first.
        assertEquals(listOf(4L, 1L, 2L, 3L), remindersFor(people, today, ReminderSettings(daysBefore = setOf(7))).map { it.birthdayId })
    }

    @Test fun heartFriendsGetAnEveningNudge() {
        val people = listOf(
            b("Neha Gupta", 12, 10, id = 1, favorite = Favorite.HEART),
            b("Rahul & Priya", 12, 10, id = 2, kind = Kind.MARRIAGE, favorite = Favorite.HEART),
            b("Sara", 12, 10, id = 3, kind = Kind.OTHER, label = "Graduation", favorite = Favorite.HEART),
            b("Dadaji", 12, 10, id = 4, kind = Kind.DEATH, favorite = Favorite.HEART),
            b("Sam", 12, 10, id = 5, favorite = Favorite.STAR),
            b("Priya", 12, 11, id = 6, favorite = Favorite.HEART),
        )
        val msgs = eveningRemindersFor(people, today)
        assertEquals(listOf(1L, 2L, 3L), msgs.map { it.birthdayId })
        assertEquals("Have you wished Neha yet? 💖", msgs[0].title)
        assertEquals("It's their birthday today. There's still time.", msgs[0].text)
        assertEquals("Have you wished Rahul & Priya yet? 💖", msgs[1].title)
        assertEquals("It's their marriage anniversary today. There's still time.", msgs[1].text)
        assertEquals("Have you messaged Sara yet? 💖", msgs[2].title)
        assertTrue(msgs.all { it.urgent && it.daysUntil == 0 })
        // No evening nudge when the morning reminder is already late.
        assertTrue(hasEveningNudge(ReminderSettings(hour = 9)))
        assertTrue(!hasEveningNudge(ReminderSettings(hour = 17)))
    }

    @Test fun editingKeepsTheFavourite() {
        val loved = Birthday(id = 5, name = "Priya", month = 12, day = 13, favorite = Favorite.STAR)
        assertEquals(Favorite.STAR, EditState.from(loved).copy(name = "Priya S").toBirthday().favorite)
        assertEquals(Favorite.NONE, EditState.fresh(12).toBirthday().favorite)
        // Stored codes never move: 1 was "favourite" before stars, and stays a heart.
        assertEquals(listOf(0, 1, 2), listOf(Favorite.NONE, Favorite.HEART, Favorite.STAR).map { it.code })
        assertEquals(Favorite.HEART, Favorite.of(1))
        assertEquals(Favorite.NONE, Favorite.of(9))
    }
}
