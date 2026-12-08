package com.gatobolso.ngmdroid.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.Certificate
import com.gatobolso.ngmdroid.model.CreateLetsEncryptCertificateRequest
import com.gatobolso.ngmdroid.model.HostMeta
import com.gatobolso.ngmdroid.ui.components.DomainChipsInput
import com.gatobolso.ngmdroid.ui.components.FullScreenEditorScaffold
import com.gatobolso.ngmdroid.ui.components.LabeledSwitchRow
import com.gatobolso.ngmdroid.ui.components.StatusPill
import com.gatobolso.ngmdroid.ui.theme.NpmCertPurple
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.util.NpmUtils
import com.gatobolso.ngmdroid.util.UiText
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.launch
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CertificatesScreen(
    repository: NpmRepository,
    session: AppSessionState,
    onAddCertificate: () -> Unit,
    onDeleteCertificate: (Certificate) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canManage = session.currentUser?.canManage("certificates") == true

    var searchQuery by remember { mutableStateOf("") }
    var renewingId by remember { mutableStateOf<Int?>(null) }
    var downloadingId by remember { mutableStateOf<Int?>(null) }

    val filtered = remember(session.certificates, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.certificates
        else session.certificates.filter { cert ->
            cert.niceName.lowercase().contains(q) ||
                cert.provider.lowercase().contains(q) ||
                cert.domainNames.any { it.lowercase().contains(q) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.certs_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (searchQuery.isBlank()) R.string.certs_empty else R.string.certs_empty_matching
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { cert ->
                        val daysLeft = NpmUtils.daysUntilExpiry(cert.expiresOn)
                        val isLe = cert.provider.equals("letsencrypt", ignoreCase = true)
                        val title = cert.niceName.ifBlank {
                            cert.domainNames.joinToString(", ").ifBlank { "Certificate #${cert.id}" }
                        }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (cert.domainNames.isNotEmpty()) {
                                            Text(
                                                text = cert.domainNames.joinToString(", "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = stringResource(
                                            if (isLe) R.string.certs_le else R.string.certs_custom
                                        ),
                                        color = if (isLe) NpmTeal else NpmCertPurple
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val expiryText = NpmUtils.formatDate(cert.expiresOn)
                                    val (expLabel, expColor) = when {
                                        daysLeft == null -> stringResource(R.string.certs_expires_fmt, expiryText) to MaterialTheme.colorScheme.onSurfaceVariant
                                        daysLeft < 0 -> stringResource(R.string.certs_expired_fmt, expiryText) to StatusError
                                        daysLeft <= 30 -> stringResource(R.string.certs_expires_in_fmt, daysLeft, expiryText) to StatusWarning
                                        else -> stringResource(R.string.certs_valid_fmt, daysLeft, expiryText) to StatusSuccess
                                    }
                                    StatusPill(expLabel, expColor)

                                    if (cert.inUseCount > 0) {
                                        val parts = buildList {
                                            if (cert.proxyHosts.isNotEmpty()) add("${cert.proxyHosts.size} Proxy")
                                            if (cert.redirectionHosts.isNotEmpty()) add("${cert.redirectionHosts.size} Redir")
                                            if (cert.deadHosts.isNotEmpty()) add("${cert.deadHosts.size} 404")
                                            if (cert.streams.isNotEmpty()) add("${cert.streams.size} Stream")
                                        }.joinToString(", ")
                                        StatusPill(
                                            stringResource(R.string.certs_in_use_fmt, parts),
                                            MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        StatusPill(
                                            stringResource(R.string.certs_inactive),
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (cert.meta.dnsChallenge == true) {
                                        StatusPill("DNS: ${cert.meta.dnsProvider ?: "yes"}", NpmCertPurple)
                                    }
                                }

                                if (canManage) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cert.owner?.let {
                                                stringResource(R.string.common_owner_fmt, it.name.ifBlank { it.email })
                                            }.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isLe) {
                                                IconButton(
                                                    onClick = {
                                                        renewingId = cert.id
                                                        scope.launch {
                                                            repository.renewCertificate(cert.id)
                                                            renewingId = null
                                                        }
                                                    },
                                                    enabled = renewingId == null
                                                ) {
                                                    if (renewingId == cert.id) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                    } else {
                                                        Icon(
                                                            Icons.Outlined.Autorenew,
                                                            contentDescription = stringResource(R.string.certs_renew)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        downloadingId = cert.id
                                                        scope.launch {
                                                            val res = repository.downloadCertificateZip(cert.id)
                                                            downloadingId = null
                                                            res.onSuccess { bytes ->
                                                                NpmUtils.shareBytesAsFile(
                                                                    context = context,
                                                                    fileName = "certificate-${cert.id}.zip",
                                                                    mimeType = "application/zip",
                                                                    bytes = bytes
                                                                )
                                                            }
                                                        }
                                                    },
                                                    enabled = downloadingId == null
                                                ) {
                                                    if (downloadingId == cert.id) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                    } else {
                                                        Icon(
                                                            Icons.Outlined.Download,
                                                            contentDescription = stringResource(R.string.certs_download_zip)
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeleteCertificate(cert) },
                                                enabled = cert.inUseCount == 0
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = stringResource(R.string.common_delete),
                                                    tint = if (cert.inUseCount == 0) StatusError
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canManage) {
            FloatingActionButton(
                onClick = onAddCertificate,
                containerColor = NpmTeal,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.certs_add_title))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCertificateScreen(
    repository: NpmRepository,
    session: AppSessionState,
    initialCustom: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(if (initialCustom) 1 else 0) }

    // Let's Encrypt state
    var domains by remember { mutableStateOf(emptyList<String>()) }
    var pendingDomain by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(session.currentUser?.email.orEmpty()) }
    var keyType by remember { mutableStateOf("ecdsa") }
    var dnsChallenge by remember { mutableStateOf(false) }
    var dnsProvider by remember { mutableStateOf("") }
    var dnsCredentials by remember { mutableStateOf("") }
    var propagationSeconds by remember { mutableStateOf("") }
    var agreeTos by remember { mutableStateOf(true) }
    var keyTypeExpanded by remember { mutableStateOf(false) }
    var dnsMenuExpanded by remember { mutableStateOf(false) }
    var testResults by remember { mutableStateOf<Map<String, String>?>(null) }
    var isTesting by remember { mutableStateOf(false) }

    // Custom PEM state
    var niceName by remember { mutableStateOf("") }
    var certPem by remember { mutableStateOf("") }
    var keyPem by remember { mutableStateOf("") }
    var interPem by remember { mutableStateOf("") }
    var validationSummary by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    LaunchedEffect(Unit) {
        repository.loadDnsProvidersIfNeeded()
    }

    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { certPem = it }
        }
    }
    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { keyPem = it }
        }
    }
    val interPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { interPem = it }
        }
    }

    fun mergeDomains(): List<String> {
        val extra = pendingDomain.split(",", " ", "\n").map { it.trim() }.filter { it.isNotBlank() }
        return (domains + extra).distinct()
    }

    fun submit() {
        if (tabIndex == 0) {
            val finalDomains = mergeDomains()
            if (finalDomains.isEmpty()) {
                errorMsg = UiText.Resource(R.string.hosts_err_domain)
                return
            }
            if (!agreeTos) {
                errorMsg = UiText.Resource(R.string.hosts_err_tos)
                return
            }
            if (dnsChallenge && (dnsProvider.isBlank() || dnsCredentials.isBlank())) {
                errorMsg = UiText.Resource(R.string.hosts_err_dns)
                return
            }
            errorMsg = null
            isSubmitting = true
            scope.launch {
                val res = repository.createLetsEncryptCertificate(
                    CreateLetsEncryptCertificateRequest(
                        domainNames = finalDomains,
                        meta = HostMeta(
                            letsencryptEmail = email.trim().takeIf { it.isNotBlank() },
                            letsencryptAgree = agreeTos,
                            dnsChallenge = dnsChallenge,
                            dnsProvider = if (dnsChallenge) dnsProvider else null,
                            dnsProviderCredentials = if (dnsChallenge) dnsCredentials else null,
                            propagationSeconds = if (dnsChallenge) propagationSeconds.toIntOrNull() else null,
                            keyType = keyType
                        )
                    )
                )
                isSubmitting = false
                res.onSuccess { onBack() }
                res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to create certificate") }
            }
        } else {
            if (niceName.isBlank()) {
                errorMsg = UiText.Resource(R.string.certs_err_name)
                return
            }
            if (certPem.isBlank() || keyPem.isBlank()) {
                errorMsg = UiText.Resource(R.string.certs_err_pem_required)
                return
            }
            errorMsg = null
            isSubmitting = true
            scope.launch {
                val res = repository.createAndUploadCustomCertificate(
                    niceName = niceName.trim(),
                    certificatePem = certPem,
                    certificateKeyPem = keyPem,
                    intermediatePem = interPem.takeIf { it.isNotBlank() }
                )
                isSubmitting = false
                res.onSuccess { onBack() }
                res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to upload certificate") }
            }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(R.string.certs_add_title),
        isWorking = isSubmitting,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0,
                onClick = {
                    tabIndex = 0
                    errorMsg = null
                },
                text = { Text(stringResource(R.string.certs_tab_le)) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = {
                    tabIndex = 1
                    errorMsg = null
                },
                text = { Text(stringResource(R.string.certs_tab_custom)) }
            )
        }

        if (tabIndex == 0) {
            DomainChipsInput(
                domains = domains,
                pendingText = pendingDomain,
                onPendingTextChange = { pendingDomain = it },
                onDomainsChange = { domains = it }
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(stringResource(R.string.ssl_le_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = keyTypeExpanded,
                onExpandedChange = { keyTypeExpanded = !keyTypeExpanded }
            ) {
                OutlinedTextField(
                    value = stringResource(
                        if (keyType == "rsa") R.string.ssl_key_rsa else R.string.ssl_key_ecdsa
                    ),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.ssl_key_type)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = keyTypeExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = keyTypeExpanded,
                    onDismissRequest = { keyTypeExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ssl_key_ecdsa)) },
                        onClick = {
                            keyTypeExpanded = false
                            keyType = "ecdsa"
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ssl_key_rsa)) },
                        onClick = {
                            keyTypeExpanded = false
                            keyType = "rsa"
                        }
                    )
                }
            }

            LabeledSwitchRow(
                title = stringResource(R.string.ssl_dns_challenge),
                subtitle = stringResource(R.string.ssl_dns_challenge_desc),
                checked = dnsChallenge,
                onCheckedChange = { enabled ->
                    if (enabled) scope.launch { repository.loadDnsProvidersIfNeeded() }
                    dnsChallenge = enabled
                }
            )

            if (dnsChallenge) {
                val selectedDns = session.dnsProviders.firstOrNull { it.id == dnsProvider }
                ExposedDropdownMenuBox(
                    expanded = dnsMenuExpanded,
                    onExpandedChange = {
                        if (session.dnsProviders.isEmpty()) {
                            scope.launch { repository.loadDnsProvidersIfNeeded() }
                        }
                        dnsMenuExpanded = !dnsMenuExpanded
                    }
                ) {
                    OutlinedTextField(
                        value = selectedDns?.name ?: dnsProvider.ifBlank {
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
                        session.dnsProviders.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(provider.name) },
                                onClick = {
                                    dnsMenuExpanded = false
                                    dnsProvider = provider.id
                                    dnsCredentials = provider.credentials
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = dnsCredentials,
                    onValueChange = { dnsCredentials = it },
                    label = { Text(stringResource(R.string.ssl_dns_credentials)) },
                    minLines = 3,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = propagationSeconds,
                    onValueChange = { v -> if (v.all { it.isDigit() }) propagationSeconds = v },
                    label = { Text(stringResource(R.string.ssl_propagation_seconds)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedButton(
                    onClick = {
                        val list = mergeDomains()
                        if (list.isEmpty()) {
                            errorMsg = UiText.Resource(R.string.hosts_err_test_domains)
                            return@OutlinedButton
                        }
                        isTesting = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.testHttpReachability(list)
                            isTesting = false
                            res.onSuccess { testResults = it }
                            res.onFailure {
                                errorMsg = UiText.Dynamic(it.message ?: "Reachability test failed")
                            }
                        }
                    },
                    enabled = !isTesting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTesting) {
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
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            testResults!!.forEach { (domain, status) ->
                                val ok = status == "ok"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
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
                    .clickable { agreeTos = !agreeTos }
            ) {
                Checkbox(checked = agreeTos, onCheckedChange = { agreeTos = it })
                Text(
                    text = stringResource(R.string.ssl_agree_tos),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            OutlinedTextField(
                value = niceName,
                onValueChange = { niceName = it },
                label = { Text(stringResource(R.string.certs_custom_name)) },
                placeholder = { Text("My Custom Cert") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.certs_custom_cert_pem), style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { certPicker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.certs_load_file))
                }
            }
            OutlinedTextField(
                value = certPem,
                onValueChange = { certPem = it },
                placeholder = { Text("-----BEGIN CERTIFICATE-----") },
                minLines = 4,
                maxLines = 8,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.certs_custom_key_pem), style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { keyPicker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.certs_load_file))
                }
            }
            OutlinedTextField(
                value = keyPem,
                onValueChange = { keyPem = it },
                placeholder = { Text("-----BEGIN PRIVATE KEY-----") },
                minLines = 4,
                maxLines = 8,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.certs_custom_inter_pem), style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { interPicker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.certs_load_file))
                }
            }
            OutlinedTextField(
                value = interPem,
                onValueChange = { interPem = it },
                placeholder = { Text("-----BEGIN CERTIFICATE-----") },
                minLines = 3,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth()
            )

            val validPemText = stringResource(R.string.certs_valid_pem)
            OutlinedButton(
                onClick = {
                    if (certPem.isBlank() || keyPem.isBlank()) {
                        errorMsg = UiText.Resource(R.string.certs_err_pem_required)
                        return@OutlinedButton
                    }
                    errorMsg = null
                    validationSummary = null
                    isValidating = true
                    scope.launch {
                        val res = repository.validateCustomCertificate(
                            certPem,
                            keyPem,
                            interPem.takeIf { it.isNotBlank() }
                        )
                        isValidating = false
                        res.onSuccess { obj ->
                            val certObj = obj["certificate"]?.jsonObject
                            val cn = certObj?.get("cn")?.jsonPrimitive?.content.orEmpty()
                            val issuer = certObj?.get("issuer")?.jsonPrimitive?.content.orEmpty()
                            val toEpoch = certObj?.get("dates")?.jsonObject?.get("to")?.jsonPrimitive?.longOrNull
                            val keyOk = obj["certificate_key"]?.jsonPrimitive?.booleanOrNull == true
                            val expStr = toEpoch?.let {
                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it * 1000L))
                            }.orEmpty()
                            validationSummary = buildString {
                                append(validPemText)
                                if (cn.isNotBlank()) append(" • CN: $cn")
                                if (issuer.isNotBlank()) append(" • Issuer: $issuer")
                                if (expStr.isNotBlank()) append(" • $expStr")
                                append(if (keyOk) " • Key OK" else "")
                            }
                        }
                        res.onFailure {
                            errorMsg = UiText.Dynamic(it.message ?: "Validation failed")
                        }
                    }
                },
                enabled = !isValidating && !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isValidating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.certs_validating))
                } else {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.certs_validate))
                }
            }

            if (!validationSummary.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = StatusSuccess.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationSummary!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusSuccess,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            HorizontalDivider()
            Text(err, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }
    }
}
