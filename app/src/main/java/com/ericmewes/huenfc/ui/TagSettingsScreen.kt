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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ericmewes.huenfc.data.HueDevice
import com.ericmewes.huenfc.data.TagMapping

@Composable
fun TagSettingsScreen(
    currentTagId: String,
    isTagFormatted: Boolean,
    isWriteMode: Boolean,
    currentDeviceId: String,
    savedMappings: List<TagMapping>,
    availableDevices: List<HueDevice>,
    onToggleWriteMode: () -> Unit,
    onSaveMapping: (String, String) -> Unit,
    onDeleteMapping: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
                    onClick = onToggleWriteMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWriteMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isWriteMode) "Cancel Formatting" else "Start Formatting")
                }
                if (isWriteMode) {
                    Text("Hold tag against phone...", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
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
                    onValueChange = { onSaveMapping(it, "Manual ID: $it") },
                    label = { Text("Device ID") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (availableDevices.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Quick Select:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    availableDevices.take(3).forEach { device ->
                        TextButton(onClick = { onSaveMapping(device.id, device.name) }) {
                            Text("${device.name} (ID: ${device.id})")
                        }
                    }
                }
            } else {
                Text("This tag must be formatted first.", color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 8.dp))
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Saved Mappings
        Text("Saved Mappings", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        if (savedMappings.isEmpty()) {
            Text("No mappings saved.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        savedMappings.forEach { mapping ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(mapping.deviceName, fontWeight = FontWeight.Bold)
                    Text("Tag: ${mapping.tagId} | ID: ${mapping.deviceId}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onDeleteMapping(mapping.tagId) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.tertiary)
                }
            }
            HorizontalDivider()
        }
    }
}
