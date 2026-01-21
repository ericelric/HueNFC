package com.ericmewes.huenfc

import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ericmewes.huenfc.ui.theme.HueNFCTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {

    companion object {
        private const val TAG = "HueNFC"
        private const val PREFS_NAME = "HuePrefs"
        private const val KEY_IP = "bridge_ip"
        private const val KEY_API = "api_key"
        private const val MIME_TYPE = "application/com.ericmewes.huenfc"
        private const val MAPPING_PREFIX = "mapping_"
        private const val NAME_PREFIX = "name_"
    }

    private var nfcAdapter: NfcAdapter? = null
    private var tagIdLabel by mutableStateOf("HueNFC")
    private var currentTagId by mutableStateOf("")
    private var isWriteMode by mutableStateOf(false)
    private var isTagFormatted by mutableStateOf(false)
    private var lastActionResult by mutableStateOf("")
    
    // Settings state
    private var bridgeIp by mutableStateOf("")
    private var apiKey by mutableStateOf("")
    private var currentDeviceId by mutableStateOf("")
    private var currentDeviceName by mutableStateOf("")
    
    // List of saved mappings (tagId, deviceId, deviceName)
    private var savedMappings by mutableStateOf<List<Triple<String, String, String>>>(emptyList())
    
    // List of available devices from bridge (id, name)
    private var availableDevices by mutableStateOf<List<Pair<String, String>>>(emptyList())
    
    private val client by lazy { getUnsafeOkHttpClient() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        
        // Load settings and mappings
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        bridgeIp = prefs.getString(KEY_IP, "") ?: ""
        apiKey = prefs.getString(KEY_API, "") ?: ""
        loadMappings()
        
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            HueNFCTheme {
                MainApp()
            }
        }
    }

    @Composable
    fun MainApp() {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination?.route

        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = currentDestination == "home" || currentDestination == null,
                        onClick = {
                            navController.navigate("home") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Build, contentDescription = "Tag Settings") },
                        label = { Text("Tags") },
                        selected = currentDestination == "tag_settings",
                        onClick = {
                            navController.navigate("tag_settings") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Bridge Settings") },
                        label = { Text("Bridge") },
                        selected = currentDestination == "bridge_settings",
                        onClick = {
                            navController.navigate("bridge_settings") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            AppNavigation(navController, innerPadding)
        }
    }

    @Composable
    fun AppNavigation(navController: NavHostController, padding: PaddingValues) {
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                HomeScreen()
            }
            composable("tag_settings") {
                TagSettingsScreen()
            }
            composable("bridge_settings") {
                BridgeSettingsScreen()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun HomeScreen() {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("HueNFC") })
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tagIdLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontSize = 24.sp
                    )
                )
                
                Spacer(modifier = Modifier.height(24.dp))

                if (currentTagId.isNotBlank()) {
                    if (lastActionResult.isNotBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = lastActionResult,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (isTagFormatted) "Tag recognized." else "Tag not formatted.",
                            color = if (isTagFormatted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        if (!isTagFormatted) {
                            Text("Go to Tags tab to format it.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (currentDeviceId.isBlank()) {
                            Text("No device assigned. Go to Tags tab to map it.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Text("Scan an NFC tag to trigger or configure", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun TagSettingsScreen() {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Tag Settings") })
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Formatting
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isWriteMode) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Format Tag", fontWeight = FontWeight.Bold)
                        Text("Prepare a tag for use with this app.", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { isWriteMode = !isWriteMode },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isWriteMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isWriteMode) "Cancel Formatting" else "Start Formatting")
                        }
                        if (isWriteMode) {
                            Text("Hold tag against phone...", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }

                // Current mapping UI
                if (currentTagId.isNotBlank()) {
                    Text("Selected Tag: $currentTagId", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isTagFormatted) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Assign Device", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = currentDeviceId,
                            onValueChange = { 
                                currentDeviceId = it
                                saveTagMapping(currentTagId, it, "Manual ID: $it")
                            },
                            label = { Text("Device ID") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        if (availableDevices.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Quick Select:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            availableDevices.take(3).forEach { (id, name) ->
                                TextButton(onClick = {
                                    currentDeviceId = id
                                    currentDeviceName = name
                                    saveTagMapping(currentTagId, id, name)
                                }) {
                                    Text("$name (ID: $id)")
                                }
                            }
                        }
                    } else {
                        Text("This tag must be formatted first.", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Saved Mappings
                Text("Saved Mappings", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                if (savedMappings.isEmpty()) {
                    Text("No mappings saved.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                savedMappings.forEach { (tagId, deviceId, deviceName) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(deviceName, fontWeight = FontWeight.Bold)
                            Text("Tag: $tagId | ID: $deviceId", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleteTagMapping(tagId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun BridgeSettingsScreen() {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Bridge Settings") })
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Hue Bridge Configuration", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = bridgeIp,
                    onValueChange = { bridgeIp = it; saveGlobalSettings() },
                    label = { Text("Bridge IP Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it; saveGlobalSettings() },
                    label = { Text("API Key / Username") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text("Discovered Devices", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { fetchAvailableDevices() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Text("Fetch Devices from Bridge")
                }

                if (availableDevices.isEmpty()) {
                    Text("No devices fetched yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                
                availableDevices.forEach { (id, name) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold)
                            Text("ID: $id", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    private fun loadMappings() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val allPrefs = prefs.all
        val mappings = mutableListOf<Triple<String, String, String>>()
        for ((key, value) in allPrefs) {
            if (key.startsWith(MAPPING_PREFIX)) {
                val tagId = key.substring(MAPPING_PREFIX.length)
                val deviceId = value.toString()
                val deviceName = prefs.getString(NAME_PREFIX + tagId, "Unknown Device") ?: "Unknown Device"
                mappings.add(Triple(tagId, deviceId, deviceName))
            }
        }
        savedMappings = mappings
    }

    private fun saveGlobalSettings() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_IP, bridgeIp)
            putString(KEY_API, apiKey)
            apply()
        }
    }

    private fun saveTagMapping(tagId: String, deviceId: String, deviceName: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(MAPPING_PREFIX + tagId, deviceId)
            .putString(NAME_PREFIX + tagId, deviceName)
            .apply()
        Log.d(TAG, "Saved mapping: $tagId -> $deviceId ($deviceName)")
        loadMappings() // Refresh the list
    }

    private fun deleteTagMapping(tagId: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(MAPPING_PREFIX + tagId)
            .remove(NAME_PREFIX + tagId)
            .apply()
        loadMappings() // Refresh the list
        if (currentTagId == tagId) {
            currentDeviceId = ""
            currentDeviceName = ""
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        
        tag?.let { processTag(it) }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableReaderMode(this, this, 
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS, null)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag?) {
        tag?.let {
            if (isWriteMode) writeAar(it) else processTag(it)
        }
    }

    private fun writeAar(tag: Tag) {
        val ndef = Ndef.get(tag) ?: run {
            showToast("Tag is not NDEF compatible")
            return
        }

        try {
            val mimeRecord = NdefRecord.createMime(MIME_TYPE, "hue-trigger".toByteArray())
            val aarRecord = NdefRecord.createApplicationRecord(packageName)
            val message = NdefMessage(arrayOf(mimeRecord, aarRecord))
            
            ndef.connect()
            ndef.writeNdefMessage(message)
            ndef.close()
            
            // Capture the ID so the user can immediately assign a device
            val id = tag.id.joinToString(" ") { "%02X".format(it) }
            runOnUiThread {
                currentTagId = id
                isTagFormatted = true
                tagIdLabel = "Tag ID:\n$id"
                lastActionResult = ""
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                currentDeviceId = prefs.getString(MAPPING_PREFIX + id, "") ?: ""
                currentDeviceName = prefs.getString(NAME_PREFIX + id, "") ?: ""
                
                showToast("Tag Formatted!")
                isWriteMode = false
                loadMappings()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Write failed", e)
            showToast("Format failed")
        }
    }

    private fun processTag(tag: Tag) {
        val id = tag.id.joinToString(" ") { "%02X".format(it) }
        
        // Check if formatted
        val ndef = Ndef.get(tag)
        var formatted = false
        if (ndef != null) {
            try {
                ndef.connect()
                val message = ndef.cachedNdefMessage
                if (message != null) {
                    for (record in message.records) {
                        if (record.tnf == NdefRecord.TNF_MIME_MEDIA && 
                            String(record.type) == MIME_TYPE) {
                            formatted = true
                            break
                        }
                    }
                }
                ndef.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error reading tag records", e)
            }
        }

        runOnUiThread {
            currentTagId = id
            isTagFormatted = formatted
            tagIdLabel = "Tag ID:\n$id"
            lastActionResult = "" // Reset on new scan
            
            // Load the mapping for THIS specific tag
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mappedDeviceId = prefs.getString(MAPPING_PREFIX + id, "") ?: ""
            val mappedDeviceName = prefs.getString(NAME_PREFIX + id, "") ?: ""
            currentDeviceId = mappedDeviceId
            currentDeviceName = mappedDeviceName
            
            Log.d(TAG, "Tag $id (Formatted: $formatted) mapped to Device $mappedDeviceId ($mappedDeviceName)")
            
            if (formatted && mappedDeviceId.isNotBlank()) {
                triggerHueAction(mappedDeviceId)
            } else if (!formatted) {
                showToast("Tag not formatted for this app")
            } else {
                showToast("No device assigned to this tag")
            }
        }
    }

    private fun fetchAvailableDevices() {
        if (bridgeIp.isBlank() || apiKey.isBlank()) {
            showToast("Please check Hue settings")
            return
        }

        val url = "https://$bridgeIp/api/$apiKey/lights"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Failed to fetch devices: ${response.code}")
                        showToast("Failed to fetch devices")
                        return@launch
                    }
                    val bodyString = response.body?.string() ?: return@launch
                    val json = JSONObject(bodyString)
                    val devices = mutableListOf<Pair<String, String>>()
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val deviceJson = json.getJSONObject(id)
                        val name = deviceJson.getString("name")
                        devices.add(id to name)
                    }
                    
                    runOnUiThread {
                        availableDevices = devices.sortedBy { it.first.toIntOrNull() ?: 0 }
                        if (availableDevices.isEmpty()) {
                            showToast("No devices found")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Fetch devices failed", e)
                showToast("Connection error")
            }
        }
    }

    private fun triggerHueAction(deviceId: String) {
        if (bridgeIp.isBlank() || apiKey.isBlank()) {
            showToast("Please check Hue settings")
            return
        }
        
        val getUrl = "https://$bridgeIp/api/$apiKey/lights/$deviceId"
        val putUrl = "https://$bridgeIp/api/$apiKey/lights/$deviceId/state"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Get current state
                val getRequest = Request.Builder().url(getUrl).get().build()
                client.newCall(getRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Failed to get state for device $deviceId: ${response.code}")
                        return@launch
                    }
                    val bodyString = response.body?.string() ?: return@launch
                    val json = JSONObject(bodyString)
                    val currentState = json.getJSONObject("state").getBoolean("on")
                    
                    // 2. Toggle and update
                    val newState = !currentState
                    val putBody = "{\"on\":$newState}".toRequestBody("application/json".toMediaType())
                    val putRequest = Request.Builder().url(putUrl).put(putBody).build()
                    
                    client.newCall(putRequest).execute().use { putResponse ->
                        if (putResponse.isSuccessful) {
                            Log.i(TAG, "Device $deviceId toggled to $newState")
                            runOnUiThread {
                                lastActionResult = "$currentDeviceName turned ${if (newState) "on" else "off"}"
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Hue request failed", e)
            }
        }
    }

    private fun showToast(msg: String) = runOnUiThread { 
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() 
    }

    private fun getUnsafeOkHttpClient(): OkHttpClient {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(p0: Array<out X509Certificate>?, p1: String?) {}
            override fun checkServerTrusted(p0: Array<out X509Certificate>?, p1: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        val sslContext = SSLContext.getInstance("SSL").apply {
            init(null, trustAllCerts, SecureRandom())
        }
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }
}
