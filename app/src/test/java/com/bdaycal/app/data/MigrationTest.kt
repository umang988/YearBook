package com.bdaycal.app.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Builds the database exactly as version 1 of the app left it on a phone (from the exported schema),
 * then opens it the way the app does, so Room runs its migrations and checks the result.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MigrationTest {
    private val name = "migration-test.db"
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createVersion1() {
        val schema = JSONObject(File("schemas/com.bdaycal.app.data.AppDatabase/1.json").readText())
            .getJSONObject("database")
        val file = context.getDatabasePath(name).apply { parentFile!!.mkdirs(); delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL(
                "INSERT INTO birthdays (id, name, month, day, year, note, colorIndex) " +
                    "VALUES (7, 'Priya Sharma', 12, 13, 1995, 'Loves pottery', 5)",
            )
            db.version = 1
        }
    }

    @Test fun version1BirthdaysSurviveTheMigrations() = runBlocking {
        createVersion1()
        val db = AppDatabase.open(context, name)
        try {
            val all = db.birthdays().getAll()
            assertEquals(1, all.size)
            val b = all.single()
            assertEquals("Priya Sharma", b.name)
            assertEquals(1995, b.year)
            assertEquals("Loves pottery", b.note)
            assertEquals(Kind.BIRTHDAY, b.kind)
            assertEquals("", b.label)
            assertEquals(null, b.face)
            assertEquals(Favorite.NONE, b.favorite)

            // And the new columns take new kinds.
            db.birthdays().save(Birthday(name = "Dadaji", month = 3, day = 2, kind = Kind.DEATH))
            assertEquals(setOf(Kind.BIRTHDAY, Kind.DEATH), db.birthdays().getAll().map { it.kind }.toSet())

            // And faces, from version 3.
            db.birthdays().save(b.copy(face = Face.WINK))
            assertEquals(Face.WINK, db.birthdays().get(7)?.face)

            // And favourites, from version 4: 1 (hearted before stars existed) reads as a heart, 2 as a star.
            db.openHelper.writableDatabase.execSQL("UPDATE birthdays SET favorite = 1 WHERE id = 7")
            assertEquals(Favorite.HEART, db.birthdays().get(7)?.favorite)
            db.birthdays().setFavorite(7, Favorite.STAR)
            assertEquals(Favorite.STAR, db.birthdays().get(7)?.favorite)
            db.openHelper.readableDatabase.query("SELECT favorite FROM birthdays WHERE id = 7").use { c ->
                c.moveToFirst()
                assertEquals(2, c.getInt(0))
            }
            assertEquals(Face.WINK, db.birthdays().get(7)?.face)
        } finally {
            db.close()
        }
    }
}
