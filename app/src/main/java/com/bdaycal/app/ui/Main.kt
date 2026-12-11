package com.bdaycal.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bdaycal.app.data.GitHubReleases
import com.bdaycal.app.data.installIntent
import com.bdaycal.app.ui.calendar.CalendarContent
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.NotebookPage
import com.bdaycal.app.ui.components.PaperSnackbarHost
import com.bdaycal.app.ui.components.WonkyPillShape
import com.bdaycal.app.ui.components.softShadow
import com.bdaycal.app.ui.components.squishClick
import com.bdaycal.app.ui.components.squishSelect
import com.bdaycal.app.ui.detail.DetailContent
import com.bdaycal.app.ui.edit.EditForm
import com.bdaycal.app.ui.edit.EditState
import com.bdaycal.app.ui.edit.EditStateSaver
import com.bdaycal.app.ui.home.UpcomingContent
import com.bdaycal.app.ui.settings.SettingsContent
import com.bdaycal.app.ui.settings.UpdateViewModel
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.fredoka
import kotlinx.coroutines.launch

enum class Tab { Upcoming, Calendar }

private fun NavController.back() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) popBackStack()
}

private fun NavController.go(route: String) = navigate(route) { launchSingleTop = true }

private const val DETAIL = "detail/{id}"

@Composable
fun BirthdaysApp(vm: BdayViewModel) {
    val nav = rememberNavController()
    val idArg = listOf(navArgument("id") { type = NavType.LongType })
    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeRoute(
                vm,
                onAdd = { nav.go("edit/0") },
                onOpen = { id -> nav.go("detail/$id") },
                onSettings = { nav.go("settings") },
            )
        }
        composable(DETAIL, arguments = idArg) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            DetailRoute(
                vm, id,
                onBack = { nav.back() },
                onEdit = { nav.go("edit/$id") },
                // Deleted here or elsewhere: leave, without popping whatever is on top by then.
                onGone = { nav.popBackStack(DETAIL, inclusive = true) },
            )
        }
        composable("edit/{id}", arguments = idArg) { entry ->
            EditRoute(
                vm, entry.arguments?.getLong("id") ?: 0L,
                onDone = { nav.back() },
                onDeleted = { nav.popBackStack("home", inclusive = false) },
            )
        }
        composable("settings") {
            SettingsRoute(vm, onBack = { nav.back() })
        }
    }
}

// ---- Home: two tabs on the notebook sheet, a tab bar under it, and undo for deletes.

@Composable
private fun HomeRoute(vm: BdayViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val birthdays by vm.birthdays.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val allowed by vm.notificationsAllowed.collectAsStateWithLifecycle()
    val deleted by vm.lastDeleted.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Upcoming) }
    var confettiPlayed by rememberSaveable { mutableStateOf(false) }
    var favouritesOnly by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notifications = rememberNotificationRequest(vm)
    val importContacts = rememberContactsImport(vm) { msg -> scope.launch { snackbar.showSnackbar(msg) } }

    // Ask for notifications once, right after the first birthday is saved: that's when reminders start to matter.
    val hasAny = birthdays?.isNotEmpty() == true
    LaunchedEffect(hasAny) { if (hasAny) notifications.askOnce() }

    // Something was deleted on the details or edit screen: offer to bring it back.
    LaunchedEffect(deleted) {
        val removed = deleted ?: return@LaunchedEffect
        val result = snackbar.showSnackbar("Deleted ${removed.name}", actionLabel = "Undo", duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) vm.restore(removed)
        vm.undoOffered(removed)
    }

    val list = upcoming ?: return

    MainScaffold(tab = tab, onTab = { tab = it }, onAdd = onAdd, snackbar = snackbar) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            label = "tab",
        ) { current ->
            when (current) {
                Tab.Upcoming -> UpcomingContent(
                    items = list,
                    today = today,
                    notificationsAllowed = allowed,
                    playConfetti = !confettiPlayed,
                    onConfettiDone = { confettiPlayed = true },
                    onOpen = { onOpen(it.birthday.id) },
                    onAdd = onAdd,
                    onImport = importContacts,
                    onAllowNotifications = notifications.ask,
                    onSettings = onSettings,
                    modifier = Modifier.fillMaxSize(),
                    favouritesOnly = favouritesOnly,
                    onFavouritesOnly = { favouritesOnly = it },
                )
                Tab.Calendar -> CalendarContent(
                    birthdays = birthdays.orEmpty(),
                    today = today,
                    onOpen = onOpen,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** The notebook sheet holds the tab's content; the tab bar and snackbars sit on the page below it. */
@Composable
fun MainScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    onAdd: () -> Unit,
    snackbar: SnackbarHostState,
    content: @Composable () -> Unit,
) {
    NotebookPage(
        doodles = emptyList(),
        reserveBottom = 88.dp,
        overlay = {
            PaperSnackbarHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp),
            )
            Dock(
                tab = tab, onTab = onTab, onAdd = onAdd,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
            )
        },
    ) { content() }
}

@Composable
private fun Dock(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val paper = LocalPaper.current
    val shape = remember { WonkyPillShape(31f) }
    val fab = remember { WonkyPillShape(33f) }
    Row(
        modifier
            .fillMaxWidth()
            .height(66.dp)
            .softShadow(shape, paper.navShadow, (-6).dp, 8.dp, 6.dp)
            .background(paper.sheet, shape)
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DockTab("Upcoming", tab == Tab.Upcoming, seed = 32f, Modifier.weight(1f), { onTab(Tab.Upcoming) }) { on ->
                Drawn.Cake(active = on, stroke = paper.label)
            }
            DockTab("Calendar", tab == Tab.Calendar, seed = 34f, Modifier.weight(1f), { onTab(Tab.Calendar) }) { on ->
                Drawn.Calendar(active = on, stroke = paper.label)
            }
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .squishClick(onClick = onAdd)
                .semantics { contentDescription = "Add a date" }
                .size(52.dp)
                .background(Kawaii.Cloud, fab),
            contentAlignment = Alignment.Center,
        ) { Drawn.Plus(Kawaii.CloudInk) }
    }
}

@Composable
private fun DockTab(
    label: String,
    selected: Boolean,
    seed: Float,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable (Boolean) -> Unit,
) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyPillShape(seed) }
    Row(
        modifier
            .squishSelect(selected, role = Role.Tab, onClick = onClick)
            .height(52.dp)
            .then(if (selected) Modifier.background(paper.bar, shape) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon(selected)
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            style = fredoka(16, 20),
            color = if (selected) paper.barInk else paper.label,
            maxLines = 1,
        )
    }
}

// ---- Details

@Composable
private fun DetailRoute(vm: BdayViewModel, id: Long, onBack: () -> Unit, onEdit: () -> Unit, onGone: () -> Unit) {
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val list = upcoming ?: return
    val item = list.firstOrNull { it.birthday.id == id }
    if (item == null) {
        LaunchedEffect(Unit) { onGone() }
        return
    }
    DetailContent(
        item = item,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = {
            vm.delete(item.birthday)
            onGone()
        },
        onFavorite = { vm.setFavorite(item.birthday, it) },
    )
}

// ---- Add / edit

@Composable
private fun EditRoute(vm: BdayViewModel, id: Long, onDone: () -> Unit, onDeleted: () -> Unit) {
    val today by vm.today.collectAsStateWithLifecycle()
    var state by rememberSaveable(stateSaver = EditStateSaver) { mutableStateOf(null) }

    LaunchedEffect(id) {
        if (state != null) return@LaunchedEffect
        state = if (id == 0L) EditState.fresh(month = today.monthValue)
        else vm.load(id)?.let(EditState::from)
        if (state == null) onDone()
    }

    val current = state ?: return
    EditForm(
        state = current,
        today = today,
        onChange = { state = it },
        onSave = {
            vm.save(current.toBirthday())
            onDone()
        },
        onBack = onDone,
        onDelete = {
            vm.delete(current.toBirthday())
            onDeleted()
        },
    )
}

// ---- Settings

@Composable
private fun SettingsRoute(vm: BdayViewModel, onBack: () -> Unit) {
    val settings by vm.reminders.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val allowed by vm.notificationsAllowed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notifications = rememberNotificationRequest(vm)
    val importContacts = rememberContactsImport(vm) { msg -> scope.launch { snackbar.showSnackbar(msg) } }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }
    // Looks on GitHub for a newer version each time Settings opens.
    val updates = viewModel {
        UpdateViewModel(GitHubReleases(context.applicationContext.cacheDir, userAgent = "Birthdays/$version"), version)
    }
    // A downloaded update goes straight to Android's installer, which asks before replacing the app.
    val apk = updates.install
    LaunchedEffect(apk) {
        if (apk == null) return@LaunchedEffect
        try {
            context.startActivity(installIntent(context, apk))
        } catch (_: ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar("This phone has no app that can install updates.") }
        }
        updates.installerOpened()
    }
    SettingsContent(
        settings = settings,
        theme = theme,
        notificationsAllowed = allowed,
        version = version,
        snackbar = snackbar,
        onBack = onBack,
        onChange = vm::updateReminders,
        onTheme = vm::setTheme,
        onAllowNotifications = notifications.ask,
        onImport = importContacts,
        update = updates.state,
        onUpdate = updates::onTap,
    )
}

// ---- Permissions

class NotificationRequest(val ask: () -> Unit, val askOnce: () -> Unit)

/**
 * [NotificationRequest.ask] prompts for the permission, or opens the system notification settings
 * once the user has said no for good (or notifications were switched off there).
 */
@Composable
private fun rememberNotificationRequest(vm: BdayViewModel): NotificationRequest {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    return remember(launcher, activity) {
        NotificationRequest(
            ask = {
                val needsPrompt = Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                val deniedForGood = vm.askedForNotifications && activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
                if (needsPrompt && !deniedForGood) {
                    vm.markAskedForNotifications()
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            },
            askOnce = {
                if (vm.shouldAutoAskForNotifications()) {
                    vm.markAskedForNotifications()
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
    }
}

@Composable
private fun rememberContactsImport(vm: BdayViewModel, onMessage: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val run = {
        vm.importFromContacts { n ->
            onMessage(
                when (n) {
                    0 -> "No new dates found in your contacts."
                    1 -> "Imported 1 date."
                    else -> "Imported $n dates."
                },
            )
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) run() else onMessage("Allow access to contacts to import their dates.")
    }
    return {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) run() else launcher.launch(Manifest.permission.READ_CONTACTS)
    }
}
