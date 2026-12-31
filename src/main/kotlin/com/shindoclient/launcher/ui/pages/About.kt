package com.shindoclient.launcher.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shindoclient.launcher.AppInfo
import com.shindoclient.launcher.generated.resources.about_page
import com.shindoclient.launcher.generated.resources.version_label
import com.shindoclient.launcher.ui.theme.AppTheme
import com.shindoclient.launcher.ui.types.res
import com.shindoclient.launcher.ui.types.str

@Composable
fun AboutPage() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
    ) {
        BasicText(
	        res(str.about_page),
            style = AppTheme.typography.title,
        )

        BasicText(
	        res(
		        str.version_label,
		        AppInfo.version.toString(),
	        ),
            style = AppTheme.typography.body,
        )
    }
}
