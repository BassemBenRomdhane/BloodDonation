package com.blooddonation.donor.ui.offers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.blooddonation.donor.data.model.Governorates
import com.blooddonation.donor.data.repository.DonorRepository
import com.blooddonation.donor.util.currentLocation

/** Silently saves the donor's real GPS position (only if the permission was granted) so "closest donor" stays right. */
suspend fun syncGpsLocation(context: Context, donors: DonorRepository) {
    val granted = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    if (!granted) return
    val (lat, lng) = context.currentLocation() ?: return
    val profile = donors.getProfile().getOrNull() ?: return
    // An incomplete profile would be refused by the server, and it is the donor's job to finish it.
    if (profile.bloodGroup == null || profile.birthDate == null || profile.gender == null) return
    donors.updateProfile(profile.copy(governorate = Governorates.nearest(lat, lng).copy(latitude = lat, longitude = lng)))
}