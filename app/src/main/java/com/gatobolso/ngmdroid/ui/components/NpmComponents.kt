package com.gatobolso.ngmdroid.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.model.Certificate
import com.gatobolso.ngmdroid.model.CertificateRef
import com.gatobolso.ngmdroid.model.DnsProvider
import com.gatobolso.ngmdroid.model.HostMeta
import com.gatobolso.ngmdroid.ui.theme.NGMDroidTheme
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.ui.theme.ThemeMode
import com.gatobolso.ngmdroid.util.LocaleHelper
import com.gatobolso.ngmdroid.util.NpmUtils

@Composable
fun NpmLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_npm_logo),
        contentDescription = stringResource(R.string.brand_title),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorField(modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val currentTag = LocaleHelper.currentLanguageTag()
    val currentOption = LocaleHelper.supportedLanguages.firstOrNull { it.tag == currentTag }
        ?: LocaleHelper.supportedLanguages.first()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = stringResource(currentOption.labelRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.language_label)) },
            leadingIcon = { Icon(Icons.Outlined.Language, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LocaleHelper.supportedLanguages.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.labelRes),
                            fontWeight = if (option.tag == currentTag) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        if (option.tag != currentTag) {
                            LocaleHelper.setLanguage(option.tag)
                        }
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NpmLogoPreview() {
    NGMDroidTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            NpmLogo(modifier = Modifier.size(120.dp))
        }
    }
}

@Composable
fun NpmHeaderBar(
    session: AppSessionState,
    themeMode: ThemeMode,
    canNavigateBack: Boolean = false,
    onBack: () -> Unit = {},
    onRefresh: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenProfile: () -> Unit,
    onRestoreAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val user = session.currentUser
    val avatarUrl = remember(user?.avatar) { NpmUtils.normalizeAvatarUrl(user?.avatar) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canNavigateBack) {
                    IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                NpmLogo(modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.brand_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (session.versionCheck?.updateAvailable == true) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusWarning.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.header_update_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusWarning,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    val defaultServerName = stringResource(R.string.header_server_default)
                    Text(
                        text = buildString {
                            append(session.activeProfile?.name ?: defaultServerName)
                            session.health?.version?.let { append(" • v$it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (session.impersonatedFromToken != null) {
                    IconButton(onClick = onRestoreAdmin, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.Restore,
                            contentDescription = stringResource(R.string.header_return_admin),
                            tint = StatusWarning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !session.isRefreshingData,
                    modifier = Modifier.size(34.dp)
                ) {
                    if (session.isRefreshingData) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.common_refresh),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = onCycleTheme, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = when (themeMode) {
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        },
                        contentDescription = stringResource(R.string.header_theme),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                Surface(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(onClick = onOpenProfile),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = user?.name ?: "",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (user?.nickname?.firstOrNull()
                                    ?: user?.name?.firstOrNull()
                                    ?: 'U').uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenEditorScaffold(
    title: String,
    isWorking: Boolean = false,
    actionLabel: String? = stringResource(R.string.common_save),
    actionEnabled: Boolean = true,
    onBack: () -> Unit,
    onAction: (() -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(enabled = !isWorking, onBack = onBack)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isWorking) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    if (onAction != null && !actionLabel.isNullOrBlank()) {
                        Button(
                            onClick = onAction,
                            enabled = !isWorking && actionEnabled,
                            colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            if (isWorking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(actionLabel)
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val baseModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .imePadding()
        if (scrollable) {
            Column(
                modifier = baseModifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        } else {
            Column(
                modifier = baseModifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@Composable
fun ConfirmDeleteScreen(
    title: String,
    message: String,
    isWorking: Boolean = false,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    FullScreenEditorScaffold(
        title = title,
        isWorking = isWorking,
        actionLabel = null,
        onBack = onBack,
        scrollable = false
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = StatusError.copy(alpha = 0.14f),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        enabled = !isWorking,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.common_cancel))
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = !isWorking,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.common_delete))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DomainChipsInput(
    domains: List<String>,
    pendingText: String,
    onPendingTextChange: (String) -> Unit,
    onDomainsChange: (List<String>) -> Unit,
    label: String = stringResource(R.string.hosts_domain_names),
    placeholder: String = "example.com",
    modifier: Modifier = Modifier
) {
    fun commitPending() {
        val parts = pendingText.split(",", " ", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (parts.isNotEmpty()) {
            onDomainsChange((domains + parts).distinct())
            onPendingTextChange("")
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = pendingText,
                onValueChange = { input ->
                    if (input.endsWith(",") || input.endsWith("\n")) {
                        val cleaned = input.dropLast(1).trim()
                        if (cleaned.isNotBlank()) {
                            onDomainsChange((domains + cleaned).distinct())
                        }
                        onPendingTextChange("")
                    } else {
                        onPendingTextChange(input)
                    }
                },
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { commitPending() }),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { commitPending() }) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.common_add))
            }
        }
        if (domains.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                domains.forEach { domain ->
                    InputChip(
                        selected = true,
                        onClick = {},
                        label = { Text(domain, style = MaterialTheme.typography.labelMedium) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remove $domain",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDomainsChange(domains - domain) }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LabeledSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun QrCodeImage(
    content: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(content) { NpmUtils.generateQrBitmap(content, 512) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "2FA QR Code",
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
        )
    }
}

data class SslFormState(
    val selectedCertId: Int = 0, // 0 = None, -1 = Request New LE, >0 = existing cert
    val sslForced: Boolean = false,
    val http2Support: Boolean = false,
    val hstsEnabled: Boolean = false,
    val hstsSubdomains: Boolean = false,
    val dnsChallenge: Boolean = false,
    val dnsProvider: String = "",
    val dnsCredentials: String = "",
    val propagationSeconds: String = "",
    val keyType: String = "ecdsa",
    val letsencryptEmail: String = "",
    val letsencryptAgree: Boolean = true
) {
    val hasCertificate: Boolean get() = selectedCertId != 0
    val certificateRef: CertificateRef
        get() = if (selectedCertId == -1) CertificateRef.New else CertificateRef.Id(selectedCertId.coerceAtLeast(0))

    fun toHostMeta(): HostMeta? {
        if (selectedCertId != -1) return null
        return HostMeta(
            letsencryptEmail = letsencryptEmail.trim().takeIf { it.isNotBlank() },
            letsencryptAgree = letsencryptAgree,
            dnsChallenge = dnsChallenge,
            dnsProvider = if (dnsChallenge) dnsProvider.takeIf { it.isNotBlank() } else null,
            dnsProviderCredentials = if (dnsChallenge) dnsCredentials.takeIf { it.isNotBlank() } else null,
            propagationSeconds = if (dnsChallenge) propagationSeconds.toIntOrNull() else null,
            keyType = keyType
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SslOptionsSection(
    state: SslFormState,
    onStateChange: (SslFormState) -> Unit,
    certificates: List<Certificate>,
    dnsProviders: List<DnsProvider>,
    showHttpOptions: Boolean = true,
    onLoadDnsProviders: () -> Unit = {},
    onTestHttpReachability: (() -> Unit)? = null,
    testResults: Map<String, String>? = null,
    isTestingHttp: Boolean = false
) {
    var certMenuExpanded by remember { mutableStateOf(false) }
    var dnsMenuExpanded by remember { mutableStateOf(false) }
    var keyTypeMenuExpanded by remember { mutableStateOf(false) }

    val selectedLabel = when (state.selectedCertId) {
        0 -> stringResource(R.string.common_none)
        -1 -> stringResource(R.string.ssl_request_new)
        else -> {
            val cert = certificates.firstOrNull { it.id == state.selectedCertId }
            cert?.let { "${it.niceName.ifBlank { it.domainNames.joinToString(", ") }} (${it.provider})" }
                ?: "Certificate #${state.selectedCertId}"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(
            expanded = certMenuExpanded,
            onExpandedChange = { certMenuExpanded = !certMenuExpanded }
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.ssl_certificate)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = certMenuExpanded) },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = certMenuExpanded,
                onDismissRequest = { certMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.common_none)) },
                    onClick = {
                        certMenuExpanded = false
                        onStateChange(
                            state.copy(
                                selectedCertId = 0,
                                sslForced = false,
                                http2Support = false,
                                hstsEnabled = false,
                                hstsSubdomains = false
                            )
                        )
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.ssl_request_new),
                            fontWeight = FontWeight.SemiBold,
                            color = NpmTeal
                        )
                    },
                    onClick = {
                        certMenuExpanded = false
                        onStateChange(state.copy(selectedCertId = -1))
                    }
                )
                if (certificates.isNotEmpty()) {
                    HorizontalDivider()
                }
                certificates.forEach { cert ->
                    val name = cert.niceName.ifBlank { cert.domainNames.joinToString(", ") }
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(name, fontWeight = FontWeight.Medium)
                                Text(
                                    stringResource(
                                        R.string.ssl_expires_fmt,
                                        cert.provider,
                                        NpmUtils.formatDate(cert.expiresOn)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            certMenuExpanded = false
                            onStateChange(state.copy(selectedCertId = cert.id))
                        }
                    )
                }
            }
        }

        if (showHttpOptions) {
            val sslEnabled = state.hasCertificate
            LabeledSwitchRow(
                title = stringResource(R.string.ssl_force_ssl),
                checked = state.sslForced,
                enabled = sslEnabled,
                onCheckedChange = { onStateChange(state.copy(sslForced = it)) }
            )
            LabeledSwitchRow(
                title = stringResource(R.string.ssl_http2),
                checked = state.http2Support,
                enabled = sslEnabled,
                onCheckedChange = { onStateChange(state.copy(http2Support = it)) }
            )
            LabeledSwitchRow(
                title = stringResource(R.string.ssl_hsts),
                checked = state.hstsEnabled,
                enabled = sslEnabled,
                onCheckedChange = {
                    onStateChange(
                        state.copy(
                            hstsEnabled = it,
                            hstsSubdomains = if (!it) false else state.hstsSubdomains
                        )
                    )
                }
            )
            LabeledSwitchRow(
                title = stringResource(R.string.ssl_hsts_subdomains),
                checked = state.hstsSubdomains,
                enabled = sslEnabled && state.hstsEnabled,
                onCheckedChange = { onStateChange(state.copy(hstsSubdomains = it)) }
            )
        }

        if (state.selectedCertId == -1) {
            HorizontalDivider()
            Text(
                text = stringResource(R.string.ssl_new_le_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.letsencryptEmail,
                onValueChange = { onStateChange(state.copy(letsencryptEmail = it)) },
                label = { Text(stringResource(R.string.ssl_le_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = keyTypeMenuExpanded,
                onExpandedChange = { keyTypeMenuExpanded = !keyTypeMenuExpanded }
            ) {
                OutlinedTextField(
                    value = if (state.keyType == "rsa") stringResource(R.string.ssl_key_rsa)
                    else stringResource(R.string.ssl_key_ecdsa),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.ssl_key_type)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = keyTypeMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = keyTypeMenuExpanded,
                    onDismissRequest = { keyTypeMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ssl_key_ecdsa)) },
                        onClick = {
                            keyTypeMenuExpanded = false
                            onStateChange(state.copy(keyType = "ecdsa"))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ssl_key_rsa)) },
                        onClick = {
                            keyTypeMenuExpanded = false
                            onStateChange(state.copy(keyType = "rsa"))
                        }
                    )
                }
            }

            LabeledSwitchRow(
                title = stringResource(R.string.ssl_dns_challenge),
                subtitle = stringResource(R.string.ssl_dns_challenge_desc),
                checked = state.dnsChallenge,
                onCheckedChange = { enabled ->
                    if (enabled) onLoadDnsProviders()
                    onStateChange(state.copy(dnsChallenge = enabled))
                }
            )

            if (state.dnsChallenge) {
                val selectedDns = dnsProviders.firstOrNull { it.id == state.dnsProvider }
                ExposedDropdownMenuBox(
                    expanded = dnsMenuExpanded,
                    onExpandedChange = {
                        if (dnsProviders.isEmpty()) onLoadDnsProviders()
                        dnsMenuExpanded = !dnsMenuExpanded
                    }
                ) {
                    OutlinedTextField(
                        value = selectedDns?.name ?: state.dnsProvider.ifBlank {
                            stringResource(R.string.ssl_dns_select_provider)
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.ssl_dns_provider)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dnsMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = dnsMenuExpanded,
                        onDismissRequest = { dnsMenuExpanded = false }
                    ) {
                        dnsProviders.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(provider.name) },
                                onClick = {
                                    dnsMenuExpanded = false
                                    onStateChange(
                                        state.copy(
                                            dnsProvider = provider.id,
                                            dnsCredentials = provider.credentials
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.dnsCredentials,
                    onValueChange = { onStateChange(state.copy(dnsCredentials = it)) },
                    label = { Text(stringResource(R.string.ssl_dns_credentials)) },
                    minLines = 3,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.propagationSeconds,
                    onValueChange = { ch ->
                        if (ch.all { it.isDigit() }) {
                            onStateChange(state.copy(propagationSeconds = ch))
                        }
                    },
                    label = { Text(stringResource(R.string.ssl_propagation_seconds)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (onTestHttpReachability != null) {
                OutlinedButton(
                    onClick = onTestHttpReachability,
                    enabled = !isTestingHttp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTestingHttp) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ssl_testing_reachability))
                    } else {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ssl_test_reachability))
                    }
                }
                if (!testResults.isNullOrEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            testResults.forEach { (domain, status) ->
                                val ok = status == "ok"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(domain, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        text = if (ok) stringResource(R.string.ssl_status_ok) else status,
                                        color = if (ok) StatusSuccess else StatusError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStateChange(state.copy(letsencryptAgree = !state.letsencryptAgree)) }
            ) {
                Checkbox(
                    checked = state.letsencryptAgree,
                    onCheckedChange = { onStateChange(state.copy(letsencryptAgree = it)) }
                )
                Text(
                    text = stringResource(R.string.ssl_agree_tos),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
