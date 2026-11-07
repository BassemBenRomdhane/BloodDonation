package com.blooddonation.donor.ui

import com.blooddonation.donor.BuildConfig
import com.blooddonation.donor.data.model.DonError

fun Throwable.toUserMessage(): String = when (this) {
    DonError.EmailAlreadyUsed -> "This e-mail is already used. Please use another address."
    // Spec: never reveal which of the two fields is wrong.
    DonError.InvalidCredentials -> "Incorrect e-mail or password."
    DonError.AccountBlocked -> "This account is blocked. Contact an administrator."
    DonError.NotADonor -> "This app is for donors only. Hospital staff and administrators use the web site."
    DonError.WrongPassword -> "Current password is incorrect."
    DonError.SessionExpired -> "Your session has expired. Please log in again."
    DonError.Network ->
        if (BuildConfig.DEBUG) "Can't reach the server at ${BuildConfig.BASE_URL}. Check that it is running and the address is right."
        else "Can't reach the server. Check your connection and try again."
    is DonError.Validation -> message ?: "Some information is invalid."
    is DonError.Server -> message ?: "Something went wrong. Please try again."
    else -> "Something went wrong. Please try again."
}
