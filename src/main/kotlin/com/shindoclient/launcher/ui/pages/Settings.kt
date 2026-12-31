package com.shindoclient.launcher.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shindoclient.launcher.generated.resources.language_label
import com.shindoclient.launcher.generated.resources.updates_label
import com.shindoclient.launcher.i18n.Languages
import com.shindoclient.launcher.ui.components.AppButton
import com.shindoclient.launcher.ui.components.sections.AppSection
import com.shindoclient.launcher.ui.components.sections.UpdateSection
import com.shindoclient.launcher.ui.types.res
import com.shindoclient.launcher.ui.types.str
import com.shindoclient.launcher.update.UpdateManager
import java.util.*

@Composable
fun SettingsPage(
    onLanguageChange: (Locale) -> Unit,
    updates: UpdateManager,
    onQuit: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppSection(res(str.language_label)) {
	        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		        Languages.supported.forEach { locale ->
			        AppButton(
				        text = Languages.displayName(locale),
				        onClick = { onLanguageChange(locale) },
				        primary = Languages.isSelected(locale),
			        )
		        }
	        }
        }
	    AppSection(res(str.updates_label)) {
		    UpdateSection(updates, onQuit)
	    }
    }
}
