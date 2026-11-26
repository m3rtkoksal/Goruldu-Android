package technology.mika.goruldu.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import technology.mika.goruldu.R
import technology.mika.goruldu.data.AppConfig
import technology.mika.goruldu.ui.components.GIcon
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduSwitch
import technology.mika.goruldu.ui.components.Spinner
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: HomeUiState,
    reportCount: Int,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onDeleteAll: () -> Unit,
    onDeveloperPremium: (Boolean) -> Unit,
    onLinkFailed: () -> Unit,
) {
    val context = LocalContext.current
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }

    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            onLinkFailed()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = GorulduColors.Ink,
        contentColor = GorulduColors.Paper,
        scrimColor = GorulduColors.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = displayStyle(28f, lineHeight = 1.05f, tracking = -0.035f),
                color = GorulduColors.Paper,
            )
            Spacer(Modifier.height(14.dp))
            if (state.premium) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    GIcon(GorulduIcon.Ticks, 18.dp, GorulduColors.Lime, strokeWidth = 2.4f)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_premium_active),
                        style = bodyStyle(14f, FontWeight.Bold),
                        color = GorulduColors.Lime,
                    )
                }
            }
            SettingsRow(
                label = stringResource(if (state.restoring) R.string.settings_restore_working else R.string.settings_restore),
                icon = GorulduIcon.Refresh,
                busy = state.restoring,
                onClick = onRestore,
            )
            SettingsRow(
                label = stringResource(R.string.settings_privacy),
                icon = GorulduIcon.Shield,
                onClick = { open(AppConfig.PRIVACY_POLICY_URL_PLACEHOLDER) },
            )
            SettingsRow(
                label = stringResource(R.string.settings_terms),
                icon = GorulduIcon.File,
                onClick = { open(AppConfig.TERMS_OF_USE_URL_PLACEHOLDER) },
            )
            SettingsRow(
                label = stringResource(R.string.settings_delete_all),
                icon = GorulduIcon.Alert,
                color = GorulduColors.Pink,
                onClick = { if (reportCount > 0) confirmDeleteAll = true else onDeleteAll() },
            )
            if (state.developerSwitchVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(GorulduColors.Ink2)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_developer_premium),
                        style = bodyStyle(15f, FontWeight.Bold, lineHeight = 1.3f),
                        color = GorulduColors.Paper,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    GorulduSwitch(
                        checked = state.developerPremium,
                        onCheckedChange = onDeveloperPremium,
                        label = stringResource(R.string.settings_developer_premium),
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_version, state.versionName),
                style = bodyStyle(12.5f),
                color = GorulduColors.Muted,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }

    if (confirmDeleteAll) {
        ConfirmDialog(
            title = stringResource(R.string.settings_delete_all_title),
            text = pluralStringResource(R.plurals.settings_delete_all_text, reportCount, reportCount),
            onConfirm = {
                confirmDeleteAll = false
                onDeleteAll()
            },
            onDismiss = { confirmDeleteAll = false },
        )
    }
}

@Composable
private fun SettingsRow(
    label: String,
    icon: GorulduIcon,
    onClick: () -> Unit,
    color: Color = GorulduColors.Paper,
    busy: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(GorulduColors.Ink2)
            .clickable(enabled = !busy, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) Spinner(color, 20.dp) else GIcon(icon, 20.dp, color)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = bodyStyle(15f, FontWeight.Bold, lineHeight = 1.3f),
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
