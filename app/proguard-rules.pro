# Room, Compose and AndroidX ship their own consumer rules.
# Keep receivers referenced only from the manifest (R8 already does this, kept here for clarity).
-keep class com.bdaycal.app.reminders.** extends android.content.BroadcastReceiver
