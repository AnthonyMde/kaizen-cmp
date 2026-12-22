package com.makapp.kaizen.feature.account.ui.account

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.domain.Profile
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_error
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_password_empty_error
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_wrong_password_error
import kaizen.composeapp.generated.resources.feature_account_link_error
import kaizen.composeapp.generated.resources.feature_account_no_mail_app_message
import kotlinx.collections.immutable.persistentListOf

internal class AccountUiStateConverter {

    private val versionText = UiText.Raw(appVersion)

    val openLinkFailedEvent: AccountEvent =
        AccountEvent.ShowError(UiText.Resource(Res.string.feature_account_link_error))

    fun toUiState(
        viewModelState: AccountViewModelState,
        profile: Observed<Profile>,
        receivedRequests: Observed<List<Profile>>,
        password: String,
    ): AccountUiState = AccountUiState(
        profile = profile.value?.toAccountProfile(),
        isOffline = profile.error == CommonError.NetworkUnreachable,
        profileError = when (val error = profile.error) {
            null, CommonError.NetworkUnreachable -> null
            else -> error.toUiText()
        },
        friendRequestCount = receivedRequests.value?.size?.takeIf { it > 0 },
        mailAppMissingMessage = if (viewModelState.isMailAppMissing) {
            UiText.Resource(
                res = Res.string.feature_account_no_mail_app_message,
                args = persistentListOf(CONTACT_EMAIL),
            )
        } else {
            null
        },
        dialog = viewModelState.dialog?.toState(password),
        appVersion = versionText,
    )

    private fun Profile.toAccountProfile() = AccountProfile(
        avatarIndex = avatarIndex,
        name = UiText.Raw(displayName ?: username),
        username = UiText.Raw("@$username"),
    )

    private fun AccountDialog.toState(password: String): AccountDialogState = when (this) {
        is AccountDialog.SignOut -> AccountDialogState.SignOut(isSigningOut)
        is AccountDialog.DeleteAccount -> AccountDialogState.DeleteAccount(
            passwordError = getPasswordErrorOrNull(this, password),
            error = error?.toDeletionErrorText(),
            isDeleting = isDeleting,
        )
    }

    private fun KError.toDeletionErrorText(): UiText = when (this) {
        CommonError.Server, CommonError.Unknown ->
            UiText.Resource(Res.string.feature_account_delete_dialog_error)
        else -> toUiText()
    }

    private fun getPasswordErrorOrNull(
        dialog: AccountDialog.DeleteAccount,
        password: String,
    ): UiText? = when {
        dialog.areFormErrorsShown && password.isEmpty() ->
            UiText.Resource(Res.string.feature_account_delete_dialog_password_empty_error)
        dialog.refusedPassword == password ->
            UiText.Resource(Res.string.feature_account_delete_dialog_wrong_password_error)
        else -> null
    }
}
