package com.blooddonation.donor

import android.os.Bundle
import com.blooddonation.donor.ui.navigation.AppRoot

/** Entry point: login / register, then the donor tabs (see [AppRoot]). */
class MainActivity : DonorActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setDonorContent { AppRoot() }
    }
}
