package gcd.testing.firstproject.core.locale

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import gcd.testing.firstproject.core.domain.UiMessage
import gcd.testing.firstproject.shared.R
import java.util.Locale

val LocalLocalizedContext = staticCompositionLocalOf<Context> {
    error("LocalLocalizedContext not provided")
}

/**
 * Provides an updated Android [Context] matching the selected [AppLanguage]
 * so `values` (EN) and `values-es` (ES) resources switch immediately at runtime.
 */
@Composable
fun ProvideAppLocale(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, language) {
        if (language.tag == null) {
            baseContext
        } else {
            val locale = Locale.forLanguageTag(language.tag)
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(locale)
            baseContext.createConfigurationContext(config)
        }
    }

    CompositionLocalProvider(LocalLocalizedContext provides localizedContext) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun str(@StringRes id: Int, vararg formatArgs: Any): String {
    val context = LocalLocalizedContext.current
    return if (formatArgs.isEmpty()) {
        context.getString(id)
    } else {
        context.getString(id, *formatArgs)
    }
}

@Composable
@ReadOnlyComposable
fun UiMessage.resolve(): String = when (this) {
    UiMessage.EmptyGroupName -> str(R.string.msg_empty_group_name)
    is UiMessage.InvalidInviteCode -> str(R.string.msg_invalid_invite_code, length)
    is UiMessage.GroupNotFound -> str(R.string.msg_group_not_found, code)
    is UiMessage.GroupFull -> str(R.string.msg_group_full, maxMembers)
    UiMessage.GroupCreatedNotice -> str(R.string.msg_group_created)
    UiMessage.GroupJoinedNotice -> str(R.string.msg_group_joined)
    UiMessage.AlreadyInGroupNotice -> str(R.string.msg_already_in_group)
    UiMessage.InviteCodeCopied -> str(R.string.msg_invite_copied)
    UiMessage.EmptyPlanTitle -> str(R.string.msg_empty_plan_title)
    UiMessage.EmptyDateOptions -> str(R.string.msg_empty_date_options)
    UiMessage.PastDateTimeNotAllowed -> str(R.string.msg_past_date_time)
    is UiMessage.PlanLimitReached -> str(R.string.msg_plan_limit_reached, maxPlans)
    is UiMessage.DateOptionsLimitReached -> str(R.string.msg_date_options_limit, maxOptions)
    UiMessage.VenueSuggestionsDisabled -> str(R.string.msg_venue_suggestions_disabled)
    UiMessage.EmptyVenueName -> str(R.string.msg_empty_venue_name)
    UiMessage.VenueProposedNotice -> str(R.string.msg_venue_proposed)
    UiMessage.DateConfirmedNotice -> str(R.string.msg_date_confirmed)
    UiMessage.EmptyDisplayName -> str(R.string.msg_empty_display_name)
    UiMessage.ProfileUpdatedNotice -> str(R.string.msg_profile_updated)
    is UiMessage.UnexpectedError -> detail?.takeIf { it.isNotBlank() } ?: str(R.string.msg_unexpected_error)
}
