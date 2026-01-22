package com.ericmewes.huenfc.viewmodel

import android.nfc.Tag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericmewes.huenfc.data.HueDevice
import com.ericmewes.huenfc.data.PrefsRepository
import com.ericmewes.huenfc.data.TagMapping
import com.ericmewes.huenfc.network.HueRepository
import com.ericmewes.huenfc.nfc.NfcManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainViewModel(
    private val nfcManager: NfcManager,
    private val hueRepository: HueRepository,
    private val prefs: PrefsRepository
) : ViewModel() {

    var currentTagId by mutableStateOf("")
        private set
    var tagIdLabel by mutableStateOf("")
        private set
    var isWriteMode by mutableStateOf(false)
        private set
    var isTagFormatted by mutableStateOf(false)
        private set
    var lastActionResult by mutableStateOf("")
        private set
    var autoCloseRequested by mutableStateOf(false)
        private set
    var autoCloseEnabled by mutableStateOf(prefs.isAutoCloseEnabled())
        private set

    var bridgeIp by mutableStateOf(prefs.getBridgeIp())
        private set
    var apiKey by mutableStateOf(prefs.getApiKey())
        private set

    var currentDeviceId by mutableStateOf("")
        private set
    var currentDeviceName by mutableStateOf("")
        private set

    var savedMappings by mutableStateOf(prefs.loadMappings())
        private set
    var availableDevices by mutableStateOf<List<HueDevice>>(emptyList())
        private set

    fun updateBridgeIp(ip: String) {
        bridgeIp = ip
        prefs.saveBridgeIp(ip)
    }

    fun updateApiKey(key: String) {
        apiKey = key
        prefs.saveApiKey(key)
    }

    fun toggleAutoClose(enabled: Boolean) {
        autoCloseEnabled = enabled
        prefs.setAutoCloseEnabled(enabled)
    }

    fun toggleWriteMode() {
        isWriteMode = !isWriteMode
    }

    fun processTag(tag: Tag) {
        val id = nfcManager.getTagId(tag)
        val formatted = nfcManager.isTagFormatted(tag)
        
        currentTagId = id
        isTagFormatted = formatted
        tagIdLabel = "Tag ID:\n$id"
        lastActionResult = ""

        val mapping = savedMappings.find { it.tagId == id }
        currentDeviceId = mapping?.deviceId ?: ""
        currentDeviceName = mapping?.deviceName ?: ""

        if (formatted && currentDeviceId.isNotBlank()) {
            triggerHueAction(currentDeviceId)
            if (autoCloseEnabled) {
                requestAutoClose()
            }
        }
    }
    
    private fun requestAutoClose() {
        autoCloseRequested = true
    }
    
    fun cancelAutoClose() {
        autoCloseRequested = false
    }

    fun formatTag(tag: Tag, packageName: String) {
        val result = nfcManager.writeAppTag(tag, packageName)
        if (result.isSuccess) {
            val id = nfcManager.getTagId(tag)
            currentTagId = id
            isTagFormatted = true
            tagIdLabel = "Tag ID:\n$id"
            lastActionResult = ""
            
            val mapping = savedMappings.find { it.tagId == id }
            currentDeviceId = mapping?.deviceId ?: ""
            currentDeviceName = mapping?.deviceName ?: ""
            
            isWriteMode = false
            loadMappings()
        }
    }

    private fun loadMappings() {
        savedMappings = prefs.loadMappings()
    }

    fun saveMapping(deviceId: String, deviceName: String) {
        if (currentTagId.isBlank()) return
        val mapping = TagMapping(currentTagId, deviceId, deviceName)
        prefs.saveMapping(mapping)
        currentDeviceId = deviceId
        currentDeviceName = deviceName
        loadMappings()
    }

    fun deleteMapping(tagId: String) {
        prefs.deleteMapping(tagId)
        loadMappings()
        if (currentTagId == tagId) {
            currentDeviceId = ""
            currentDeviceName = ""
        }
    }

    fun fetchDevices() {
        viewModelScope.launch {
            availableDevices = hueRepository.fetchDevices(bridgeIp, apiKey)
        }
    }

    private fun triggerHueAction(deviceId: String) {
        viewModelScope.launch {
            val result = if (deviceId == "GROUP_0") {
                hueRepository.shutDownAll(bridgeIp, apiKey)
            } else {
                hueRepository.toggleDevice(bridgeIp, apiKey, deviceId)
            }
            if (result != null) {
                lastActionResult = result
            }
        }
    }
}
