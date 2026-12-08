package com.gatobolso.ngmdroid.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.ServerProfile
import com.gatobolso.ngmdroid.ui.components.LanguageSelectorField
import com.gatobolso.ngmdroid.ui.components.NpmLogo
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.util.UiText
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    repository: NpmRepository,
    session: AppSessionState
) {
    val scope = rememberCoroutineScope()
    val activeProfile = session.activeProfile

    var selectedProfileId by remember(activeProfile?.id) { mutableStateOf(activeProfile?.id) }
    var serverName by remember(activeProfile?.id) { mutableStateOf(activeProfile?.name.orEmpty()) }
    var serverUrl by remember(activeProfile?.id) { mutableStateOf(activeProfile?.baseUrl.orEmpty()) }
    var basePath by remember(activeProfile?.id) { mutableStateOf(activeProfile?.basePath ?: "/") }
    var allowInsecureTls by remember(activeProfile?.id) {
        mutableStateOf(activeProfile?.allowInsecureTls ?: false)
    }

    var identity by remember(activeProfile?.id) { mutableStateOf(activeProfile?.savedIdentity.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Initial setup fields (when health.setup == false)
    var setupMode by remember(session.health?.setup) {
        mutableStateOf(session.health?.setup == false)
    }
    var setupFullName by remember { mutableStateOf("") }
    var setupNickname by remember { mutableStateOf("") }
    var setupEmail by remember { mutableStateOf("") }
    var setupPassword by remember { mutableStateOf("") }
    var setupConfirm by remember { mutableStateOf("") }

    // 2FA verification code
    var twoFactorCode by remember(session.pending2faChallenge) { mutableStateOf("") }

    var showAdvanced by remember(activeProfile?.id) {
        mutableStateOf((activeProfile?.basePath ?: "/") != "/" || activeProfile?.allowInsecureTls == true)
    }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var isProbing by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<UiText?>(null) }
    var probeSuccessMsg by remember { mutableStateOf<UiText?>(null) }

    fun applyProfile(profile: ServerProfile?) {
        selectedProfileId = profile?.id
        serverName = profile?.name.orEmpty()
        serverUrl = profile?.baseUrl.orEmpty()
        basePath = profile?.basePath ?: "/"
        allowInsecureTls = profile?.allowInsecureTls ?: false
        identity = profile?.savedIdentity.orEmpty()
        password = ""
        showAdvanced = (profile?.basePath ?: "/") != "/" || profile?.allowInsecureTls == true
        localError = null
        probeSuccessMsg = null
        setupMode = false
    }

    fun checkServer() {
        if (serverUrl.isBlank()) {
            localError = UiText.Resource(R.string.login_err_url)
            return
        }
        localError = null
        probeSuccessMsg = null
        isProbing = true
        scope.launch {
            val res = repository.probeServer(serverUrl, basePath, allowInsecureTls)
            isProbing = false
            res.onSuccess { health ->
                setupMode = !health.setup
                probeSuccessMsg = if (health.setup) {
                    UiText.Resource(R.string.login_connected_fmt, listOf(health.version))
                } else {
                    UiText.Resource(R.string.login_connected_setup_fmt, listOf(health.version))
                }
            }.onFailure { err ->
                localError = err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                    ?: UiText.Resource(R.string.login_err_connect)
            }
        }
    }

    fun submitLogin() {
        if (serverUrl.isBlank()) {
            localError = UiText.Resource(R.string.login_err_url)
            return
        }
        if (identity.isBlank() || password.isBlank()) {
            localError = UiText.Resource(R.string.login_err_credentials)
            return
        }
        localError = null
        scope.launch {
            repository.loginWithServer(
                name = serverName,
                baseUrl = serverUrl,
                basePath = basePath,
                identity = identity,
                password = password,
                allowInsecureTls = allowInsecureTls,
                existingId = selectedProfileId
            )
        }
    }

    fun submitInitialSetup() {
        if (serverUrl.isBlank()) {
            localError = UiText.Resource(R.string.login_err_url)
            return
        }
        if (setupFullName.isBlank() || setupEmail.isBlank() || setupPassword.length < 8) {
            localError = UiText.Resource(R.string.login_err_setup_fields)
            return
        }
        if (setupPassword != setupConfirm) {
            localError = UiText.Resource(R.string.login_err_password_match)
            return
        }
        localError = null
        scope.launch {
            repository.completeInitialSetup(
                name = serverName,
                baseUrl = serverUrl,
                basePath = basePath,
                allowInsecureTls = allowInsecureTls,
                fullName = setupFullName,
                nickname = setupNickname,
                email = setupEmail,
                password = setupPassword,
                existingId = selectedProfileId
            )
        }
    }

    val errText = (localError ?: session.error)?.asString()
    val probeText = probeSuccessMsg?.asString()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NpmLogo(modifier = Modifier.size(46.dp))
                Column {
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = session.health?.let {
                            stringResource(R.string.login_server_version_fmt, it.version)
                        } ?: stringResource(R.string.login_subtitle_client),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (session.pending2faChallenge != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = NpmTeal)
                            Text(
                                text = stringResource(R.string.login_2fa_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(R.string.login_2fa_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = twoFactorCode,
                            onValueChange = { twoFactorCode = it },
                            label = { Text(stringResource(R.string.login_2fa_code_label)) },
                            placeholder = { Text("123456") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (twoFactorCode.isNotBlank()) {
                                        scope.launch { repository.verifyTwoFactorLogin(twoFactorCode) }
                                    }
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!errText.isNullOrBlank()) {
                            Surface(
                                color = StatusError.copy(alpha = 0.12f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errText,
                                    color = StatusError,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (session.isConnecting) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { repository.cancel2FA() },
                                enabled = !session.isConnecting,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.common_back))
                            }
                            Button(
                                onClick = {
                                    scope.launch { repository.verifyTwoFactorLogin(twoFactorCode) }
                                },
                                enabled = !session.isConnecting && twoFactorCode.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.common_verify))
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(
                                if (setupMode) R.string.login_title_setup else R.string.login_title_signin
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (session.profiles.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val currentSaved = session.profiles.firstOrNull { it.id == selectedProfileId }
                                ExposedDropdownMenuBox(
                                    expanded = profileMenuExpanded,
                                    onExpandedChange = { profileMenuExpanded = !profileMenuExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = currentSaved?.name ?: stringResource(R.string.login_new_server),
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(stringResource(R.string.login_saved_servers)) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Storage, contentDescription = null)
                                        },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileMenuExpanded)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = profileMenuExpanded,
                                        onDismissRequest = { profileMenuExpanded = false }
                                    ) {
                                        session.profiles.forEach { profile ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(profile.name, fontWeight = FontWeight.SemiBold)
                                                        Text(
                                                            profile.baseUrl,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    profileMenuExpanded = false
                                                    applyProfile(profile)
                                                    scope.launch { repository.selectProfile(profile) }
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.login_add_new_server)) },
                                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                            onClick = {
                                                profileMenuExpanded = false
                                                applyProfile(null)
                                            }
                                        )
                                    }
                                }
                                if (selectedProfileId != null) {
                                    IconButton(
                                        onClick = {
                                            val idToDelete = selectedProfileId ?: return@IconButton
                                            scope.launch {
                                                repository.deleteProfile(idToDelete)
                                                applyProfile(null)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.login_remove_saved_server),
                                            tint = StatusError
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = serverName,
                            onValueChange = { serverName = it },
                            label = { Text(stringResource(R.string.login_server_label)) },
                            placeholder = { Text(stringResource(R.string.login_server_label_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = { serverUrl = it },
                                label = { Text(stringResource(R.string.login_server_url)) },
                                placeholder = { Text(stringResource(R.string.login_server_url_placeholder)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { checkServer() },
                                enabled = !isProbing && !session.isConnecting
                            ) {
                                if (isProbing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(stringResource(R.string.common_test))
                                }
                            }
                        }

                        if (!probeText.isNullOrBlank()) {
                            Surface(
                                color = StatusSuccess.copy(alpha = 0.12f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = probeText,
                                    color = StatusSuccess,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = { showAdvanced = !showAdvanced },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Icon(
                                if (showAdvanced) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.login_connection_options))
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = basePath,
                                    onValueChange = { basePath = it },
                                    label = { Text(stringResource(R.string.login_base_path)) },
                                    placeholder = { Text("/") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.login_trust_tls),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = stringResource(R.string.login_trust_tls_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = allowInsecureTls,
                                        onCheckedChange = { allowInsecureTls = it }
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        if (setupMode) {
                            OutlinedTextField(
                                value = setupFullName,
                                onValueChange = { setupFullName = it },
                                label = { Text(stringResource(R.string.login_full_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = setupNickname,
                                onValueChange = { setupNickname = it },
                                label = { Text(stringResource(R.string.login_nickname)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = setupEmail,
                                onValueChange = { setupEmail = it },
                                label = { Text(stringResource(R.string.login_admin_email)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = setupPassword,
                                onValueChange = { setupPassword = it },
                                label = { Text(stringResource(R.string.login_password_min)) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = stringResource(R.string.login_toggle_password)
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = setupConfirm,
                                onValueChange = { setupConfirm = it },
                                label = { Text(stringResource(R.string.login_confirm_password)) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = identity,
                                onValueChange = { identity = it },
                                label = { Text(stringResource(R.string.login_email)) },
                                placeholder = { Text("admin@example.com") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text(stringResource(R.string.login_password)) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = stringResource(R.string.login_toggle_password)
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (!errText.isNullOrBlank()) {
                            Surface(
                                color = StatusError.copy(alpha = 0.12f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errText,
                                    color = StatusError,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (session.isConnecting) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }

                        Button(
                            onClick = { if (setupMode) submitInitialSetup() else submitLogin() },
                            enabled = !session.isConnecting,
                            colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (setupMode) R.string.login_btn_create_admin else R.string.login_btn_signin
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LanguageSelectorField(modifier = Modifier.fillMaxWidth())
        }
    }
}
