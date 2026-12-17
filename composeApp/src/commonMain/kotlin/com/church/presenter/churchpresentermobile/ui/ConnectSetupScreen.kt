package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.composables.field.TextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_wifi
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.ExperimentalMaterial3Api
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.connect_setup_connected
import com.church.presenter.churchpresentermobile.strings.connect_setup_done_button
import com.church.presenter.churchpresentermobile.strings.connect_setup_intro
import com.church.presenter.churchpresentermobile.strings.connect_setup_manual_apply_button
import com.church.presenter.churchpresentermobile.strings.connect_setup_manual_entry_toggle
import com.church.presenter.churchpresentermobile.strings.connect_setup_no_camera_note
import com.church.presenter.churchpresentermobile.strings.connect_setup_scan_instead_toggle
import com.church.presenter.churchpresentermobile.strings.connect_setup_skip_button
import com.church.presenter.churchpresentermobile.strings.connect_setup_skip_note
import com.church.presenter.churchpresentermobile.strings.connect_setup_step1_body
import com.church.presenter.churchpresentermobile.strings.connect_setup_step1_title
import com.church.presenter.churchpresentermobile.strings.connect_setup_step2_body
import com.church.presenter.churchpresentermobile.strings.connect_setup_step2_title
import com.church.presenter.churchpresentermobile.strings.connect_setup_step3_body
import com.church.presenter.churchpresentermobile.strings.connect_setup_step3_title
import com.church.presenter.churchpresentermobile.strings.connect_setup_subtitle
import com.church.presenter.churchpresentermobile.strings.connect_setup_title
import com.church.presenter.churchpresentermobile.strings.settings_host_empty
import com.church.presenter.churchpresentermobile.strings.settings_host_label
import com.church.presenter.churchpresentermobile.strings.settings_host_placeholder
import com.church.presenter.churchpresentermobile.strings.settings_api_key_label
import com.church.presenter.churchpresentermobile.strings.settings_api_key_placeholder
import com.church.presenter.churchpresentermobile.strings.settings_invalid_port
import com.church.presenter.churchpresentermobile.strings.settings_port_label
import com.church.presenter.churchpresentermobile.strings.settings_port_placeholder
import com.church.presenter.churchpresentermobile.DeepLinkHandler
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen onboarding screen that walks users through scanning the
 * connection QR code from ChurchPresenter desktop to configure server
 * IP, port, and optional API key.
 *
 * @param appSettings Shared [AppSettings] — written directly when QR is scanned.
 * @param onDone      Called when the user taps "Done".
 * @param onSkip      Called when the user taps "Skip for now".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectSetupScreen(
    appSettings: AppSettings,
    onDone: () -> Unit,
    onSkip: () -> Unit,
) {
    // Track whether a valid QR was scanned (or manually applied) this session
    var scannedHost by remember { mutableStateOf("") }
    var scannedPort by remember { mutableStateOf(0) }
    val connected = scannedHost.isNotBlank()

    // Manual entry fallback — shown automatically when no camera is available,
    // or on demand if the user prefers not to scan.
    val cameraAvailable = hasCameraAvailable()
    var showManualEntry by remember(cameraAvailable) { mutableStateOf(!cameraAvailable) }
    var hostInput by remember { mutableStateOf(appSettings.host) }
    var portInput by remember { mutableStateOf(appSettings.port.toString()) }
    var apiKeyInput by remember { mutableStateOf(appSettings.apiKey) }
    var manualHostError by remember { mutableStateOf<String?>(null) }
    var manualPortError by remember { mutableStateOf<String?>(null) }

    val hostEmptyError   = stringResource(Res.string.settings_host_empty)
    val invalidPortError = stringResource(Res.string.settings_invalid_port)

    fun applyManualEntry() {
        val host = hostInput.trim()
        val port = portInput.trim().toIntOrNull()
        manualHostError = if (host.isBlank()) hostEmptyError else null
        manualPortError = if (port == null || port !in 1..65535) invalidPortError else null
        if (manualHostError == null && manualPortError == null && port != null) {
            appSettings.host = host
            appSettings.port = port
            appSettings.apiKey = apiKeyInput.trim()
            scannedHost = host
            scannedPort = port
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(Res.string.connect_setup_title),
                            style = AppTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(Res.string.connect_setup_subtitle),
                            style = AppTheme.typography.caption,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    StandardButton(
                        text = stringResource(Res.string.connect_setup_skip_button),
                        onClick = onSkip,
                        modifier = Modifier.testTag(UiTags.CONNECT_SKIP_TOP),
                        hierarchy = ButtonHierarchy.Tertiary,
                        intent = ButtonIntent.Neutral,
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)
        ) {

            // ── Hero intro row ─────────────────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = vectorResource(IconsRes.drawable.ic_wifi),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = stringResource(Res.string.connect_setup_intro),
                    style = AppTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            // ── Step 1 ─────────────────────────────────────────────────────────
            ConnectStep(number = "1", title = stringResource(Res.string.connect_setup_step1_title)) {
                Text(
                    text = stringResource(Res.string.connect_setup_step1_body),
                    style = AppTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── Step 2 ─────────────────────────────────────────────────────────
            ConnectStep(number = "2", title = stringResource(Res.string.connect_setup_step2_title)) {
                Text(
                    text = stringResource(Res.string.connect_setup_step2_body),
                    style = AppTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── Step 3 — Scan or enter manually ─────────────────────────────────
            ConnectStep(number = "3", title = stringResource(Res.string.connect_setup_step3_title)) {
                Text(
                    text = stringResource(Res.string.connect_setup_step3_body),
                    style = AppTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(AppTheme.spacing.spacing10))

                if (!showManualEntry) {
                    QrScanButton(
                        // The same parse the settings sheet's scanner and the
                        // OS-level link use, so a code that works in one place
                        // works in all of them.
                        onScanned = { url ->
                            if (DeepLinkHandler.handle(url, appSettings)) {
                                scannedHost = appSettings.host
                                scannedPort = appSettings.port
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing06))
                    StandardButton(
                        text = stringResource(Res.string.connect_setup_manual_entry_toggle),
                        onClick = { showManualEntry = true },
                        hierarchy = ButtonHierarchy.Tertiary,
                    )
                } else {
                    if (!cameraAvailable) {
                        Text(
                            text = stringResource(Res.string.connect_setup_no_camera_note),
                            style = AppTheme.typography.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag(UiTags.CONNECT_NO_CAMERA),
                        )
                        Spacer(Modifier.height(AppTheme.spacing.spacing08))
                    }
                    TextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONNECT_HOST),
                        label = stringResource(Res.string.settings_host_label),
                        placeholder = stringResource(Res.string.settings_host_placeholder),
                        error = manualHostError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing08))
                    TextField(
                        value = portInput,
                        onValueChange = { portInput = it },
                        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONNECT_PORT),
                        label = stringResource(Res.string.settings_port_label),
                        placeholder = stringResource(Res.string.settings_port_placeholder),
                        error = manualPortError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing08))
                    TextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONNECT_API_KEY),
                        label = stringResource(Res.string.settings_api_key_label),
                        placeholder = stringResource(Res.string.settings_api_key_placeholder),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing08))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StandardButton(
                            text = stringResource(Res.string.connect_setup_manual_apply_button),
                            onClick = { applyManualEntry() },
                            modifier = Modifier.testTag(UiTags.CONNECT_APPLY),
                        )
                        if (cameraAvailable) {
                            StandardButton(
                                text = stringResource(Res.string.connect_setup_scan_instead_toggle),
                                onClick = { showManualEntry = false },
                                hierarchy = ButtonHierarchy.Tertiary,
                            )
                        }
                    }
                }

                // Success banner shown after a successful scan or manual apply
                if (connected) {
                    Spacer(Modifier.height(AppTheme.spacing.spacing08))
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONNECT_CONNECTED)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = AppTheme.spacing.spacing12,
                                vertical = AppTheme.spacing.spacing10,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)
                        ) {
                            Icon(
                                imageVector = vectorResource(IconsRes.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    Res.string.connect_setup_connected,
                                    scannedHost,
                                    scannedPort.toString()
                                ),
                                style = AppTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // ── Done / Skip buttons ────────────────────────────────────────────
            StandardButton(
                text = stringResource(Res.string.connect_setup_done_button),
                onClick = onDone,
                modifier = Modifier.testTag(UiTags.CONNECT_DONE),
                icon = vectorResource(IconsRes.drawable.ic_check),
                fullWidth = true,
            )

            StandardButton(
                text = stringResource(Res.string.connect_setup_skip_button),
                onClick = onSkip,
                modifier = Modifier.testTag(UiTags.CONNECT_SKIP),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                fullWidth = true,
            )

            Text(
                text = stringResource(Res.string.connect_setup_skip_note),
                style = AppTheme.typography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing08))
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun ConnectStep(
    number: String,
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    style = AppTheme.typography.labelSmallBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Text(
                text = title,
                style = AppTheme.typography.titleSmallSemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                overflow = TextOverflow.Ellipsis,
                maxLines = 2
            )
        }
        Column(modifier = Modifier.padding(start = AppTheme.spacing.spacing36)) {
            content()
        }
    }
}

