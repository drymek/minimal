package com.minimal.launcher.apps

import android.content.ComponentName
import android.os.UserHandle

/** Component + profile. The package alone is ambiguous when an app exists in both personal and work profiles. */
data class AppKey(val component: ComponentName, val user: UserHandle) {
    val stableId: String get() = "${component.flattenToString()}#${user.hashCode()}"
}

data class AppEntry(
    val key: AppKey,
    val label: String,
    val isWorkProfile: Boolean,
) {
    val searchKey: String = searchKey(label)
    val letter: Char = letterOf(searchKey)
    val packageName: String get() = key.component.packageName
}
