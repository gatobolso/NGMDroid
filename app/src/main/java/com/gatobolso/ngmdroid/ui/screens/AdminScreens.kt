package com.gatobolso.ngmdroid.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.AuditLog
import com.gatobolso.ngmdroid.model.CreateUserRequest
import com.gatobolso.ngmdroid.model.LogSources
import com.gatobolso.ngmdroid.model.LogTail
import com.gatobolso.ngmdroid.model.ProxyHost
import com.gatobolso.ngmdroid.model.SettingMeta
import com.gatobolso.ngmdroid.model.TwoFactorStatusResponse
import com.gatobolso.ngmdroid.model.UpdateSettingRequest
import com.gatobolso.ngmdroid.model.UpdateUserPermissionsRequest
import com.gatobolso.ngmdroid.model.UpdateUserRequest
import com.gatobolso.ngmdroid.model.User
import com.gatobolso.ngmdroid.model.UserAuthPayload
import com.gatobolso.ngmdroid.model.UserPermissionMeta
import com.gatobolso.ngmdroid.ui.components.FullScreenEditorScaffold
import com.gatobolso.ngmdroid.ui.components.LabeledSwitchRow
import com.gatobolso.ngmdroid.ui.components.LanguageSelectorField
import com.gatobolso.ngmdroid.ui.components.QrCodeImage
import com.gatobolso.ngmdroid.ui.components.StatusPill
import com.gatobolso.ngmdroid.ui.theme.NpmBlue
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.ui.theme.ThemeMode
import com.gatobolso.ngmdroid.util.NpmUtils
import com.gatobolso.ngmdroid.util.UiText
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// =====================================================================
// More / Administration & Account Screen
// =====================================================================

@Composable
fun MoreScreen(
    session: AppSessionState,
    onOpenUsers: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onSwitchServer: () -> Unit,
    onLogout: () -> Unit
) {
    val isAdmin = session.currentUser?.isAdmin == true
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            stringResource(R.string.more_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (isAdmin) {
            Text(
                text = stringResource(R.string.more_admin_section),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MoreMenuRow(
                icon = Icons.Outlined.Group,
                title = stringResource(R.string.more_users),
                subtitle = stringResource(R.string.more_users_sub_fmt, session.users.size),
                onClick = onOpenUsers
            )
            MoreMenuRow(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.more_audit_logs),
                subtitle = stringResource(R.string.more_audit_sub_fmt, session.auditLogs.size),
                onClick = onOpenAuditLogs
            )
            MoreMenuRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.more_log_viewer),
                subtitle = stringResource(R.string.more_log_viewer_sub),
                onClick = onOpenLogs
            )
            MoreMenuRow(
                icon = Icons.Outlined.Settings,
                title = stringResource(R.string.more_settings),
                subtitle = stringResource(R.string.more_settings_sub),
                onClick = onOpenSettings
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Text(
            text = stringResource(R.string.more_account_section),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MoreMenuRow(
            icon = Icons.Outlined.Person,
            title = stringResource(R.string.more_profile),
            subtitle = session.currentUser?.email.orEmpty(),
            onClick = onOpenProfile
        )
        MoreMenuRow(
            icon = Icons.Outlined.Storage,
            title = stringResource(R.string.more_switch_server),
            subtitle = session.activeProfile?.name.orEmpty(),
            onClick = onSwitchServer
        )
        MoreMenuRow(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = stringResource(R.string.more_logout),
            subtitle = stringResource(R.string.more_logout_sub),
            tint = StatusError,
            onClick = onLogout
        )
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// =====================================================================
// Users Screen (Admin)
// =====================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsersScreen(
    repository: NpmRepository,
    session: AppSessionState,
    onCreateUser: () -> Unit,
    onEditUser: (Int) -> Unit,
    onChangePassword: (User) -> Unit,
    onEditPermissions: (Int) -> Unit,
    onManageTwoFactor: (Int) -> Unit,
    onDeleteUser: (User) -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentUserId = session.currentUser?.id ?: -1
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(session.users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.users
        else session.users.filter {
            it.name.lowercase().contains(q) ||
                it.nickname.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.users_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Group,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stringResource(R.string.users_empty), style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { user ->
                        val isSelf = user.id == currentUserId
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.name.ifBlank { user.nickname },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${user.email} (${user.nickname})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (user.isAdmin) StatusPill(stringResource(R.string.users_role_admin), NpmTeal)
                                        else StatusPill(stringResource(R.string.users_role_standard), NpmBlue)
                                        if (user.isDisabled) StatusPill(stringResource(R.string.common_disabled), StatusError)
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(onClick = { onEditUser(user.id) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.common_edit))
                                    }
                                    TextButton(onClick = { onChangePassword(user) }) {
                                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.users_btn_password))
                                    }
                                    if (!user.isAdmin) {
                                        TextButton(onClick = { onEditPermissions(user.id) }) {
                                            Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.users_btn_permissions))
                                        }
                                    }
                                    TextButton(onClick = { onManageTwoFactor(user.id) }) {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.users_btn_2fa))
                                    }
                                    if (!isSelf && !user.isDisabled) {
                                        TextButton(onClick = {
                                            scope.launch { repository.signInAsUser(user.id) }
                                        }) {
                                            Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.users_btn_signin_as))
                                        }
                                    }
                                    if (!isSelf) {
                                        TextButton(onClick = { onDeleteUser(user) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.common_delete), color = StatusError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateUser,
            containerColor = NpmTeal,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.users_add))
        }
    }
}

@Composable
fun UserEditorScreen(
    repository: NpmRepository,
    initial: User?,
    isSelf: Boolean,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var nickname by remember(initial?.id) { mutableStateOf(initial?.nickname.orEmpty()) }
    var email by remember(initial?.id) { mutableStateOf(initial?.email.orEmpty()) }
    var isAdmin by remember(initial?.id) { mutableStateOf(initial?.isAdmin ?: false) }
    var isDisabled by remember(initial?.id) { mutableStateOf(initial?.isDisabled ?: false) }
    var password by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        if (name.isBlank() || email.isBlank()) {
            errorMsg = UiText.Resource(R.string.users_err_required)
            return
        }
        if (initial == null && password.length < 8) {
            errorMsg = UiText.Resource(R.string.users_err_password_min)
            return
        }
        errorMsg = null
        isSaving = true
        scope.launch {
            val roles = if (isAdmin) listOf("admin") else emptyList()
            val res = if (initial == null) {
                repository.createUser(
                    CreateUserRequest(
                        name = name.trim(),
                        nickname = nickname.trim().ifBlank { name.trim() },
                        email = email.trim(),
                        roles = roles,
                        isDisabled = isDisabled,
                        auth = UserAuthPayload(secret = password)
                    )
                )
            } else {
                repository.updateUser(
                    initial.id.toString(),
                    UpdateUserRequest(
                        name = name.trim(),
                        nickname = nickname.trim().ifBlank { name.trim() },
                        email = email.trim(),
                        roles = if (isSelf) null else roles,
                        isDisabled = if (isSelf) null else isDisabled
                    )
                )
            }
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save user") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.users_add else R.string.users_edit),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.login_full_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text(stringResource(R.string.login_nickname)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.login_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        if (initial == null) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.login_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        LabeledSwitchRow(
            title = stringResource(R.string.users_admin_toggle),
            subtitle = stringResource(R.string.users_admin_desc),
            checked = isAdmin,
            enabled = !isSelf,
            onCheckedChange = { isAdmin = it }
        )
        LabeledSwitchRow(
            title = stringResource(R.string.users_disabled_toggle),
            subtitle = stringResource(R.string.users_disabled_desc),
            checked = isDisabled,
            enabled = !isSelf,
            onCheckedChange = { isDisabled = it }
        )
        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            Text(err, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ChangePasswordScreen(
    title: String,
    requireCurrentPassword: Boolean,
    onBack: () -> Unit,
    onSave: suspend (current: String?, newPass: String) -> Result<Boolean>
) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        if (requireCurrentPassword && current.isBlank()) {
            errorMsg = UiText.Resource(R.string.password_err_current)
            return
        }
        if (newPass.length < 8) {
            errorMsg = UiText.Resource(R.string.users_err_password_min)
            return
        }
        if (newPass != confirm) {
            errorMsg = UiText.Resource(R.string.login_err_password_match)
            return
        }
        errorMsg = null
        isSaving = true
        scope.launch {
            val res = onSave(if (requireCurrentPassword) current else null, newPass)
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to update password") }
        }
    }

    FullScreenEditorScaffold(
        title = title,
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        if (requireCurrentPassword) {
            OutlinedTextField(
                value = current,
                onValueChange = { current = it },
                label = { Text(stringResource(R.string.password_current)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = newPass,
            onValueChange = { newPass = it },
            label = { Text(stringResource(R.string.password_new)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = confirm,
            onValueChange = { confirm = it },
            label = { Text(stringResource(R.string.password_confirm)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            Text(err, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun UserPermissionsScreen(
    repository: NpmRepository,
    user: User,
    proxyHosts: List<ProxyHost>,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val perms = user.permissions
    var visibility by remember(user.id) { mutableStateOf(perms?.visibility ?: "user") }
    var proxyHostsLevel by remember(user.id) { mutableStateOf(perms?.proxyHosts ?: "hidden") }
    var redirectionHostsLevel by remember(user.id) { mutableStateOf(perms?.redirectionHosts ?: "hidden") }
    var deadHostsLevel by remember(user.id) { mutableStateOf(perms?.deadHosts ?: "hidden") }
    var streamsLevel by remember(user.id) { mutableStateOf(perms?.streams ?: "hidden") }
    var accessListsLevel by remember(user.id) { mutableStateOf(perms?.accessLists ?: "hidden") }
    var certificatesLevel by remember(user.id) { mutableStateOf(perms?.certificates ?: "hidden") }
    val selectedProxyIds = remember(user.id) {
        mutableStateListOf<Int>().apply {
            perms?.meta?.proxyHostIds?.let { addAll(it) }
        }
    }

    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.updateUserPermissions(
                user.id,
                UpdateUserPermissionsRequest(
                    visibility = visibility,
                    proxyHosts = proxyHostsLevel,
                    redirectionHosts = redirectionHostsLevel,
                    deadHosts = deadHostsLevel,
                    streams = streamsLevel,
                    accessLists = accessListsLevel,
                    certificates = certificatesLevel,
                    meta = if (visibility == "user") {
                        UserPermissionMeta(proxyHostIds = selectedProxyIds.toList())
                    } else null
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save permissions") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(R.string.perms_title_fmt, user.name.ifBlank { user.email }),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        Text(
            stringResource(R.string.perms_visibility_scope),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "user" to R.string.perms_vis_user,
                "all" to R.string.perms_vis_all
            ).forEachIndexed { idx, (key, labelRes) ->
                SegmentedButton(
                    selected = visibility == key,
                    onClick = { visibility = key },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2)
                ) {
                    Text(stringResource(labelRes))
                }
            }
        }

        PermissionLevelRow(stringResource(R.string.dashboard_proxy_hosts), proxyHostsLevel) { proxyHostsLevel = it }
        PermissionLevelRow(stringResource(R.string.dashboard_redirection_hosts), redirectionHostsLevel) { redirectionHostsLevel = it }
        PermissionLevelRow(stringResource(R.string.dashboard_dead_hosts), deadHostsLevel) { deadHostsLevel = it }
        PermissionLevelRow(stringResource(R.string.dashboard_streams), streamsLevel) { streamsLevel = it }
        PermissionLevelRow(stringResource(R.string.dashboard_access_lists), accessListsLevel) { accessListsLevel = it }
        PermissionLevelRow(stringResource(R.string.dashboard_ssl_certificates), certificatesLevel) { certificatesLevel = it }

        if (visibility == "user" && proxyHostsLevel != "hidden" && proxyHosts.isNotEmpty()) {
            HorizontalDivider()
            Text(
                text = stringResource(R.string.perms_allowed_proxies),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            proxyHosts.forEach { host ->
                val checked = host.id in selectedProxyIds
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (checked) selectedProxyIds.remove(host.id) else selectedProxyIds.add(host.id)
                        }
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = {
                            if (it) selectedProxyIds.add(host.id) else selectedProxyIds.remove(host.id)
                        }
                    )
                    Text(
                        text = host.domainNames.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            Text(err, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PermissionLevelRow(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    val options = listOf(
        "hidden" to R.string.perms_level_hidden,
        "view" to R.string.perms_level_view,
        "manage" to R.string.perms_level_manage
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, (lvl, labelRes) ->
                SegmentedButton(
                    selected = value == lvl,
                    onClick = { onChange(lvl) },
                    shape = SegmentedButtonDefaults.itemShape(idx, 3)
                ) {
                    Text(stringResource(labelRes))
                }
            }
        }
    }
}

@Composable
fun UserTwoFactorAdminScreen(
    user: User,
    repository: NpmRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<TwoFactorStatusResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isWorking by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user.id) {
        isLoading = true
        val res = repository.getTwoFactorStatus(user.id.toString())
        isLoading = false
        res.onSuccess { status = it }
        res.onFailure { errorMsg = it.message }
    }

    FullScreenEditorScaffold(
        title = stringResource(R.string.twofa_admin_title_fmt, user.name.ifBlank { user.email }),
        isWorking = isWorking,
        actionLabel = null,
        onBack = onBack
    ) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val enabled = status?.enabled == true
            StatusPill(
                text = if (enabled) {
                    stringResource(R.string.twofa_enabled_codes_fmt, status?.backupCodesRemaining ?: 0)
                } else {
                    stringResource(R.string.twofa_disabled)
                },
                color = if (enabled) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (enabled) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(stringResource(R.string.twofa_disable_code_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        isWorking = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.disableTwoFactor(user.id.toString(), code.trim())
                            isWorking = false
                            res.onSuccess {
                                status = TwoFactorStatusResponse(enabled = false, backupCodesRemaining = 0)
                                code = ""
                            }
                            res.onFailure { errorMsg = it.message }
                        }
                    },
                    enabled = !isWorking && code.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.twofa_disable_btn))
                }
            } else {
                Text(
                    text = stringResource(R.string.twofa_admin_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!errorMsg.isNullOrBlank()) {
            Text(errorMsg!!, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// =====================================================================
// Audit Logs Screen & Full-Screen Detail (Admin)
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(
    session: AppSessionState,
    onOpenAuditDetail: (Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var actionFilter by remember { mutableStateOf("") } // empty = All

    val actions = remember(session.auditLogs) {
        listOf("") + session.auditLogs.map { it.action }.distinct().sorted()
    }
    var actionMenuExpanded by remember { mutableStateOf(false) }

    val filtered = remember(session.auditLogs, searchQuery, actionFilter) {
        val q = searchQuery.trim().lowercase()
        session.auditLogs.filter { log ->
            val matchesAction = actionFilter.isEmpty() || log.action == actionFilter
            val matchesQuery = q.isBlank() ||
                log.objectType.lowercase().contains(q) ||
                log.action.lowercase().contains(q) ||
                log.user?.name?.lowercase()?.contains(q) == true ||
                log.user?.email?.lowercase()?.contains(q) == true ||
                log.meta?.toString()?.lowercase()?.contains(q) == true
            matchesAction && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.audit_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            ExposedDropdownMenuBox(
                expanded = actionMenuExpanded,
                onExpandedChange = { actionMenuExpanded = !actionMenuExpanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = actionFilter.ifEmpty { stringResource(R.string.common_all) },
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.audit_action)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = actionMenuExpanded,
                    onDismissRequest = { actionMenuExpanded = false }
                ) {
                    actions.forEach { act ->
                        DropdownMenuItem(
                            text = { Text(act.ifEmpty { stringResource(R.string.common_all) }) },
                            onClick = {
                                actionMenuExpanded = false
                                actionFilter = act
                            }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.audit_empty), style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    val actionColor = when (log.action.lowercase()) {
                        "created" -> StatusSuccess
                        "deleted" -> StatusError
                        "updated", "renewed" -> StatusWarning
                        else -> NpmBlue
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.clickable { onOpenAuditDetail(log.id) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${log.objectType} #${log.objectId}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(log.action, actionColor)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = log.user?.let { it.name.ifBlank { it.email } } ?: "User #${log.userId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = NpmUtils.formatDateTime(log.createdOn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogDetailScreen(
    log: AuditLog,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prettyJson = remember(log.meta) {
        val formatter = Json { prettyPrint = true }
        log.meta?.let { runCatching { formatter.encodeToString(it) }.getOrNull() } ?: "{}"
    }

    FullScreenEditorScaffold(
        title = "${log.action.replaceFirstChar { it.uppercase() }} • ${log.objectType} #${log.objectId}",
        actionLabel = stringResource(R.string.common_share),
        onBack = onBack,
        onAction = {
            NpmUtils.shareText(
                context,
                "Audit Log #${log.id}",
                "Action: ${log.action}\nObject: ${log.objectType} #${log.objectId}\nTime: ${NpmUtils.formatDateTime(log.createdOn)}\n\n$prettyJson"
            )
        }
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val userStr = log.user?.let { "${it.name} (${it.email})" } ?: "#${log.userId}"
                Text(
                    text = stringResource(R.string.audit_user_fmt, userStr),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.audit_time_fmt, NpmUtils.formatDateTime(log.createdOn)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            stringResource(R.string.audit_metadata),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = prettyJson,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .padding(12.dp)
                    .horizontalScroll(rememberScrollState())
            )
        }
    }
}

// =====================================================================
// Log Viewer Screen (Admin)
// =====================================================================

data class LogInitialTarget(
    val type: String = "system",
    val hostType: String = "proxy",
    val hostId: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    repository: NpmRepository,
    defaultLines: Int,
    initialTarget: LogInitialTarget? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sources by remember { mutableStateOf<LogSources?>(null) }
    var sourceType by remember(initialTarget) { mutableStateOf(initialTarget?.type ?: "system") }
    var hostType by remember(initialTarget) { mutableStateOf(initialTarget?.hostType ?: "proxy") }
    var selectedHostId by remember(initialTarget) { mutableStateOf(initialTarget?.hostId) }
    var channel by remember { mutableStateOf("error") }
    var linesCount by remember(defaultLines) { mutableIntStateOf(defaultLines) }
    var levelFilter by remember { mutableStateOf("") } // empty = All
    var searchQuery by remember { mutableStateOf("") }
    var autoRefresh by remember { mutableStateOf(false) }

    var logTail by remember { mutableStateOf<LogTail?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var hostTypeMenu by remember { mutableStateOf(false) }
    var hostMenu by remember { mutableStateOf(false) }
    var linesMenu by remember { mutableStateOf(false) }
    var levelMenu by remember { mutableStateOf(false) }

    suspend fun fetchTail() {
        if (sourceType == "host" && selectedHostId == null) {
            val firstId = sources?.hosts?.get(hostType)?.firstOrNull()?.id
            if (firstId != null) selectedHostId = firstId else {
                logTail = LogTail(lines = emptyList(), exists = false)
                return
            }
        }
        isLoading = true
        errorMsg = null
        val res = repository.getLogTail(
            type = sourceType,
            hostType = if (sourceType == "host") hostType else null,
            hostId = if (sourceType == "host") selectedHostId else null,
            channel = if (sourceType == "host") channel else null,
            lines = linesCount,
            level = levelFilter.ifEmpty { null },
            search = searchQuery.trim().takeIf { it.isNotBlank() }
        )
        isLoading = false
        res.onSuccess { logTail = it }
        res.onFailure { errorMsg = it.message ?: "Failed to load logs" }
    }

    LaunchedEffect(Unit) {
        repository.getLogSources().onSuccess { src ->
            sources = src
            if (sourceType == "host" && selectedHostId == null) {
                selectedHostId = src.hosts[hostType]?.firstOrNull()?.id
            }
        }
    }

    LaunchedEffect(sourceType, hostType, selectedHostId, channel, linesCount, levelFilter, searchQuery, sources) {
        fetchTail()
    }

    LaunchedEffect(autoRefresh, sourceType, hostType, selectedHostId, channel, linesCount, levelFilter, searchQuery) {
        while (autoRefresh) {
            delay(3000)
            fetchTail()
        }
    }

    val hostTypeLabels = mapOf(
        "proxy" to R.string.hosts_tab_proxy,
        "redirection" to R.string.hosts_tab_redirection,
        "dead" to R.string.hosts_tab_dead,
        "stream" to R.string.hosts_tab_streams
    )

    val hostOptions = sources?.hosts?.get(hostType).orEmpty()
    val selectedHostLabel = hostOptions.firstOrNull { it.id == selectedHostId }?.label
        ?: stringResource(R.string.logs_select_host)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(
                "system" to R.string.logs_src_system,
                "letsencrypt" to R.string.logs_src_le,
                "host" to R.string.logs_src_host
            ).forEachIndexed { idx, (key, labelRes) ->
                SegmentedButton(
                    selected = sourceType == key,
                    onClick = { sourceType = key },
                    shape = SegmentedButtonDefaults.itemShape(idx, 3)
                ) {
                    Text(stringResource(labelRes), maxLines = 1)
                }
            }
        }

        if (sourceType == "host") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ExposedDropdownMenuBox(
                    expanded = hostTypeMenu,
                    onExpandedChange = { hostTypeMenu = !hostTypeMenu },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = stringResource(hostTypeLabels[hostType] ?: R.string.hosts_tab_proxy),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.logs_host_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hostTypeMenu) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = hostTypeMenu, onDismissRequest = { hostTypeMenu = false }) {
                        listOf("proxy", "redirection", "dead", "stream").forEach { t ->
                            DropdownMenuItem(
                                text = { Text(stringResource(hostTypeLabels[t] ?: R.string.hosts_tab_proxy)) },
                                onClick = {
                                    hostTypeMenu = false
                                    hostType = t
                                    selectedHostId = sources?.hosts?.get(t)?.firstOrNull()?.id
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = hostMenu,
                    onExpandedChange = { hostMenu = !hostMenu },
                    modifier = Modifier.weight(1.5f)
                ) {
                    OutlinedTextField(
                        value = selectedHostLabel,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text(stringResource(R.string.logs_host)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hostMenu) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = hostMenu, onDismissRequest = { hostMenu = false }) {
                        hostOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label) },
                                onClick = {
                                    hostMenu = false
                                    selectedHostId = opt.id
                                }
                            )
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "error" to R.string.logs_error_log,
                    "access" to R.string.logs_access_log
                ).forEachIndexed { idx, (key, labelRes) ->
                    SegmentedButton(
                        selected = channel == key,
                        onClick = { channel = key },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2)
                    ) {
                        Text(stringResource(labelRes))
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.logs_filter_text)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            ExposedDropdownMenuBox(
                expanded = levelMenu,
                onExpandedChange = { levelMenu = !levelMenu },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = levelFilter.ifEmpty { stringResource(R.string.common_all) },
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.logs_level)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = levelMenu) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = levelMenu, onDismissRequest = { levelMenu = false }) {
                    listOf("", "INFO", "WARN", "ERROR", "DEBUG", "SUCCESS", "FATAL", "COMPLETE").forEach { lvl ->
                        DropdownMenuItem(
                            text = { Text(lvl.ifEmpty { stringResource(R.string.common_all) }) },
                            onClick = {
                                levelMenu = false
                                levelFilter = lvl
                            }
                        )
                    }
                }
            }
            ExposedDropdownMenuBox(
                expanded = linesMenu,
                onExpandedChange = { linesMenu = !linesMenu },
                modifier = Modifier.weight(0.8f)
            ) {
                OutlinedTextField(
                    value = "$linesCount",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.logs_lines)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = linesMenu) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = linesMenu, onDismissRequest = { linesMenu = false }) {
                    listOf(50, 100, 200, 500, 1000).forEach { count ->
                        DropdownMenuItem(
                            text = { Text("$count") },
                            onClick = {
                                linesMenu = false
                                linesCount = count
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = autoRefresh, onCheckedChange = { autoRefresh = it })
                Text(stringResource(R.string.logs_live), style = MaterialTheme.typography.labelMedium)
            }
            Row {
                IconButton(onClick = { scope.launch { fetchTail() } }, enabled = !isLoading) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.common_refresh))
                    }
                }
                IconButton(
                    onClick = {
                        val content = logTail?.lines?.joinToString("\n").orEmpty()
                        if (content.isNotBlank()) {
                            NpmUtils.shareText(context, "NPM Log ($sourceType)", content)
                        }
                    },
                    enabled = !logTail?.lines.isNullOrEmpty()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.common_share))
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            Text(errorMsg!!, color = StatusError, style = MaterialTheme.typography.bodySmall)
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color(0xFF0E1520),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val lines = logTail?.lines.orEmpty()
            if (lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF94A3B8))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                if (logTail?.exists == false) R.string.logs_not_exist else R.string.logs_empty
                            ),
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(lines) { line ->
                        val color = when {
                            line.contains("ERROR", ignoreCase = true) || line.contains("FATAL", ignoreCase = true) -> Color(0xFFF87171)
                            line.contains("WARN", ignoreCase = true) -> Color(0xFFFBBF24)
                            line.contains("SUCCESS", ignoreCase = true) || line.contains("COMPLETE", ignoreCase = true) -> Color(0xFF34D399)
                            line.contains("DEBUG", ignoreCase = true) -> Color(0xFF60A5FA)
                            else -> Color(0xFFE2E8F0)
                        }
                        Text(
                            text = line,
                            color = color,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }
            }
        }
    }
}

// =====================================================================
// Settings Screen (Admin)
// =====================================================================

@Composable
fun SettingsScreen(
    repository: NpmRepository,
    session: AppSessionState
) {
    val scope = rememberCoroutineScope()
    val defaultSiteSetting = session.settings.firstOrNull { it.id == "default-site" }

    var selectedMode by remember(defaultSiteSetting) {
        mutableStateOf(defaultSiteSetting?.value?.ifBlank { "congratulations" } ?: "congratulations")
    }
    var redirectUrl by remember(defaultSiteSetting) {
        mutableStateOf(defaultSiteSetting?.meta?.redirect.orEmpty())
    }
    var customHtml by remember(defaultSiteSetting) {
        mutableStateOf(defaultSiteSetting?.meta?.html.orEmpty())
    }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    val modes = listOf(
        "congratulations" to R.string.settings_mode_congrats,
        "404" to R.string.settings_mode_404,
        "444" to R.string.settings_mode_444,
        "redirect" to R.string.settings_mode_redirect,
        "html" to R.string.settings_mode_html
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_default_site),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.settings_default_site_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                modes.forEach { (value, labelRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = value }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMode == value,
                            onClick = { selectedMode = value }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (selectedMode == "redirect") {
                    OutlinedTextField(
                        value = redirectUrl,
                        onValueChange = { redirectUrl = it },
                        label = { Text(stringResource(R.string.settings_redirect_url)) },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedMode == "html") {
                    OutlinedTextField(
                        value = customHtml,
                        onValueChange = { customHtml = it },
                        label = { Text(stringResource(R.string.settings_html_content)) },
                        minLines = 6,
                        maxLines = 14,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val err = errorMsg?.asString()
                if (!err.isNullOrBlank()) {
                    Text(err, color = StatusError, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        if (selectedMode == "redirect" && redirectUrl.isBlank()) {
                            errorMsg = UiText.Resource(R.string.settings_err_redirect)
                            return@Button
                        }
                        if (selectedMode == "html" && customHtml.isBlank()) {
                            errorMsg = UiText.Resource(R.string.settings_err_html)
                            return@Button
                        }
                        errorMsg = null
                        isSaving = true
                        scope.launch {
                            val res = repository.updateSetting(
                                "default-site",
                                UpdateSettingRequest(
                                    value = selectedMode,
                                    meta = SettingMeta(
                                        redirect = if (selectedMode == "redirect") redirectUrl.trim() else null,
                                        html = if (selectedMode == "html") customHtml else null
                                    )
                                )
                            )
                            isSaving = false
                            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save setting") }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.settings_save_default_site))
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(R.string.settings_server_info),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(
                        R.string.settings_server_fmt,
                        session.activeProfile?.name.orEmpty(),
                        session.activeProfile?.baseUrl.orEmpty()
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(
                        R.string.settings_api_version_fmt,
                        session.health?.version ?: "?"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                session.versionCheck?.let { vc ->
                    Text(
                        text = if (vc.updateAvailable) {
                            stringResource(
                                R.string.settings_update_fmt,
                                vc.latest.orEmpty(),
                                vc.current.orEmpty()
                            )
                        } else {
                            stringResource(
                                R.string.settings_uptodate_fmt,
                                vc.latest ?: vc.current ?: "?"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (vc.updateAvailable) StatusWarning else StatusSuccess
                    )
                }
            }
        }
    }
}

// =====================================================================
// Profile, Password, 2FA & App Preferences Screen (All Users)
// =====================================================================

@Composable
fun ProfileScreen(
    repository: NpmRepository,
    session: AppSessionState,
    themeMode: ThemeMode,
    defaultLogLines: Int,
    onOpenChangePassword: () -> Unit,
    onSwitchServer: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val user = session.currentUser

    var name by remember(user?.id) { mutableStateOf(user?.name.orEmpty()) }
    var nickname by remember(user?.id) { mutableStateOf(user?.nickname.orEmpty()) }
    var email by remember(user?.id) { mutableStateOf(user?.email.orEmpty()) }
    var isSavingProfile by remember { mutableStateOf(false) }

    var twoFaStatus by remember { mutableStateOf<TwoFactorStatusResponse?>(null) }
    var setupSecret by remember { mutableStateOf<String?>(null) }
    var setupOtpAuthUrl by remember { mutableStateOf<String?>(null) }
    var verifyCode by remember { mutableStateOf("") }
    var backupCodes by remember { mutableStateOf<List<String>?>(null) }
    var actionCode by remember { mutableStateOf("") }
    var twoFaError by remember { mutableStateOf<String?>(null) }
    var isTwoFaWorking by remember { mutableStateOf(false) }

    LaunchedEffect(user?.id) {
        repository.getTwoFactorStatus("me").onSuccess { twoFaStatus = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Profile details
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.profile_account_details),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.login_full_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text(stringResource(R.string.login_nickname)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.login_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            isSavingProfile = true
                            scope.launch {
                                repository.updateUser(
                                    "me",
                                    UpdateUserRequest(
                                        name = name.trim(),
                                        nickname = nickname.trim(),
                                        email = email.trim()
                                    )
                                )
                                isSavingProfile = false
                            }
                        },
                        enabled = !isSavingProfile,
                        colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.profile_save))
                    }
                    OutlinedButton(
                        onClick = onOpenChangePassword,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.users_btn_password))
                    }
                }
            }
        }

        // Two-Factor Authentication
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.profile_2fa_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = stringResource(
                            if (twoFaStatus?.enabled == true) R.string.profile_2fa_enabled
                            else R.string.profile_2fa_disabled
                        ),
                        color = if (twoFaStatus?.enabled == true) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (twoFaStatus?.enabled != true && setupOtpAuthUrl == null) {
                    Button(
                        onClick = {
                            isTwoFaWorking = true
                            twoFaError = null
                            scope.launch {
                                val res = repository.startTwoFactorSetup("me")
                                isTwoFaWorking = false
                                res.onSuccess {
                                    setupSecret = it.secret
                                    setupOtpAuthUrl = it.otpauthUrl
                                }
                                res.onFailure { twoFaError = it.message }
                            }
                        },
                        enabled = !isTwoFaWorking,
                        colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.profile_2fa_setup_btn))
                    }
                }

                setupOtpAuthUrl?.let { otpUrl ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        QrCodeImage(content = otpUrl, modifier = Modifier.size(200.dp))
                    }
                    setupSecret?.let { sec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.profile_secret_fmt, sec),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { clipboard.setText(AnnotatedString(sec)) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.common_copy))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { NpmUtils.openUrl(context, otpUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.profile_open_auth))
                    }
                    OutlinedTextField(
                        value = verifyCode,
                        onValueChange = { verifyCode = it },
                        label = { Text(stringResource(R.string.profile_enter_code)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            isTwoFaWorking = true
                            twoFaError = null
                            scope.launch {
                                val res = repository.enableTwoFactor("me", verifyCode.trim())
                                isTwoFaWorking = false
                                res.onSuccess { enableRes ->
                                    backupCodes = enableRes.backupCodes
                                    setupSecret = null
                                    setupOtpAuthUrl = null
                                    verifyCode = ""
                                    twoFaStatus = TwoFactorStatusResponse(
                                        enabled = true,
                                        backupCodesRemaining = enableRes.backupCodes.size
                                    )
                                }
                                res.onFailure { twoFaError = it.message }
                            }
                        },
                        enabled = !isTwoFaWorking && verifyCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NpmTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.profile_verify_enable))
                    }
                }

                backupCodes?.let { codes ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = StatusWarning.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(R.string.profile_save_backup),
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning
                            )
                            Text(
                                text = codes.joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(codes.joinToString("\n"))) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.common_copy))
                                }
                                OutlinedButton(onClick = {
                                    NpmUtils.shareText(context, "NPM 2FA Backup Codes", codes.joinToString("\n"))
                                }) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.common_share))
                                }
                            }
                        }
                    }
                }

                if (twoFaStatus?.enabled == true) {
                    Text(
                        text = stringResource(
                            R.string.profile_backup_remaining_fmt,
                            twoFaStatus?.backupCodesRemaining ?: 0
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = actionCode,
                        onValueChange = { actionCode = it },
                        label = { Text(stringResource(R.string.profile_current_or_backup)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                isTwoFaWorking = true
                                twoFaError = null
                                scope.launch {
                                    val res = repository.regenerateBackupCodes("me", actionCode.trim())
                                    isTwoFaWorking = false
                                    res.onSuccess {
                                        backupCodes = it.backupCodes
                                        actionCode = ""
                                        twoFaStatus = TwoFactorStatusResponse(true, it.backupCodes.size)
                                    }
                                    res.onFailure { twoFaError = it.message }
                                }
                            },
                            enabled = !isTwoFaWorking && actionCode.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.profile_new_backup), maxLines = 1)
                        }
                        Button(
                            onClick = {
                                isTwoFaWorking = true
                                twoFaError = null
                                scope.launch {
                                    val res = repository.disableTwoFactor("me", actionCode.trim())
                                    isTwoFaWorking = false
                                    res.onSuccess {
                                        actionCode = ""
                                        backupCodes = null
                                        twoFaStatus = TwoFactorStatusResponse(false, 0)
                                    }
                                    res.onFailure { twoFaError = it.message }
                                }
                            },
                            enabled = !isTwoFaWorking && actionCode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.twofa_disable_btn))
                        }
                    }
                }

                if (!twoFaError.isNullOrBlank()) {
                    Text(twoFaError!!, color = StatusError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // App preferences
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.profile_prefs_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LanguageSelectorField(modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.profile_theme), style = MaterialTheme.typography.labelMedium)
                val themeLabels = mapOf(
                    ThemeMode.SYSTEM to R.string.profile_theme_system,
                    ThemeMode.LIGHT to R.string.profile_theme_light,
                    ThemeMode.DARK to R.string.profile_theme_dark
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { scope.launch { repository.setThemeMode(mode) } },
                            shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                        ) {
                            Text(stringResource(themeLabels[mode] ?: R.string.profile_theme_system))
                        }
                    }
                }
                Text(stringResource(R.string.profile_log_lines), style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(100, 200, 500, 1000).forEachIndexed { idx, count ->
                        SegmentedButton(
                            selected = defaultLogLines == count,
                            onClick = { scope.launch { repository.setLogLines(count) } },
                            shape = SegmentedButtonDefaults.itemShape(idx, 4)
                        ) {
                            Text("$count")
                        }
                    }
                }
            }
        }

        // Session actions
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.profile_session_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onSwitchServer, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.more_switch_server))
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.more_logout))
                    }
                }
            }
        }
    }
}
