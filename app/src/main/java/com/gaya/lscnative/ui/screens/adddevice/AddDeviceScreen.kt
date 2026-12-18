package com.gaya.lscnative.ui.screens.adddevice

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.Space
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import app.kit.ui.SettingsGroup
import com.gaya.lscnative.R
import com.gaya.lscnative.core.TuyaProtocolVersion
import com.gaya.lscnative.core.model.DiscoveredDevice
import com.gaya.lscnative.ui.components.CollectCloseEvents
import com.gaya.lscnative.ui.components.CollectSnackbarMessages
import com.gaya.lscnative.ui.components.ExpandableRow
import com.gaya.lscnative.ui.components.MediumButton
import com.gaya.lscnative.ui.components.VisibilityToggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddDeviceScreen(viewModel: AddDeviceViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    CollectSnackbarMessages(snackbarHostState, viewModel.uiMessages)
    CollectCloseEvents(viewModel.closeEvents, onBack)
    var showImport by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.accountImportedEvents.collect { showImport = false } }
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
    val openFile = { importPicker.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
    val selected = state.selected
    BackHandler(enabled = selected != null, onBack = viewModel::clearSelection)

    Scaffold(
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.add_title)) },
                subtitle = {
                    Text(
                        when {
                            selected != null -> selected.ip
                            state.scanning -> stringResource(R.string.scan_running)
                            else -> pluralStringResource(R.plurals.scan_finished_count, state.found.size, state.found.size)
                        },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (selected != null) viewModel.clearSelection() else onBack() },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (selected == null) {
                        IconButton(onClick = viewModel::rescan, enabled = !state.scanning, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_refresh), contentDescription = stringResource(R.string.action_scan_again))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (selected == null && state.scanning) {
                val scanning = stringResource(R.string.scan_running)
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.ScreenMargin)
                        .semantics { contentDescription = scanning },
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.ScreenMargin, vertical = Space.S16),
                verticalArrangement = Arrangement.spacedBy(Space.S24),
            ) {
                if (selected == null) {
                    ChooseDevice(
                        state = state,
                        onSelect = viewModel::selectDevice,
                        onImport = { showImport = true },
                        onOpenFile = openFile,
                        viewModel = viewModel,
                    )
                } else {
                    Connect(state = state, selected = selected, viewModel = viewModel)
                }
            }
        }
    }

    if (showImport) {
        ModalBottomSheet(
            onDismissRequest = { showImport = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        ) {
            ImportSheet(
                state = state,
                viewModel = viewModel,
                onOpenFile = {
                    showImport = false
                    openFile()
                },
            )
        }
    }
}

@Composable
private fun ChooseDevice(
    state: AddDeviceUiState,
    onSelect: (DiscoveredDevice) -> Unit,
    onImport: () -> Unit,
    onOpenFile: () -> Unit,
    viewModel: AddDeviceViewModel,
) {
    var manualExpanded by rememberSaveable { mutableStateOf(false) }
    Text(
        text = stringResource(R.string.scan_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SettingsGroup(title = stringResource(R.string.scan_found)) {
        if (state.found.isEmpty() && !state.scanning) {
            Text(
                text = stringResource(R.string.scan_none_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Space.S8),
            )
        }
        state.found.forEachIndexed { index, discovered ->
            val added = discovered.gwId in state.savedIds || discovered.ip in state.savedIps
            FoundRow(discovered, added, index, state.found.size) { onSelect(discovered) }
        }
    }
    SettingsGroup(title = stringResource(R.string.add_other_ways)) {
        WayRow(R.drawable.ic_cloud_download, R.string.import_account_row, R.string.import_account_row_summary, 0, onImport)
        WayRow(R.drawable.ic_upload_file, R.string.import_file_row, R.string.import_file_row_summary, 1, onOpenFile)
        ExpandableRow(
            title = stringResource(R.string.manual_entry_title),
            summary = stringResource(R.string.manual_entry_summary),
            expanded = manualExpanded,
            onExpandedChange = { manualExpanded = it },
            index = 2,
            count = 3,
            icon = R.drawable.ic_keyboard,
        ) {
            ManualEntry(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun FoundRow(discovered: DiscoveredDevice, added: Boolean, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        enabled = !added,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        leadingContent = { RouterAvatar() },
        supportingContent = { Text(listOfNotNull(discovered.productId ?: discovered.gwId, discovered.version).joinToString(" · ")) },
        trailingContent = {
            if (added) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                    Text(
                        stringResource(R.string.add_added),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Space.S8, vertical = Space.S4),
                    )
                }
            } else {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
            }
        },
    ) {
        Text(discovered.ip)
    }
}

@Composable
private fun RouterAvatar() {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = CircleShape, modifier = Modifier.size(40.dp)) {
        Icon(
            painterResource(R.drawable.ic_router),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(Space.S8),
        )
    }
}

@Composable
private fun WayRow(icon: Int, title: Int, summary: Int, index: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, 3),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        supportingContent = { Text(stringResource(summary)) },
        trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
    ) {
        Text(stringResource(title))
    }
}

@Composable
private fun ManualEntry(state: AddDeviceUiState, viewModel: AddDeviceViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
        OutlinedTextField(
            value = state.manualIp,
            onValueChange = viewModel::setManualIp,
            singleLine = true,
            label = { Text(stringResource(R.string.manual_entry_ip_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.manualDeviceId,
            onValueChange = viewModel::setManualDeviceId,
            singleLine = true,
            label = { Text(stringResource(R.string.manual_entry_device_id_label)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.manual_entry_version_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val versions = TuyaProtocolVersion.entries
        ChoiceButtons(
            choices = versions.map { Choice(it.wireTag) },
            selected = versions.indexOf(state.manualVersion),
            onSelect = { viewModel.setManualVersion(versions[it]) },
        )
        OutlinedButton(
            onClick = viewModel::useManualDevice,
            enabled = state.manualIp.isNotBlank() && state.manualDeviceId.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.manual_entry_use))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColumnScope.Connect(state: AddDeviceUiState, selected: DiscoveredDevice, viewModel: AddDeviceViewModel) {
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    Column {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(Space.S16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.S16),
            ) {
                RouterAvatar()
                Column {
                    Text(selected.ip, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(selected.productId ?: selected.gwId, selected.version).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        TextButton(onClick = viewModel::clearSelection) { Text(stringResource(R.string.action_choose_other_device)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::setName,
            singleLine = true,
            label = { Text(stringResource(R.string.add_name_label)) },
            isError = state.name.isBlank(),
            supportingText = if (state.name.isBlank()) {
                { Text(stringResource(R.string.add_name_support)) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.localKey,
            onValueChange = viewModel::setLocalKey,
            singleLine = true,
            label = { Text(stringResource(R.string.add_local_key_label)) },
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { VisibilityToggle(visible = keyVisible, onToggle = { keyVisible = !keyVisible }) },
            supportingText = { Text(stringResource(R.string.add_local_key_support)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        MediumButton(
            onClick = viewModel::testConnection,
            enabled = !state.testing && state.localKey.isNotBlank(),
            tonal = true,
            icon = if (state.testing) null else R.drawable.ic_lan,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.testing) {
                LoadingIndicator(Modifier.size(24.dp))
                Spacer(Modifier.width(Space.S8))
                Text(stringResource(R.string.add_testing))
            } else {
                Text(stringResource(R.string.add_test_connection))
            }
        }
        state.testError?.let { error ->
            Text(
                text = stringResource(R.string.add_test_failed, error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        state.testDps?.let { dps -> TestResult(dps.toSortedMap().map { (dpId, value) -> "$dpId · ${value.render()}" }) }
        MediumButton(
            onClick = viewModel::addDevice,
            enabled = state.testDps != null && state.name.isNotBlank() && state.localKey.isNotBlank() && !state.adding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.add_device_button))
        }
        if (state.testDps == null) {
            Text(
                text = stringResource(R.string.add_test_first),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TestResult(points: List<String>) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Space.S16), verticalArrangement = Arrangement.spacedBy(Space.S8)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S8)) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(stringResource(R.string.add_test_success), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                stringResource(R.string.add_test_preview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.S8), verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                points.forEach { point ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            point,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = Space.S8, vertical = Space.S4),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportSheet(state: AddDeviceUiState, viewModel: AddDeviceViewModel, onOpenFile: () -> Unit) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.S24, end = Space.S24, bottom = Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S12),
    ) {
        Text(stringResource(R.string.import_account_button), style = MaterialTheme.typography.headlineSmall)
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = MaterialTheme.shapes.large,
        ) {
            Row(Modifier.padding(Space.S16), horizontalArrangement = Arrangement.spacedBy(Space.S12)) {
                Icon(painterResource(R.drawable.ic_cloud), contentDescription = null)
                Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
                    Text(stringResource(R.string.import_notice_title), style = MaterialTheme.typography.titleSmallEmphasized)
                    Text(stringResource(R.string.import_notice_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        OutlinedTextField(
            value = state.accountEmail,
            onValueChange = viewModel::setAccountEmail,
            singleLine = true,
            label = { Text(stringResource(R.string.import_account_email_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.accountPassword,
            onValueChange = viewModel::setAccountPassword,
            singleLine = true,
            label = { Text(stringResource(R.string.import_account_password_label)) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { VisibilityToggle(visible = passwordVisible, onToggle = { passwordVisible = !passwordVisible }) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = state.accountError != null,
            supportingText = state.accountError?.let { error -> { Text(stringResource(R.string.import_account_failed, error)) } },
            modifier = Modifier.fillMaxWidth(),
        )
        MediumButton(
            onClick = viewModel::importFromAccount,
            enabled = state.accountEmail.isNotBlank() && state.accountPassword.isNotBlank() && !state.accountImporting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.accountImporting) {
                LoadingIndicator(Modifier.size(24.dp))
                Spacer(Modifier.width(Space.S8))
                Text(stringResource(R.string.import_account_running))
            } else {
                Text(stringResource(R.string.import_account_button))
            }
        }
        TextButton(onClick = onOpenFile, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.import_open_file_instead))
        }
        Spacer(Modifier.height(Space.S8))
    }
}
