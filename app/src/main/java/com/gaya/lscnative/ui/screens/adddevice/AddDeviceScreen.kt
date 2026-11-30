package com.gaya.lscnative.ui.screens.adddevice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gaya.lscnative.R
import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.ui.components.CollectCloseEvents
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.ExpandableSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceScreen(viewModel: AddDeviceViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    CollectCloseEvents(viewModel.closeEvents, onBack)
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    var manualExpanded by rememberSaveable { mutableStateOf(false) }
    var importExpanded by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }?.takeIf { it.isNotBlank() }
            viewModel.importDevices(text)
        }
    }
    val launchImportPicker = { importPicker.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val selectedDevice = state.selected
            if (selectedDevice == null) {
                ScanSection(
                    state = state,
                    onRescan = viewModel::rescan,
                )
                FoundDevicesSection(
                    state = state,
                    onSelect = viewModel::selectDevice,
                )
                ImportSection(
                    state = state,
                    expanded = importExpanded,
                    onToggle = { importExpanded = !importExpanded },
                    onOpenFile = launchImportPicker,
                    onEmail = viewModel::setAccountEmail,
                    onPassword = viewModel::setAccountPassword,
                    onImportFromAccount = viewModel::importFromAccount,
                )
                ManualEntrySection(
                    state = state,
                    expanded = manualExpanded,
                    onToggle = { manualExpanded = !manualExpanded },
                    onIp = viewModel::setManualIp,
                    onDeviceId = viewModel::setManualDeviceId,
                    onVersion = viewModel::setManualVersion,
                    onUse = viewModel::useManualDevice,
                )
            } else {
                SelectedDeviceHeader(
                    selected = selectedDevice,
                    onChooseOther = viewModel::clearSelection,
                )
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::setName,
                    singleLine = true,
                    label = { Text(stringResource(R.string.add_name_label)) },
                    isError = state.name.isBlank(),
                    supportingText = {
                        if (state.name.isBlank()) Text(stringResource(R.string.add_name_support))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.localKey,
                    onValueChange = viewModel::setLocalKey,
                    singleLine = true,
                    label = { Text(stringResource(R.string.add_local_key_label)) },
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = { keyVisible = !keyVisible }) {
                            Text(
                                stringResource(
                                    if (keyVisible) R.string.action_hide else R.string.action_show,
                                ),
                            )
                        }
                    },
                    supportingText = { Text(stringResource(R.string.add_local_key_support)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                TestSection(
                    state = state,
                    onTest = viewModel::testConnection,
                    onAdd = viewModel::addDevice,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ScanSection(state: AddDeviceUiState, onRescan: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.scanning) {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = stringResource(R.string.scan_title),
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.scan_finished),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRescan) {
                    Text(stringResource(R.string.action_scan_again))
                }
            }
            if (state.found.isEmpty()) {
                Text(
                    text = stringResource(R.string.scan_none_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(R.string.scan_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FoundDevicesSection(
    state: AddDeviceUiState,
    onSelect: (DiscoveredDevice) -> Unit,
) {
    if (state.found.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.scan_found),
            style = MaterialTheme.typography.titleMedium,
        )
        state.found.chunked(2).forEach { rowDevices ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowDevices.forEach { discovered ->
                    FoundTile(
                        discovered = discovered,
                        added = discovered.gwId in state.savedIds || discovered.ip in state.savedIps,
                        onSelect = { onSelect(discovered) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowDevices.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FoundTile(
    discovered: DiscoveredDevice,
    added: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = discovered.ip,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(discovered.productId, discovered.version)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(
                onClick = onSelect,
                enabled = !added,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (added) R.string.add_added else R.string.action_add))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualEntrySection(
    state: AddDeviceUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onIp: (String) -> Unit,
    onDeviceId: (String) -> Unit,
    onVersion: (TuyaProtocolVersion) -> Unit,
    onUse: () -> Unit,
) {
    ExpandableSection(
        title = stringResource(R.string.manual_entry_title),
        expanded = expanded,
        onToggle = onToggle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.manualIp,
                onValueChange = onIp,
                singleLine = true,
                label = { Text(stringResource(R.string.manual_entry_ip_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.manualDeviceId,
                onValueChange = onDeviceId,
                singleLine = true,
                label = { Text(stringResource(R.string.manual_entry_device_id_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.manual_entry_version_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                TuyaProtocolVersion.entries.forEachIndexed { index, version ->
                    ToggleButton(
                        checked = version == state.manualVersion,
                        onCheckedChange = { onVersion(version) },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            TuyaProtocolVersion.entries.lastIndex ->
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(version.wireTag)
                    }
                }
            }
            FilledTonalButton(
                onClick = onUse,
                enabled = state.manualIp.isNotBlank() && state.manualDeviceId.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.manual_entry_use))
            }
        }
    }
}

@Composable
private fun ImportSection(
    state: AddDeviceUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenFile: () -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onImportFromAccount: () -> Unit,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    ExpandableSection(
        title = stringResource(R.string.import_section_title),
        expanded = expanded,
        onToggle = onToggle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.import_section_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = state.accountEmail,
                onValueChange = onEmail,
                singleLine = true,
                label = { Text(stringResource(R.string.import_account_email_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.accountPassword,
                onValueChange = onPassword,
                singleLine = true,
                label = { Text(stringResource(R.string.import_account_password_label)) },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    TextButton(onClick = { passwordVisible = !passwordVisible }) {
                        Text(
                            stringResource(
                                if (passwordVisible) R.string.action_hide else R.string.action_show,
                            ),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            FilledTonalButton(
                onClick = onImportFromAccount,
                enabled = state.accountEmail.isNotBlank() && state.accountPassword.isNotBlank() &&
                    !state.accountImporting,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.import_account_button))
            }
            if (state.accountImporting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = stringResource(R.string.import_account_running),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenFile,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.import_open_file))
            }
        }
    }
}

@Composable
private fun SelectedDeviceHeader(selected: DiscoveredDevice, onChooseOther: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.add_selected_device),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = selected.ip,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = listOfNotNull(selected.productId, selected.version).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onChooseOther) {
                Text(stringResource(R.string.action_choose_other_device))
            }
        }
    }
}

@Composable
private fun TestSection(
    state: AddDeviceUiState,
    onTest: () -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(
            onClick = onTest,
            enabled = !state.testing && state.localKey.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.add_test_connection))
        }
        if (state.testing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = stringResource(R.string.add_testing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        state.testError?.let { error ->
            Text(
                text = stringResource(R.string.add_test_failed, error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        state.testDps?.let { dps ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.add_test_success),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.add_test_preview),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dps.toSortedMap().forEach { (dpId, value) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.dp_label, dpId),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = value.render(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(2f),
                            )
                        }
                    }
                }
            }
        }
        Button(
            onClick = onAdd,
            enabled = state.testDps != null && state.name.isNotBlank() &&
                state.localKey.isNotBlank() && !state.adding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.add_device_button))
        }
        if (state.testDps == null) {
            Text(
                text = stringResource(R.string.add_test_first),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
