package com.bdaycal.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

/** What a yearly date commemorates. Stored by name, so never rename an entry. */
enum class Kind(
    /** On the type picker. */
    val label: String,
    /** In sentences: "5th marriage anniversary", "New death anniversary". */
    val noun: String,
) {
    BIRTHDAY("Birthday", "birthday"),
    MARRIAGE("Marriage", "marriage anniversary"),
    ENGAGEMENT("Engagement", "engagement anniversary"),
    DEATH("Death anniversary", "death anniversary"),
    OTHER("Other", "occasion");

    /** Confetti and party hats belong to happy occasions only. */
    val celebratory: Boolean get() = this == BIRTHDAY || this == MARRIAGE || this == ENGAGEMENT
}

/**
 * How close someone is. Stored as a number in the `favorite` column (0 used to mean no, 1 yes),
 * so the numbers are fixed: never change one. People hearted before stars existed stay hearts.
 */
enum class Favorite(val code: Int, val label: String) {
    NONE(0, "Not a favourite"),
    /** Never forgotten: reminded ahead and twice on the day, even with reminders off. */
    HEART(1, "Heart friend"),
    /** Stands out in the lists and gets a starry party on the day. */
    STAR(2, "Star friend");

    val isFavorite: Boolean get() = this != NONE

    /** Hearts before stars before everyone else, on a shared day. */
    val rank: Int get() = when (this) {
        HEART -> 0
        STAR -> 1
        NONE -> 2
    }

    companion object {
        fun of(code: Int): Favorite = entries.firstOrNull { it.code == code } ?: NONE
    }
}

class Converters {
    @TypeConverter fun favoriteToCode(f: Favorite): Int = f.code
    @TypeConverter fun codeToFavorite(code: Int): Favorite = Favorite.of(code)
}

/**
 * The little face drawn on someone's avatar. Stored by name, so never rename an entry.
 * Weddings and engagements have their own six faces; everything else uses the everyday ones.
 */
enum class Face(val label: String) {
    // Everyday: birthdays and other occasions.
    SWEET("Sweet"),
    HAPPY("Happy"),
    WINK("Wink"),
    LASHES("Lashes"),
    GRIN("Grin"),
    LOVE("In love"),

    // Weddings.
    BRIDE("Bride"),
    KISS("Kiss"),
    GROOM("Groom"),
    HEART_EYES("Heart eyes"),
    HAPPY_TEARS("Happy tears"),
    HUG("Hugging a heart"),

    // Engagements.
    RING("Ring"),
    STARRY("Starry eyes"),
    SPARKLE("Sparkly eyes"),
    SWOON("Swooning"),
    GASP("Gasp"),
    SHY("Shy");

    /**
     * This face in [kind]'s set: itself if it belongs there, otherwise the face at the same place.
     * That is how a couple saved with an everyday face gets a wedding one, and how a face carries
     * over when the kind changes in the form.
     */
    fun forKind(kind: Kind): Face {
        val set = setFor(kind)
        return if (this in set) this else set[SETS.first { this in it }.indexOf(this)]
    }

    companion object {
        val Everyday = listOf(SWEET, HAPPY, WINK, LASHES, GRIN, LOVE)
        val Wedding = listOf(BRIDE, KISS, GROOM, HEART_EYES, HAPPY_TEARS, HUG)
        val Engagement = listOf(RING, STARRY, SPARKLE, SWOON, GASP, SHY)
        private val SETS = listOf(Everyday, Wedding, Engagement)

        /** The faces to choose from for [kind]. A remembrance draws a flower, but keeps an everyday face. */
        fun setFor(kind: Kind): List<Face> = when (kind) {
            Kind.MARRIAGE -> Wedding
            Kind.ENGAGEMENT -> Engagement
            else -> Everyday
        }
    }
}

/**
 * One yearly date for a person or a couple: a birthday, an anniversary, a remembrance.
 * (Named Birthday because that's where the app started; the table keeps its name too.)
 * The year is optional: without it we can count down but not count the years.
 */
@Entity(tableName = "birthdays")
data class Birthday(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 1..12 */
    val month: Int,
    /** 1..31 */
    val day: Int,
    /** Year of birth, of the wedding, of passing: whatever [kind] counts from. */
    val year: Int? = null,
    val note: String = "",
    /** Index into the avatar palette. */
    val colorIndex: Int = 0,
    @ColumnInfo(defaultValue = "BIRTHDAY") val kind: Kind = Kind.BIRTHDAY,
    /** The occasion's own name when [kind] is OTHER, such as "Graduation". */
    @ColumnInfo(defaultValue = "") val label: String = "",
    /** The avatar's face. Null for rows saved before faces existed: those get one picked from the name. */
    val face: Face? = null,
    /** A star or heart friend: highlighted in every list, kept in the Favourites list, celebrated harder on the day. */
    @ColumnInfo(defaultValue = "0") val favorite: Favorite = Favorite.NONE,
)

@Dao
interface BirthdayDao {
    @Query("SELECT * FROM birthdays ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Birthday>>

    @Query("SELECT * FROM birthdays")
    suspend fun getAll(): List<Birthday>

    @Query("SELECT * FROM birthdays WHERE id = :id")
    suspend fun get(id: Long): Birthday?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(birthday: Birthday): Long

    @Insert
    suspend fun insertAll(birthdays: List<Birthday>)

    @Query("UPDATE birthdays SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Favorite)

    @Delete
    suspend fun delete(birthday: Birthday)
}

@Database(
    entities = [Birthday::class],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        // 2: kind and label. Existing rows become birthdays.
        AutoMigration(from = 1, to = 2),
        // 3: face. Existing rows keep null and get a face from their name.
        AutoMigration(from = 2, to = 3),
        // 4: favorite. Nobody is a favourite until hearted. Later 0/1 became the Favorite codes, same column.
        AutoMigration(from = 3, to = 4),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun birthdays(): BirthdayDao

    companion object {
        fun open(context: Context, name: String = "birthdays.db"): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).build()
    }
}
