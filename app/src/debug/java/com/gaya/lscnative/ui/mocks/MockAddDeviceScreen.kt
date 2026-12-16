package com.gaya.lscnative.ui.mocks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import app.kit.ui.SectionTitle
import com.gaya.lscnative.R
import com.gaya.lscnative.ui.components.CategoryAvatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MockAddDeviceScreen() {
    var protocol by rememberSaveable { mutableStateOf("3.3") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_title)) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S24),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                SectionTitle(stringResource(R.string.scan_title))
                LinearWavyProgressIndicator(
                    progress = { 0.45f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.scan_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(stringResource(R.string.scan_found))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MockFoundTile(
                        device = MockCeilingLight,
                        added = true,
                        modifier = Modifier.weight(1f),
                    )
                    MockFoundTile(
                        device = MockSmartPlug,
                        added = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                SectionTitle(stringResource(R.string.import_section_title))
                Text(
                    text = stringResource(R.string.import_section_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    singleLine = true,
                    label = { Text("E-mail") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    singleLine = true,
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                FilledTonalButton(
                    onClick = {},
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign in and import")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                SectionTitle(stringResource(R.string.manual_entry_title))
                OutlinedTextField(
                    value = MockCeilingLight.ip,
                    onValueChange = {},
                    singleLine = true,
                    label = { Text(stringResource(R.string.manual_entry_ip_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = "0123456789abcdef",
                    onValueChange = {},
                    singleLine = true,
                    label = { Text(stringResource(R.string.manual_entry_device_id_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.manual_entry_version_label),
                    style = MaterialTheme.typography.bodyMedium,
                )
                MockProtocolPicker(selected = protocol, onSelect = { protocol = it })
                FilledTonalButton(
                    onClick = {},
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.manual_entry_use))
                }
            }
        }
    }
}

@Composable
private fun MockFoundTile(
    device: com.gaya.lscnative.core.model.StoredDevice,
    added: Boolean,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        onClick = {},
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(category = device.category)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                    Text(
                        text = "${device.ip} · ${device.protocolVersion.wireTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            FilledTonalButton(
                onClick = {},
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (added) "Added" else "Add")
            }
        }
    }
}

@Composable
private fun MockProtocolPicker(selected: String, onSelect: (String) -> Unit) {
    val options = listOf("3.1", "3.3", "3.4", "3.5", "3.5.1")
    ChoiceButtons(
        choices = options.map { Choice(it) },
        selected = options.indexOf(selected),
        onSelect = { onSelect(options[it]) },
    )
}

@Preview(name = "Add device light", widthDp = 412, heightDp = 892)
@Composable
private fun MockAddDeviceLight() {
    MockPreviewTheme(mode = ThemeMode.Light) { MockAddDeviceScreen() }
}

@Preview(name = "Add device dark", widthDp = 412, heightDp = 892)
@Composable
private fun MockAddDeviceDark() {
    MockPreviewTheme(mode = ThemeMode.Dark) { MockAddDeviceScreen() }
}
