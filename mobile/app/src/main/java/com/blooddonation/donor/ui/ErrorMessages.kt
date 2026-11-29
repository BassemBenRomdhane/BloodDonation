package com.blooddonation.donor.ui

import com.blooddonation.donor.util.AppStrings
import com.blooddonation.donor.R
import com.blooddonation.donor.BuildConfig
import com.blooddonation.donor.data.model.DonError

fun Throwable.toUserMessage(): String = when (this) {
    DonError.EmailAlreadyUsed -> AppStrings.get(R.string.g4_err_email_used)
    // Spec: never reveal which of the two fields is wrong.
    DonError.InvalidCredentials -> AppStrings.get(R.string.g4_err_credentials)
    DonError.AccountBlocked -> AppStrings.get(R.string.g4_err_blocked)
    DonError.NotADonor -> AppStrings.get(R.string.g4_err_not_donor)
    DonError.WrongPassword -> AppStrings.get(R.string.g4_err_wrong_password)
    DonError.SessionExpired -> AppStrings.get(R.string.g4_err_session)
    DonError.Network ->
        if (BuildConfig.DEBUG) AppStrings.get(R.string.g4_err_network_debug, BuildConfig.BASE_URL)
        else AppStrings.get(R.string.g4_err_network)
    is DonError.Validation -> message ?: AppStrings.get(R.string.g4_err_invalid)
    is DonError.Server -> message ?: AppStrings.get(R.string.g4_err_generic)
    else -> AppStrings.get(R.string.g4_err_generic)
}
