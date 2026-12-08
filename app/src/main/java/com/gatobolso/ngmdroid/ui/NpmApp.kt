package com.gatobolso.ngmdroid.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.UpdateUserAuthRequest
import com.gatobolso.ngmdroid.ui.components.ConfirmDeleteScreen
import com.gatobolso.ngmdroid.ui.components.NpmHeaderBar
import com.gatobolso.ngmdroid.ui.screens.AccessListEditorScreen
import com.gatobolso.ngmdroid.ui.screens.AccessListsScreen
import com.gatobolso.ngmdroid.ui.screens.AddCertificateScreen
import com.gatobolso.ngmdroid.ui.screens.AuditLogDetailScreen
import com.gatobolso.ngmdroid.ui.screens.AuditLogsScreen
import com.gatobolso.ngmdroid.ui.screens.CertificatesScreen
import com.gatobolso.ngmdroid.ui.screens.ChangePasswordScreen
import com.gatobolso.ngmdroid.ui.screens.DashboardScreen
import com.gatobolso.ngmdroid.ui.screens.DeadHostEditorScreen
import com.gatobolso.ngmdroid.ui.screens.HostTab
import com.gatobolso.ngmdroid.ui.screens.HostsScreen
import com.gatobolso.ngmdroid.ui.screens.LogInitialTarget
import com.gatobolso.ngmdroid.ui.screens.LoginScreen
import com.gatobolso.ngmdroid.ui.screens.LogsScreen
import com.gatobolso.ngmdroid.ui.screens.MoreScreen
import com.gatobolso.ngmdroid.ui.screens.ProfileScreen
import com.gatobolso.ngmdroid.ui.screens.ProxyHostEditorScreen
import com.gatobolso.ngmdroid.ui.screens.RedirectionHostEditorScreen
import com.gatobolso.ngmdroid.ui.screens.SettingsScreen
import com.gatobolso.ngmdroid.ui.screens.StreamEditorScreen
import com.gatobolso.ngmdroid.ui.screens.UserEditorScreen
import com.gatobolso.ngmdroid.ui.screens.UserPermissionsScreen
import com.gatobolso.ngmdroid.ui.screens.UserTwoFactorAdminScreen
import com.gatobolso.ngmdroid.ui.screens.UsersScreen
import com.gatobolso.ngmdroid.ui.theme.NGMDroidTheme
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.ui.theme.ThemeMode
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.launch

private sealed interface DeleteTarget {
    @get:StringRes
    val titleRes: Int

    @get:StringRes
    val messageRes: Int

    val arg: Any

    data class ProxyHost(val id: Int, val label: String) : DeleteTarget {
        override val titleRes: Int = R.string.hosts_delete_proxy_title
        override val messageRes: Int = R.string.hosts_delete_proxy_msg
        override val arg: Any = label
    }

    data class RedirectionHost(val id: Int, val label: String) : DeleteTarget {
        override val titleRes: Int = R.string.hosts_delete_redir_title
        override val messageRes: Int = R.string.hosts_delete_redir_msg
        override val arg: Any = label
    }

    data class Stream(val id: Int, val port: Int) : DeleteTarget {
        override val titleRes: Int = R.string.hosts_delete_stream_title
        override val messageRes: Int = R.string.hosts_delete_stream_msg
        override val arg: Any = port
    }

    data class DeadHost(val id: Int, val label: String) : DeleteTarget {
        override val titleRes: Int = R.string.hosts_delete_dead_title
        override val messageRes: Int = R.string.hosts_delete_dead_msg
        override val arg: Any = label
    }

    data class AccessList(val id: Int, val name: String) : DeleteTarget {
        override val titleRes: Int = R.string.access_delete_title
        override val messageRes: Int = R.string.access_delete_msg
        override val arg: Any = name
    }

    data class Certificate(val id: Int, val label: String) : DeleteTarget {
        override val titleRes: Int = R.string.certs_delete_title
        override val messageRes: Int = R.string.certs_delete_msg
        override val arg: Any = label
    }

    data class User(val id: Int, val label: String) : DeleteTarget {
        override val titleRes: Int = R.string.users_delete_title
        override val messageRes: Int = R.string.users_delete_msg
        override val arg: Any = label
    }
}

private sealed interface NavEntry {
    // Primary scaffold screens
    data object Dashboard : NavEntry
    data class Hosts(val tab: HostTab = HostTab.PROXY) : NavEntry
    data object AccessLists : NavEntry
    data object Certificates : NavEntry
    data object More : NavEntry
    data object Users : NavEntry
    data object AuditLogs : NavEntry
    data class Logs(val initialTarget: LogInitialTarget? = null) : NavEntry
    data object Settings : NavEntry
    data object Profile : NavEntry

    // Full-screen editors / details / confirmations (no modal popups)
    data class ProxyHostEditor(val hostId: Int? = null) : NavEntry
    data class RedirectionHostEditor(val hostId: Int? = null) : NavEntry
    data class StreamEditor(val streamId: Int? = null) : NavEntry
    data class DeadHostEditor(val hostId: Int? = null) : NavEntry
    data class AccessListEditor(val listId: Int? = null) : NavEntry
    data class AddCertificate(val initialCustom: Boolean = false) : NavEntry
    data class UserEditor(val userId: Int? = null) : NavEntry
    data class ChangePassword(
        val userIdOrMe: String,
        val targetDisplayName: String?,
        val requireCurrent: Boolean
    ) : NavEntry
    data class UserPermissionsEditor(val userId: Int) : NavEntry
    data class UserTwoFactorAdmin(val userId: Int) : NavEntry
    data class AuditLogDetail(val logId: Int) : NavEntry
    data class ConfirmDelete(val target: DeleteTarget) : NavEntry
}

private fun NavEntry.isFullScreenModal(): Boolean = when (this) {
    is NavEntry.ProxyHostEditor,
    is NavEntry.RedirectionHostEditor,
    is NavEntry.StreamEditor,
    is NavEntry.DeadHostEditor,
    is NavEntry.AccessListEditor,
    is NavEntry.AddCertificate,
    is NavEntry.UserEditor,
    is NavEntry.ChangePassword,
    is NavEntry.UserPermissionsEditor,
    is NavEntry.UserTwoFactorAdmin,
    is NavEntry.AuditLogDetail,
    is NavEntry.ConfirmDelete -> true
    else -> false
}

@Composable
fun NpmApp(repository: NpmRepository) {
    val session by repository.session.collectAsState()
    val themeMode by repository.themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    val logLines by repository.logLinesFlow.collectAsState(initial = 200)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Internal navigation history stack (not rendered in UI)
    val backStack = remember { mutableStateListOf<NavEntry>(NavEntry.Dashboard) }
    val currentEntry = backStack.lastOrNull() ?: NavEntry.Dashboard
    var lastHostTab by remember { mutableStateOf(HostTab.PROXY) }

    fun navigateTo(entry: NavEntry) {
        if (entry is NavEntry.Hosts) {
            lastHostTab = entry.tab
        }
        if (backStack.lastOrNull() == entry) return
        if (backStack.size >= 50) {
            backStack.removeAt(0)
        }
        backStack.add(entry)
    }

    fun replaceTop(entry: NavEntry) {
        if (entry is NavEntry.Hosts) {
            lastHostTab = entry.tab
        }
        if (backStack.isEmpty()) {
            backStack.add(entry)
        } else {
            backStack[backStack.lastIndex] = entry
        }
    }

    fun popBackStack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    LaunchedEffect(session.loggedIn) {
        if (!session.loggedIn) {
            backStack.clear()
            backStack.add(NavEntry.Dashboard)
            lastHostTab = HostTab.PROXY
        }
    }

    val errorMessage = session.error?.asString()
    val actionMessage = session.actionMessage?.asString()

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errorMessage)
            repository.clearError()
        }
    }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            repository.clearActionMessage()
        }
    }

    NGMDroidTheme(themeMode = themeMode) {
        if (!session.initialized) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            return@NGMDroidTheme
        }

        if (!session.loggedIn) {
            LoginScreen(
                repository = repository,
                session = session
            )
            return@NGMDroidTheme
        }

        val user = session.currentUser

        // Render full-screen editors/details/confirmations directly without bottom bar
        if (currentEntry.isFullScreenModal()) {
            when (currentEntry) {
                is NavEntry.ProxyHostEditor -> ProxyHostEditorScreen(
                    repository = repository,
                    initial = currentEntry.hostId?.let { id ->
                        session.proxyHosts.firstOrNull { it.id == id }
                    },
                    accessLists = session.accessLists,
                    certificates = session.certificates,
                    dnsProviders = session.dnsProviders,
                    defaultEmail = user?.email.orEmpty(),
                    onBack = { popBackStack() }
                )
                is NavEntry.RedirectionHostEditor -> RedirectionHostEditorScreen(
                    repository = repository,
                    initial = currentEntry.hostId?.let { id ->
                        session.redirectionHosts.firstOrNull { it.id == id }
                    },
                    certificates = session.certificates,
                    dnsProviders = session.dnsProviders,
                    defaultEmail = user?.email.orEmpty(),
                    onBack = { popBackStack() }
                )
                is NavEntry.StreamEditor -> StreamEditorScreen(
                    repository = repository,
                    initial = currentEntry.streamId?.let { id ->
                        session.streams.firstOrNull { it.id == id }
                    },
                    certificates = session.certificates,
                    dnsProviders = session.dnsProviders,
                    defaultEmail = user?.email.orEmpty(),
                    onBack = { popBackStack() }
                )
                is NavEntry.DeadHostEditor -> DeadHostEditorScreen(
                    repository = repository,
                    initial = currentEntry.hostId?.let { id ->
                        session.deadHosts.firstOrNull { it.id == id }
                    },
                    certificates = session.certificates,
                    dnsProviders = session.dnsProviders,
                    defaultEmail = user?.email.orEmpty(),
                    onBack = { popBackStack() }
                )
                is NavEntry.AccessListEditor -> AccessListEditorScreen(
                    repository = repository,
                    initial = currentEntry.listId?.let { id ->
                        session.accessLists.firstOrNull { it.id == id }
                    },
                    onBack = { popBackStack() }
                )
                is NavEntry.AddCertificate -> AddCertificateScreen(
                    repository = repository,
                    session = session,
                    initialCustom = currentEntry.initialCustom,
                    onBack = { popBackStack() }
                )
                is NavEntry.UserEditor -> {
                    val target = currentEntry.userId?.let { id ->
                        session.users.firstOrNull { it.id == id }
                    }
                    UserEditorScreen(
                        repository = repository,
                        initial = target,
                        isSelf = target != null && target.id == user?.id,
                        onBack = { popBackStack() }
                    )
                }
                is NavEntry.ChangePassword -> ChangePasswordScreen(
                    title = if (currentEntry.targetDisplayName != null) {
                        stringResource(R.string.password_change_user_fmt, currentEntry.targetDisplayName)
                    } else {
                        stringResource(R.string.password_change_my)
                    },
                    requireCurrentPassword = currentEntry.requireCurrent,
                    onBack = { popBackStack() },
                    onSave = { current, newPass ->
                        repository.updateUserPassword(
                            currentEntry.userIdOrMe,
                            UpdateUserAuthRequest(current = current, secret = newPass)
                        )
                    }
                )
                is NavEntry.UserPermissionsEditor -> {
                    val target = session.users.firstOrNull { it.id == currentEntry.userId }
                    if (target != null) {
                        UserPermissionsScreen(
                            repository = repository,
                            user = target,
                            proxyHosts = session.proxyHosts,
                            onBack = { popBackStack() }
                        )
                    } else {
                        LaunchedEffect(currentEntry) { popBackStack() }
                    }
                }
                is NavEntry.UserTwoFactorAdmin -> {
                    val target = session.users.firstOrNull { it.id == currentEntry.userId }
                    if (target != null) {
                        UserTwoFactorAdminScreen(
                            user = target,
                            repository = repository,
                            onBack = { popBackStack() }
                        )
                    } else {
                        LaunchedEffect(currentEntry) { popBackStack() }
                    }
                }
                is NavEntry.AuditLogDetail -> {
                    val log = session.auditLogs.firstOrNull { it.id == currentEntry.logId }
                    if (log != null) {
                        AuditLogDetailScreen(
                            log = log,
                            onBack = { popBackStack() }
                        )
                    } else {
                        LaunchedEffect(currentEntry) { popBackStack() }
                    }
                }
                is NavEntry.ConfirmDelete -> {
                    var isDeleting by remember(currentEntry) { mutableStateOf(false) }
                    ConfirmDeleteScreen(
                        title = stringResource(currentEntry.target.titleRes),
                        message = stringResource(currentEntry.target.messageRes, currentEntry.target.arg),
                        isWorking = isDeleting,
                        onConfirm = {
                            isDeleting = true
                            scope.launch {
                                when (val t = currentEntry.target) {
                                    is DeleteTarget.ProxyHost -> repository.deleteProxyHost(t.id)
                                    is DeleteTarget.RedirectionHost -> repository.deleteRedirectionHost(t.id)
                                    is DeleteTarget.Stream -> repository.deleteStream(t.id)
                                    is DeleteTarget.DeadHost -> repository.deleteDeadHost(t.id)
                                    is DeleteTarget.AccessList -> repository.deleteAccessList(t.id)
                                    is DeleteTarget.Certificate -> repository.deleteCertificate(t.id)
                                    is DeleteTarget.User -> repository.deleteUser(t.id)
                                }
                                isDeleting = false
                                popBackStack()
                            }
                        },
                        onBack = { popBackStack() }
                    )
                }
                else -> Unit
            }
            return@NGMDroidTheme
        }

        BackHandler(enabled = backStack.size > 1) {
            popBackStack()
        }

        val canViewAnyHost = user != null && (
            user.canView("proxy_hosts") ||
                user.canView("redirection_hosts") ||
                user.canView("streams") ||
                user.canView("dead_hosts")
            )
        val canViewAccess = user?.canView("access_lists") == true
        val canViewCerts = user?.canView("certificates") == true

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    NpmHeaderBar(
                        session = session,
                        themeMode = themeMode,
                        canNavigateBack = backStack.size > 1,
                        onBack = { popBackStack() },
                        onRefresh = { scope.launch { repository.refreshAll() } },
                        onCycleTheme = {
                            val next = when (themeMode) {
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                            }
                            scope.launch { repository.setThemeMode(next) }
                        },
                        onOpenProfile = { navigateTo(NavEntry.Profile) },
                        onRestoreAdmin = { scope.launch { repository.restoreAdminSession() } }
                    )
                    if (session.impersonatedFromToken != null) {
                        Surface(
                            color = StatusWarning.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.header_impersonating_fmt,
                                    user?.name?.ifBlank { user.email }.orEmpty()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarning,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentEntry == NavEntry.Dashboard,
                        onClick = { navigateTo(NavEntry.Dashboard) },
                        icon = { Icon(Icons.Outlined.Dashboard, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_dashboard), maxLines = 1) }
                    )
                    if (canViewAnyHost) {
                        NavigationBarItem(
                            selected = currentEntry is NavEntry.Hosts,
                            onClick = { navigateTo(NavEntry.Hosts(lastHostTab)) },
                            icon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_hosts), maxLines = 1) }
                        )
                    }
                    if (canViewAccess) {
                        NavigationBarItem(
                            selected = currentEntry == NavEntry.AccessLists,
                            onClick = { navigateTo(NavEntry.AccessLists) },
                            icon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_access), maxLines = 1) }
                        )
                    }
                    if (canViewCerts) {
                        NavigationBarItem(
                            selected = currentEntry == NavEntry.Certificates,
                            onClick = { navigateTo(NavEntry.Certificates) },
                            icon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_ssl), maxLines = 1) }
                        )
                    }

                    val inMore = currentEntry in setOf(
                        NavEntry.More,
                        NavEntry.Users,
                        NavEntry.AuditLogs,
                        NavEntry.Settings,
                        NavEntry.Profile
                    ) || currentEntry is NavEntry.Logs
                    NavigationBarItem(
                        selected = inMore,
                        onClick = { navigateTo(NavEntry.More) },
                        icon = { Icon(Icons.Outlined.MoreHoriz, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_more), maxLines = 1) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentEntry) {
                    NavEntry.Dashboard -> DashboardScreen(
                        session = session,
                        onOpenHostTab = { tab -> navigateTo(NavEntry.Hosts(tab)) },
                        onOpenAccessLists = { navigateTo(NavEntry.AccessLists) },
                        onOpenCertificates = { navigateTo(NavEntry.Certificates) },
                        onOpenUsers = { navigateTo(NavEntry.Users) },
                        onOpenAuditLogs = { navigateTo(NavEntry.AuditLogs) },
                        onOpenLogs = { navigateTo(NavEntry.Logs(null)) },
                        onOpenSettings = { navigateTo(NavEntry.Settings) }
                    )
                    is NavEntry.Hosts -> HostsScreen(
                        repository = repository,
                        session = session,
                        selectedTab = currentEntry.tab,
                        onSelectTab = { tab -> replaceTop(NavEntry.Hosts(tab)) },
                        onViewHostLogs = { hostType, hostId ->
                            navigateTo(
                                NavEntry.Logs(
                                    LogInitialTarget(
                                        type = "host",
                                        hostType = hostType,
                                        hostId = hostId
                                    )
                                )
                            )
                        },
                        onCreateHost = { tab ->
                            val editor = when (tab) {
                                HostTab.PROXY -> NavEntry.ProxyHostEditor(null)
                                HostTab.REDIRECTION -> NavEntry.RedirectionHostEditor(null)
                                HostTab.STREAMS -> NavEntry.StreamEditor(null)
                                HostTab.DEAD -> NavEntry.DeadHostEditor(null)
                            }
                            navigateTo(editor)
                        },
                        onEditProxyHost = { id -> navigateTo(NavEntry.ProxyHostEditor(id)) },
                        onEditRedirectionHost = { id -> navigateTo(NavEntry.RedirectionHostEditor(id)) },
                        onEditStream = { id -> navigateTo(NavEntry.StreamEditor(id)) },
                        onEditDeadHost = { id -> navigateTo(NavEntry.DeadHostEditor(id)) },
                        onDeleteProxyHost = { host ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.ProxyHost(host.id, host.domainNames.joinToString(", "))
                                )
                            )
                        },
                        onDeleteRedirectionHost = { host ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.RedirectionHost(host.id, host.domainNames.joinToString(", "))
                                )
                            )
                        },
                        onDeleteStream = { stream ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.Stream(stream.id, stream.incomingPort)
                                )
                            )
                        },
                        onDeleteDeadHost = { host ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.DeadHost(host.id, host.domainNames.joinToString(", "))
                                )
                            )
                        }
                    )
                    NavEntry.AccessLists -> AccessListsScreen(
                        session = session,
                        onCreateAccessList = { navigateTo(NavEntry.AccessListEditor(null)) },
                        onEditAccessList = { id -> navigateTo(NavEntry.AccessListEditor(id)) },
                        onDeleteAccessList = { list ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.AccessList(list.id, list.name)
                                )
                            )
                        }
                    )
                    NavEntry.Certificates -> CertificatesScreen(
                        repository = repository,
                        session = session,
                        onAddCertificate = { navigateTo(NavEntry.AddCertificate(false)) },
                        onDeleteCertificate = { cert ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.Certificate(
                                        cert.id,
                                        cert.niceName.ifBlank { cert.domainNames.joinToString(", ") }
                                    )
                                )
                            )
                        }
                    )
                    NavEntry.More -> MoreScreen(
                        session = session,
                        onOpenUsers = { navigateTo(NavEntry.Users) },
                        onOpenAuditLogs = { navigateTo(NavEntry.AuditLogs) },
                        onOpenLogs = { navigateTo(NavEntry.Logs(null)) },
                        onOpenSettings = { navigateTo(NavEntry.Settings) },
                        onOpenProfile = { navigateTo(NavEntry.Profile) },
                        onSwitchServer = { scope.launch { repository.switchServer() } },
                        onLogout = { scope.launch { repository.logout() } }
                    )
                    NavEntry.Users -> UsersScreen(
                        repository = repository,
                        session = session,
                        onCreateUser = { navigateTo(NavEntry.UserEditor(null)) },
                        onEditUser = { id -> navigateTo(NavEntry.UserEditor(id)) },
                        onChangePassword = { target ->
                            navigateTo(
                                NavEntry.ChangePassword(
                                    userIdOrMe = target.id.toString(),
                                    targetDisplayName = target.name.ifBlank { target.email },
                                    requireCurrent = target.id == (user?.id ?: -1)
                                )
                            )
                        },
                        onEditPermissions = { id -> navigateTo(NavEntry.UserPermissionsEditor(id)) },
                        onManageTwoFactor = { id -> navigateTo(NavEntry.UserTwoFactorAdmin(id)) },
                        onDeleteUser = { target ->
                            navigateTo(
                                NavEntry.ConfirmDelete(
                                    DeleteTarget.User(target.id, target.name.ifBlank { target.email })
                                )
                            )
                        }
                    )
                    NavEntry.AuditLogs -> AuditLogsScreen(
                        session = session,
                        onOpenAuditDetail = { logId -> navigateTo(NavEntry.AuditLogDetail(logId)) }
                    )
                    is NavEntry.Logs -> LogsScreen(
                        repository = repository,
                        defaultLines = logLines,
                        initialTarget = currentEntry.initialTarget
                    )
                    NavEntry.Settings -> SettingsScreen(
                        repository = repository,
                        session = session
                    )
                    NavEntry.Profile -> ProfileScreen(
                        repository = repository,
                        session = session,
                        themeMode = themeMode,
                        defaultLogLines = logLines,
                        onOpenChangePassword = {
                            navigateTo(
                                NavEntry.ChangePassword(
                                    userIdOrMe = "me",
                                    targetDisplayName = null,
                                    requireCurrent = true
                                )
                            )
                        },
                        onSwitchServer = { scope.launch { repository.switchServer() } },
                        onLogout = { scope.launch { repository.logout() } }
                    )
                    else -> Unit
                }
            }
        }
    }
}
