package com.ericmewes.huenfc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ericmewes.huenfc.data.PrefsRepository
import com.ericmewes.huenfc.network.HueRepository
import com.ericmewes.huenfc.nfc.NfcManager

class MainViewModelFactory(
    private val nfcManager: NfcManager,
    private val hueRepository: HueRepository,
    private val prefs: PrefsRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(nfcManager, hueRepository, prefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
