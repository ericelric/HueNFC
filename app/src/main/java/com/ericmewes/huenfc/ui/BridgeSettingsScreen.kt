package com.ericmewes.huenfc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ericmewes.huenfc.data.HueDevice

@Composable
fun BridgeSettingsScreen(
    bridgeIp: String,
    apiKey: String,
    autoCloseEnabled: Boolean,
    availableDevices: List<HueDevice>,
    onIpChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onAutoCloseChange: (Boolean) -> Unit,
    onFetchDevices: () -> Unit
) {
    var apiKeyVisible by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Hue Bridge Configuration", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = bridgeIp,
            onValueChange = onIpChange,
            label = { Text("Bridge IP Address") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text("API Key / Username") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (apiKeyVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                val description = if (apiKeyVisible) "Hide API Key" else "Show API Key"

                IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                    Icon(imageVector = image, contentDescription = description)
                }
            }
        )
        
        TextButton(
            onClick = { uriHandler.openUri("https://developers.meethue.com/develop/get-started-2/") },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("How to get an API Key?", fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Discovered Devices", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = onFetchDevices,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            Text("Fetch Devices from Bridge")
        }

        if (availableDevices.isEmpty()) {
            Text("No devices fetched yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        
        availableDevices.forEach { device ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(device.name, fontWeight = FontWeight.Bold)
                    Text("ID: ${device.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider()
        }

        Spacer(modifier = Modifier.height(16.dp))
        // Auto-close toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .toggleable(
                    value = autoCloseEnabled,
                    onValueChange = onAutoCloseChange,
                    role = Role.Checkbox
                )
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = autoCloseEnabled, onCheckedChange = null)
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(text = "Auto-close app", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "Automatically close the app 3s after a tag triggers an action.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

    }
}
