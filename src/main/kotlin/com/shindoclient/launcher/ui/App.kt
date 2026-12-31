package com.shindoclient.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shindoclient.launcher.ui.components.other.AppSidebar
import com.shindoclient.launcher.ui.components.shapes.AppGradient
import com.shindoclient.launcher.ui.pages.AboutPage
import com.shindoclient.launcher.ui.pages.HomePage
import com.shindoclient.launcher.ui.pages.SettingsPage
import com.shindoclient.launcher.ui.theme.AppTheme
import com.shindoclient.launcher.ui.types.AppPage
import com.shindoclient.launcher.update.UpdateManager
import java.util.*

@Composable
fun App(
    updates: UpdateManager,
    onLanguageChange: (Locale) -> Unit,
    onQuit: () -> Unit,
) {
    val colors = AppTheme.colors
    var currentPage by remember { mutableStateOf(AppPage.Home) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppSidebar(
	        currentPage = currentPage,
	        onNavigate = { currentPage = it },
	        modifier = Modifier.fillMaxHeight(),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppGradient(
	            colors = listOf(colors.accent, colors.accentAlt),
	            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )

            when (currentPage) {
                AppPage.Home     -> HomePage()
                AppPage.Settings -> SettingsPage(
	                onLanguageChange = onLanguageChange,
	                updates = updates,
	                onQuit = onQuit,
                )

                AppPage.About    -> AboutPage()
            }
        }
    }
}
