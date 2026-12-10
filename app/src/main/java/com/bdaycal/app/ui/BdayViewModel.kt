package com.bdaycal.app.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bdaycal.app.BdayApp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.ContactsImport
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.data.ThemeMode
import com.bdaycal.app.domain.Upcoming
import com.bdaycal.app.domain.upcomingList
import com.bdaycal.app.reminders.Notifications
import com.bdaycal.app.reminders.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class BdayViewModel(app: Application) : AndroidViewModel(app) {
    private val bday = app as BdayApp
    private val dao = bday.database.birthdays()
    private val settings = bday.settings

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _notificationsAllowed = MutableStateFlow(Notifications.canPost(app))
    val notificationsAllowed: StateFlow<Boolean> = _notificationsAllowed.asStateFlow()

    /** Null until the database has answered, so the UI doesn't flash the empty state. */
    val birthdays: StateFlow<List<Birthday>?> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val upcoming: StateFlow<List<Upcoming>?> =
        combine(birthdays, _today) { list, today -> list?.let { upcomingList(it, today) } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val reminders: StateFlow<ReminderSettings> = settings.reminders

    val theme: StateFlow<ThemeMode> = settings.theme

    fun setTheme(mode: ThemeMode) = settings.setTheme(mode)

    init {
        // Roll the countdowns over at midnight even if the app stays open.
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
                delay(Duration.between(now, midnight).toMillis() + 500)
                _today.value = LocalDate.now()
            }
        }
    }

    /** Called on resume: the date may have rolled over, or notifications been switched on in Settings. */
    fun refresh() {
        _today.value = LocalDate.now()
        _notificationsAllowed.value = Notifications.canPost(getApplication())
    }

    suspend fun load(id: Long): Birthday? = dao.get(id)

    fun save(birthday: Birthday) {
        viewModelScope.launch { dao.save(birthday) }
    }

    /** Stars, hearts or clears someone without touching the rest of their row. */
    fun setFavorite(birthday: Birthday, favorite: Favorite) {
        viewModelScope.launch { dao.setFavorite(birthday.id, favorite) }
    }

    private val _lastDeleted = MutableStateFlow<Birthday?>(null)

    /** The entry deleted last, until Home has offered to undo it. */
    val lastDeleted: StateFlow<Birthday?> = _lastDeleted.asStateFlow()

    fun delete(birthday: Birthday) {
        _lastDeleted.value = birthday
        viewModelScope.launch { dao.delete(birthday) }
    }

    fun undoOffered(birthday: Birthday) {
        _lastDeleted.compareAndSet(birthday, null)
    }

    fun restore(birthday: Birthday) = save(birthday)

    fun updateReminders(transform: (ReminderSettings) -> ReminderSettings) {
        settings.update(transform)
        ReminderScheduler.schedule(getApplication())
    }

    fun importFromContacts(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val found = ContactsImport.read(getApplication())
            val fresh = ContactsImport.newOnly(found, dao.getAll())
            if (fresh.isNotEmpty()) dao.insertAll(fresh)
            onDone(fresh.size)
        }
    }

    val askedForNotifications: Boolean get() = settings.askedForNotifications

    fun markAskedForNotifications() {
        settings.askedForNotifications = true
    }

    /** Android 13+ needs a runtime prompt; ask once, the first time there is something to remind about. */
    fun shouldAutoAskForNotifications(): Boolean =
        Build.VERSION.SDK_INT >= 33 && !settings.askedForNotifications && !Notifications.canPost(getApplication())
}
