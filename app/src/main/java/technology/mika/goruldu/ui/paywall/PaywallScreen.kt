package technology.mika.goruldu.ui.paywall

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import technology.mika.goruldu.R
import technology.mika.goruldu.data.AppConfig
import technology.mika.goruldu.data.billing.PlansUnavailableReason
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduNavBar
import technology.mika.goruldu.ui.components.GorulduTextButton
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.MessagePanel
import technology.mika.goruldu.ui.components.NoticePill
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduType

@Composable
fun PaywallScreen(viewModel: PaywallViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val openLink = { url: String ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            viewModel.reportLinkFailed()
        }
    }
    Box(Modifier.fillMaxSize()) {
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false) {
        GorulduNavBar(
            title = null,
            closeLabel = stringResource(R.string.action_close),
            onClose = onClose,
        )
        when (val content = state.content) {
            PaywallContent.Loading -> {
                Spacer(Modifier.weight(1f))
                LoadingPanel(stringResource(R.string.paywall_loading), GorulduColors.Muted)
                Spacer(Modifier.weight(1f))
            }
            PaywallContent.Premium -> {
                Spacer(Modifier.weight(1f))
                MessagePanel(
                    title = stringResource(R.string.paywall_premium_title),
                    text = stringResource(R.string.paywall_premium_text),
                    titleColor = GorulduColors.Paper,
                    textColor = GorulduColors.Muted,
                    actionLabel = stringResource(R.string.paywall_premium_action),
                    onAction = onClose,
                )
                Spacer(Modifier.weight(1f))
            }
            is PaywallContent.Unavailable -> {
                Spacer(Modifier.weight(1f))
                MessagePanel(
                    title = stringResource(R.string.paywall_unavailable_title),
                    text = stringResource(unavailableText(content.reason)),
                    titleColor = GorulduColors.Paper,
                    textColor = GorulduColors.Muted,
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = viewModel::reload,
                )
                Spacer(Modifier.weight(1f))
            }
            is PaywallContent.Plans -> {
                Text(stringResource(R.string.paywall_title), style = GorulduType.ScreenTitle, color = GorulduColors.Paper)
                Spacer(Modifier.height(14.dp))
                Perk(stringResource(R.string.paywall_perk_1))
                Perk(stringResource(R.string.paywall_perk_2))
                Perk(stringResource(R.string.paywall_perk_3))
                Spacer(Modifier.height(18.dp))
                content.yearly?.let { plan ->
                    val weekly = PaywallViewModel.weeklyEquivalent(plan, locale)
                    PlanTile(
                        title = stringResource(R.string.paywall_yearly),
                        price = plan.formattedPrice,
                        detail = if (weekly != null) stringResource(R.string.paywall_yearly_sub, weekly) else stringResource(R.string.paywall_yearly_sub_plain),
                        badge = stringResource(R.string.paywall_best),
                        selected = content.selectedBasePlanId == plan.basePlanId,
                        onClick = { viewModel.select(plan.basePlanId) },
                    )
                }
                content.weekly?.let { plan ->
                    Spacer(Modifier.height(10.dp))
                    PlanTile(
                        title = stringResource(R.string.paywall_weekly),
                        price = plan.formattedPrice,
                        detail = stringResource(R.string.paywall_weekly_sub),
                        badge = null,
                        selected = content.selectedBasePlanId == plan.basePlanId,
                        onClick = { viewModel.select(plan.basePlanId) },
                    )
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(16.dp))
                GorulduButton(
                    text = stringResource(R.string.paywall_cta),
                    onClick = { if (activity != null) viewModel.buy(activity) },
                    busy = state.purchasing,
                    leading = GorulduIcon.Lock,
                )
                Text(
                    stringResource(R.string.paywall_fine),
                    style = GorulduType.Caption,
                    color = GorulduColors.Muted,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                GorulduTextButton(stringResource(R.string.settings_privacy), onClick = { openLink(AppConfig.PRIVACY_POLICY_URL_PLACEHOLDER) })
                GorulduTextButton(stringResource(R.string.settings_terms), onClick = { openLink(AppConfig.TERMS_OF_USE_URL_PLACEHOLDER) })
            }
        }
    }
    NoticePill(
        message = state.notice?.let { noticeText(it) },
        onShown = viewModel::noticeShown,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
    )
    }
}

@Composable
private fun Perk(text: String) {
    Text("·  $text", style = GorulduType.Body, color = GorulduColors.Paper, modifier = Modifier.padding(vertical = 3.dp))
}

@Composable
private fun PlanTile(
    title: String,
    price: String,
    detail: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) GorulduColors.Lime else GorulduColors.Ink2)
            .border(1.dp, if (selected) GorulduColors.Lime else GorulduColors.Ink3, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = GorulduType.BodyStrong, color = if (selected) GorulduColors.Ink else GorulduColors.Paper, modifier = Modifier.weight(1f))
            if (badge != null) {
                Text(badge, style = GorulduType.Caption, color = if (selected) GorulduColors.Ink else GorulduColors.Lime)
            }
        }
        Text(price, style = GorulduType.ScreenTitle, color = if (selected) GorulduColors.Ink else GorulduColors.Paper)
        Text(detail, style = GorulduType.Caption, color = if (selected) GorulduColors.Ink.copy(alpha = 0.7f) else GorulduColors.Muted)
    }
}

private fun unavailableText(reason: PlansUnavailableReason): Int = when (reason) {
    PlansUnavailableReason.BILLING_UNAVAILABLE -> R.string.paywall_unavailable_billing
    PlansUnavailableReason.PRODUCT_NOT_FOUND -> R.string.paywall_unavailable_products
    PlansUnavailableReason.PLAY_UNREACHABLE -> R.string.paywall_unavailable_network
}

@Composable
private fun noticeText(notice: PaywallNotice): String = when (notice) {
    PaywallNotice.PURCHASE_FAILED -> stringResource(R.string.paywall_purchase_failed)
    PaywallNotice.PURCHASE_PENDING -> stringResource(R.string.paywall_purchase_pending)
    PaywallNotice.LINK_FAILED -> stringResource(R.string.settings_link_failed)
}
