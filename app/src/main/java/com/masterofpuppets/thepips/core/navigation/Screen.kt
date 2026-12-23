package com.masterofpuppets.thepips.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.graphics.vector.ImageVector
import com.masterofpuppets.thepips.R

sealed class Screen(
    val route: String,
    @StringRes val titleResId: Int,
    val icon: ImageVector
) {
    data object Dashboard : Screen(
        route = "dashboard",
        titleResId = R.string.title_dashboard,
        icon = Icons.Default.Home
    )

    data object Library : Screen(
        route = "library",
        titleResId = R.string.title_library,
        icon = Icons.AutoMirrored.Filled.List
    )

    data object Info : Screen(
        route = "info",
        titleResId = R.string.title_info,
        icon = Icons.Default.Info
    )
}

object EditorRoutes {
    const val ARG_PIP_ID = "pipId"
    const val ARG_SCHEDULE_ID = "scheduleId"

    const val PIP_EDITOR_PATTERN = "pip_editor?$ARG_PIP_ID={$ARG_PIP_ID}"
    const val SCHEDULE_EDITOR_PATTERN = "schedule_editor?$ARG_SCHEDULE_ID={$ARG_SCHEDULE_ID}"

    fun pipEditor(pipId: Long? = null): String =
        if (pipId != null) "pip_editor?$ARG_PIP_ID=$pipId" else "pip_editor"

    fun scheduleEditor(scheduleId: Long? = null): String =
        if (scheduleId != null) "schedule_editor?$ARG_SCHEDULE_ID=$scheduleId" else "schedule_editor"
}