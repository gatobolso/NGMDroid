package com.gatobolso.ngmdroid.data

import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.model.*
import com.gatobolso.ngmdroid.ui.theme.ThemeMode
import com.gatobolso.ngmdroid.util.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import java.util.UUID

data class AppSessionState(
    val initialized: Boolean = false,
    val loggedIn: Boolean = false,
    val isConnecting: Boolean = false,
    val error: UiText? = null,
    val profiles: List<ServerProfile> = emptyList(),
    val activeProfile: ServerProfile? = null,
    val health: HealthResponse? = null,
    val versionCheck: VersionCheckResponse? = null,
    val pending2faChallenge: String? = null,
    val pendingIdentity: String = "",
    val pendingPassword: String = "",
    val currentUser: User? = null,
    val hostReport: HostReport = HostReport(),
    val proxyHosts: List<ProxyHost> = emptyList(),
    val redirectionHosts: List<RedirectionHost> = emptyList(),
    val deadHosts: List<DeadHost> = emptyList(),
    val streams: List<Stream> = emptyList(),
    val accessLists: List<AccessList> = emptyList(),
    val certificates: List<Certificate> = emptyList(),
    val dnsProviders: List<DnsProvider> = emptyList(),
    val users: List<User> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val settings: List<Setting> = emptyList(),
    val isRefreshingData: Boolean = false,
    val actionMessage: UiText? = null,
    val impersonatedFromToken: String? = null
)

class NpmRepository(private val prefs: SessionPreferences) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val api = NpmApiClient()

    private val _session = MutableStateFlow(AppSessionState())
    val session: StateFlow<AppSessionState> = _session.asStateFlow()

    val themeModeFlow: Flow<ThemeMode> = prefs.themeModeFlow
    val logLinesFlow: Flow<Int> = prefs.logLinesFlow

    init {
        api.onUnauthorized = {
            scope.launch {
                handleUnauthorized()
            }
        }
        scope.launch { restoreSession() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    suspend fun setLogLines(lines: Int) {
        prefs.setLogLines(lines)
    }

    fun clearError() {
        _session.update { it.copy(error = null) }
    }

    fun clearActionMessage() {
        _session.update { it.copy(actionMessage = null) }
    }

    fun cancel2FA() {
        _session.update {
            it.copy(
                pending2faChallenge = null,
                pendingPassword = "",
                error = null
            )
        }
    }

    private suspend fun restoreSession() {
        val profiles = prefs.getProfiles()
        val activeId = prefs.getActiveProfileId()
        val active = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()

        _session.update {
            it.copy(
                profiles = profiles,
                activeProfile = active
            )
        }

        if (active == null || active.baseUrl.isBlank()) {
            _session.update { it.copy(initialized = true) }
            return
        }

        api.configure(
            baseUrl = active.baseUrl,
            basePath = active.basePath,
            token = active.token,
            allowInsecureTls = active.allowInsecureTls
        )

        val health = runCatching { api.getHealth() }.getOrNull()
        _session.update { it.copy(health = health) }

        if (active.token.isNotBlank()) {
            try {
                // Attempt token refresh or verify current user
                val freshToken = runCatching { api.refreshToken() }.getOrNull()
                if (freshToken != null && freshToken.token.isNotBlank()) {
                    saveTokenToActiveProfile(freshToken)
                }
                val me = api.getMe()
                _session.update {
                    it.copy(
                        initialized = true,
                        loggedIn = true,
                        currentUser = me,
                        error = null
                    )
                }
                refreshAll()
            } catch (_: Exception) {
                api.clearSession()
                _session.update {
                    it.copy(
                        initialized = true,
                        loggedIn = false,
                        currentUser = null
                    )
                }
            }
        } else {
            _session.update { it.copy(initialized = true) }
        }
    }

    private suspend fun handleUnauthorized() {
        val active = _session.value.activeProfile
        if (active != null && active.token.isNotBlank()) {
            val cleared = active.copy(token = "", tokenExpires = "")
            upsertProfile(cleared, setActive = true)
        }
        api.clearSession()
        _session.update {
            it.copy(
                loggedIn = false,
                currentUser = null,
                pending2faChallenge = null,
                impersonatedFromToken = null,
                error = UiText.Resource(R.string.msg_session_expired)
            )
        }
    }

    suspend fun probeServer(
        baseUrl: String,
        basePath: String,
        allowInsecureTls: Boolean
    ): Result<HealthResponse> {
        return try {
            val tempApi = NpmApiClient()
            tempApi.configure(baseUrl, basePath, "", allowInsecureTls)
            val health = tempApi.getHealth()
            _session.update { it.copy(health = health, error = null) }
            Result.success(health)
        } catch (e: Exception) {
            val uiErr = e.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                ?: UiText.Resource(R.string.login_err_connect)
            _session.update { it.copy(error = uiErr) }
            Result.failure(e)
        }
    }

    suspend fun completeInitialSetup(
        name: String,
        baseUrl: String,
        basePath: String,
        allowInsecureTls: Boolean,
        fullName: String,
        nickname: String,
        email: String,
        password: String,
        existingId: String?
    ) {
        _session.update { it.copy(isConnecting = true, error = null) }
        try {
            api.configure(baseUrl, basePath, "", allowInsecureTls)
            api.createUser(
                CreateUserRequest(
                    name = fullName.trim(),
                    nickname = nickname.trim().ifBlank { fullName.trim() },
                    email = email.trim(),
                    roles = listOf("admin"),
                    isDisabled = false,
                    auth = UserAuthPayload(secret = password)
                ),
                includeAuth = false
            )
            // Automatically log in with the newly created admin account
            loginWithServer(
                name = name,
                baseUrl = baseUrl,
                basePath = basePath,
                identity = email.trim(),
                password = password,
                allowInsecureTls = allowInsecureTls,
                existingId = existingId
            )
        } catch (e: Exception) {
            _session.update {
                it.copy(
                    isConnecting = false,
                    error = UiText.Dynamic(e.message ?: "Initial setup failed")
                )
            }
        }
    }

    suspend fun loginWithServer(
        name: String,
        baseUrl: String,
        basePath: String,
        identity: String,
        password: String,
        allowInsecureTls: Boolean,
        existingId: String? = null
    ) {
        _session.update { it.copy(isConnecting = true, error = null) }
        try {
            val normUrl = api.normalizeBaseUrl(baseUrl)
            val normPath = api.normalizeBasePath(basePath)
            val profileId = existingId ?: UUID.randomUUID().toString()
            val profileName = name.trim().ifBlank {
                normUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")
            }

            api.configure(normUrl, normPath, "", allowInsecureTls)
            val health = runCatching { api.getHealth() }.getOrNull()
            if (health != null && !health.setup) {
                _session.update {
                    it.copy(
                        isConnecting = false,
                        health = health,
                        error = UiText.Resource(R.string.msg_setup_incomplete)
                    )
                }
                return
            }

            when (val outcome = api.login(identity.trim(), password)) {
                is LoginOutcome.RequiresTwoFactor -> {
                    val draft = ServerProfile(
                        id = profileId,
                        name = profileName,
                        baseUrl = normUrl,
                        basePath = normPath,
                        savedIdentity = identity.trim(),
                        allowInsecureTls = allowInsecureTls
                    )
                    upsertProfile(draft, setActive = true)
                    _session.update {
                        it.copy(
                            isConnecting = false,
                            health = health,
                            pending2faChallenge = outcome.challengeToken,
                            pendingIdentity = identity.trim(),
                            pendingPassword = password
                        )
                    }
                }
                is LoginOutcome.Authenticated -> {
                    finishLogin(
                        profileId = profileId,
                        profileName = profileName,
                        baseUrl = normUrl,
                        basePath = normPath,
                        identity = identity.trim(),
                        allowInsecureTls = allowInsecureTls,
                        tokenResponse = outcome.token,
                        health = health
                    )
                }
            }
        } catch (e: Exception) {
            _session.update {
                it.copy(
                    isConnecting = false,
                    error = UiText.Dynamic(e.message ?: "Login failed")
                )
            }
        }
    }

    suspend fun verifyTwoFactorLogin(code: String) {
        val challenge = _session.value.pending2faChallenge ?: return
        val active = _session.value.activeProfile ?: return
        _session.update { it.copy(isConnecting = true, error = null) }
        try {
            val tokenRes = api.verify2FA(challenge, code.trim())
            finishLogin(
                profileId = active.id,
                profileName = active.name,
                baseUrl = active.baseUrl,
                basePath = active.basePath,
                identity = _session.value.pendingIdentity.ifBlank { active.savedIdentity },
                allowInsecureTls = active.allowInsecureTls,
                tokenResponse = tokenRes,
                health = _session.value.health
            )
        } catch (e: Exception) {
            _session.update {
                it.copy(
                    isConnecting = false,
                    error = UiText.Dynamic(e.message ?: "Invalid 2FA code")
                )
            }
        }
    }

    private suspend fun finishLogin(
        profileId: String,
        profileName: String,
        baseUrl: String,
        basePath: String,
        identity: String,
        allowInsecureTls: Boolean,
        tokenResponse: TokenResponse,
        health: HealthResponse?
    ) {
        api.configure(baseUrl, basePath, tokenResponse.token, allowInsecureTls)
        val me = api.getMe()
        val profile = ServerProfile(
            id = profileId,
            name = profileName,
            baseUrl = baseUrl,
            basePath = basePath,
            savedIdentity = identity,
            token = tokenResponse.token,
            tokenExpires = tokenResponse.expires,
            allowInsecureTls = allowInsecureTls
        )
        upsertProfile(profile, setActive = true)
        _session.update {
            it.copy(
                initialized = true,
                loggedIn = true,
                isConnecting = false,
                health = health,
                pending2faChallenge = null,
                pendingIdentity = "",
                pendingPassword = "",
                currentUser = me,
                error = null,
                impersonatedFromToken = null
            )
        }
        refreshAll()
    }

    private suspend fun saveTokenToActiveProfile(tokenResponse: TokenResponse) {
        val active = _session.value.activeProfile ?: return
        val updated = active.copy(token = tokenResponse.token, tokenExpires = tokenResponse.expires)
        api.configure(updated.baseUrl, updated.basePath, updated.token, updated.allowInsecureTls)
        upsertProfile(updated, setActive = true)
    }

    private suspend fun upsertProfile(profile: ServerProfile, setActive: Boolean) {
        val current = _session.value.profiles.toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        if (idx >= 0) current[idx] = profile else current.add(0, profile)
        prefs.saveProfiles(current)
        if (setActive) {
            prefs.setActiveProfileId(profile.id)
        }
        _session.update {
            it.copy(
                profiles = current,
                activeProfile = if (setActive) profile else it.activeProfile
            )
        }
    }

    suspend fun deleteProfile(profileId: String) {
        val updated = _session.value.profiles.filterNot { it.id == profileId }
        prefs.saveProfiles(updated)
        val nextActive = if (_session.value.activeProfile?.id == profileId) updated.firstOrNull() else _session.value.activeProfile
        prefs.setActiveProfileId(nextActive?.id)
        _session.update {
            it.copy(
                profiles = updated,
                activeProfile = nextActive
            )
        }
    }

    suspend fun selectProfile(profile: ServerProfile) {
        prefs.setActiveProfileId(profile.id)
        api.configure(profile.baseUrl, profile.basePath, profile.token, profile.allowInsecureTls)
        _session.update {
            it.copy(
                activeProfile = profile,
                loggedIn = false,
                currentUser = null,
                pending2faChallenge = null,
                error = null,
                impersonatedFromToken = null
            )
        }
        val health = runCatching { api.getHealth() }.getOrNull()
        _session.update { it.copy(health = health) }
        if (profile.token.isNotBlank()) {
            try {
                val me = api.getMe()
                _session.update { it.copy(loggedIn = true, currentUser = me) }
                refreshAll()
            } catch (_: Exception) {
                api.clearSession()
            }
        }
    }

    suspend fun switchServer() {
        api.clearSession()
        _session.update {
            it.copy(
                loggedIn = false,
                currentUser = null,
                pending2faChallenge = null,
                impersonatedFromToken = null,
                error = null
            )
        }
    }

    suspend fun logout() {
        val active = _session.value.activeProfile
        if (active != null) {
            upsertProfile(active.copy(token = "", tokenExpires = ""), setActive = true)
        }
        api.clearSession()
        _session.update {
            it.copy(
                loggedIn = false,
                currentUser = null,
                pending2faChallenge = null,
                impersonatedFromToken = null,
                proxyHosts = emptyList(),
                redirectionHosts = emptyList(),
                deadHosts = emptyList(),
                streams = emptyList(),
                accessLists = emptyList(),
                certificates = emptyList(),
                users = emptyList(),
                auditLogs = emptyList(),
                settings = emptyList(),
                hostReport = HostReport(),
                error = null
            )
        }
    }

    suspend fun refreshAll() = coroutineScope {
        val user = _session.value.currentUser ?: runCatching { api.getMe() }.getOrNull() ?: return@coroutineScope
        _session.update { it.copy(isRefreshingData = true, currentUser = user) }
        try {
            val healthDef = async { runCatching { api.getHealth() }.getOrNull() }
            val reportDef = async { runCatching { api.getHostReport() }.getOrNull() }
            val versionDef = async {
                if (user.isAdmin) runCatching { api.checkVersion() }.getOrNull() else null
            }
            val proxyDef = async {
                if (user.canView("proxy_hosts")) runCatching { api.getProxyHosts() }.getOrNull() else emptyList()
            }
            val redirDef = async {
                if (user.canView("redirection_hosts")) runCatching { api.getRedirectionHosts() }.getOrNull() else emptyList()
            }
            val deadDef = async {
                if (user.canView("dead_hosts")) runCatching { api.getDeadHosts() }.getOrNull() else emptyList()
            }
            val streamDef = async {
                if (user.canView("streams")) runCatching { api.getStreams() }.getOrNull() else emptyList()
            }
            val accessDef = async {
                if (user.canView("access_lists")) runCatching { api.getAccessLists() }.getOrNull() else emptyList()
            }
            val certDef = async {
                if (user.canView("certificates")) runCatching { api.getCertificates() }.getOrNull() else emptyList()
            }
            val dnsDef = async {
                if (_session.value.dnsProviders.isEmpty() && user.canView("certificates")) {
                    runCatching { api.getDnsProviders() }.getOrNull()
                } else null
            }
            val usersDef = async {
                if (user.isAdmin) runCatching { api.getUsers() }.getOrNull() else emptyList()
            }
            val auditDef = async {
                if (user.isAdmin) runCatching { api.getAuditLogs() }.getOrNull() else emptyList()
            }
            val settingsDef = async {
                if (user.isAdmin) runCatching { api.getSettings() }.getOrNull() else emptyList()
            }

            val health = healthDef.await()
            val report = reportDef.await()
            val version = versionDef.await()
            val proxies = proxyDef.await()
            val redirs = redirDef.await()
            val deads = deadDef.await()
            val streams = streamDef.await()
            val accessLists = accessDef.await()
            val certs = certDef.await()
            val dnsProviders = dnsDef.await()
            val users = usersDef.await()
            val audits = auditDef.await()
            val settings = settingsDef.await()

            _session.update { state ->
                state.copy(
                    isRefreshingData = false,
                    health = health ?: state.health,
                    hostReport = report ?: state.hostReport,
                    versionCheck = version ?: state.versionCheck,
                    proxyHosts = proxies ?: state.proxyHosts,
                    redirectionHosts = redirs ?: state.redirectionHosts,
                    deadHosts = deads ?: state.deadHosts,
                    streams = streams ?: state.streams,
                    accessLists = accessLists ?: state.accessLists,
                    certificates = certs ?: state.certificates,
                    dnsProviders = dnsProviders ?: state.dnsProviders,
                    users = users ?: state.users,
                    auditLogs = audits ?: state.auditLogs,
                    settings = settings ?: state.settings
                )
            }
        } catch (e: Exception) {
            _session.update {
                it.copy(isRefreshingData = false, error = UiText.Dynamic(e.message ?: "Refresh failed"))
            }
        }
    }

    // ---- Helper wrapper for mutations ----

    private suspend fun <T> performAction(
        successMessage: UiText? = null,
        block: suspend () -> T
    ): Result<T> {
        return try {
            val res = block()
            refreshAll()
            if (successMessage != null) {
                _session.update { it.copy(actionMessage = successMessage) }
            }
            Result.success(res)
        } catch (e: Exception) {
            val msg = e.message ?: "Operation failed"
            _session.update { it.copy(error = UiText.Dynamic(msg)) }
            Result.failure(e)
        }
    }

    // ---- Proxy Hosts ----

    suspend fun saveProxyHost(id: Int?, req: SaveProxyHostRequest) = performAction(
        UiText.Resource(if (id == null) R.string.msg_proxy_created else R.string.msg_proxy_updated)
    ) {
        if (id == null) api.createProxyHost(req) else api.updateProxyHost(id, req)
    }

    suspend fun deleteProxyHost(id: Int) = performAction(UiText.Resource(R.string.msg_proxy_deleted)) {
        api.deleteProxyHost(id)
    }

    suspend fun toggleProxyHost(id: Int, enabled: Boolean) = performAction(
        UiText.Resource(if (enabled) R.string.msg_proxy_enabled else R.string.msg_proxy_disabled)
    ) {
        api.setProxyHostEnabled(id, enabled)
    }

    // ---- Redirection Hosts ----

    suspend fun saveRedirectionHost(id: Int?, req: SaveRedirectionHostRequest) = performAction(
        UiText.Resource(if (id == null) R.string.msg_redir_created else R.string.msg_redir_updated)
    ) {
        if (id == null) api.createRedirectionHost(req) else api.updateRedirectionHost(id, req)
    }

    suspend fun deleteRedirectionHost(id: Int) = performAction(UiText.Resource(R.string.msg_redir_deleted)) {
        api.deleteRedirectionHost(id)
    }

    suspend fun toggleRedirectionHost(id: Int, enabled: Boolean) = performAction(
        UiText.Resource(if (enabled) R.string.msg_redir_enabled else R.string.msg_redir_disabled)
    ) {
        api.setRedirectionHostEnabled(id, enabled)
    }

    // ---- Dead (404) Hosts ----

    suspend fun saveDeadHost(id: Int?, req: SaveDeadHostRequest) = performAction(
        UiText.Resource(if (id == null) R.string.msg_dead_created else R.string.msg_dead_updated)
    ) {
        if (id == null) api.createDeadHost(req) else api.updateDeadHost(id, req)
    }

    suspend fun deleteDeadHost(id: Int) = performAction(UiText.Resource(R.string.msg_dead_deleted)) {
        api.deleteDeadHost(id)
    }

    suspend fun toggleDeadHost(id: Int, enabled: Boolean) = performAction(
        UiText.Resource(if (enabled) R.string.msg_dead_enabled else R.string.msg_dead_disabled)
    ) {
        api.setDeadHostEnabled(id, enabled)
    }

    // ---- Streams ----

    suspend fun saveStream(id: Int?, req: SaveStreamRequest) = performAction(
        UiText.Resource(if (id == null) R.string.msg_stream_created else R.string.msg_stream_updated)
    ) {
        if (id == null) api.createStream(req) else api.updateStream(id, req)
    }

    suspend fun deleteStream(id: Int) = performAction(UiText.Resource(R.string.msg_stream_deleted)) {
        api.deleteStream(id)
    }

    suspend fun toggleStream(id: Int, enabled: Boolean) = performAction(
        UiText.Resource(if (enabled) R.string.msg_stream_enabled else R.string.msg_stream_disabled)
    ) {
        api.setStreamEnabled(id, enabled)
    }

    // ---- Access Lists ----

    suspend fun saveAccessList(id: Int?, req: SaveAccessListRequest) = performAction(
        UiText.Resource(if (id == null) R.string.msg_access_created else R.string.msg_access_updated)
    ) {
        if (id == null) api.createAccessList(req) else api.updateAccessList(id, req)
    }

    suspend fun deleteAccessList(id: Int) = performAction(UiText.Resource(R.string.msg_access_deleted)) {
        api.deleteAccessList(id)
    }

    // ---- Certificates ----

    suspend fun loadDnsProvidersIfNeeded(): List<DnsProvider> {
        val cached = _session.value.dnsProviders
        if (cached.isNotEmpty()) return cached
        return runCatching { api.getDnsProviders() }.getOrDefault(emptyList()).also { list ->
            _session.update { it.copy(dnsProviders = list) }
        }
    }

    suspend fun createLetsEncryptCertificate(req: CreateLetsEncryptCertificateRequest) = performAction(
        UiText.Resource(R.string.msg_cert_issued)
    ) {
        api.createLetsEncryptCertificate(req)
    }

    suspend fun testHttpReachability(domains: List<String>): Result<Map<String, String>> {
        return try {
            Result.success(api.testHttpReachability(domains))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validateCustomCertificate(
        certificatePem: String,
        certificateKeyPem: String,
        intermediatePem: String?
    ): Result<JsonObject> {
        return try {
            Result.success(api.validateCustomCertificate(certificatePem, certificateKeyPem, intermediatePem))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createAndUploadCustomCertificate(
        niceName: String,
        certificatePem: String,
        certificateKeyPem: String,
        intermediatePem: String?
    ) = performAction(UiText.Resource(R.string.msg_cert_uploaded)) {
        api.validateCustomCertificate(certificatePem, certificateKeyPem, intermediatePem)
        val created = api.createCustomCertificate(niceName)
        try {
            api.uploadCustomCertificate(created.id, certificatePem, certificateKeyPem, intermediatePem)
        } catch (e: Exception) {
            runCatching { api.deleteCertificate(created.id) }
            throw e
        }
        created
    }

    suspend fun renewCertificate(id: Int) = performAction(UiText.Resource(R.string.msg_cert_renewed)) {
        api.renewCertificate(id)
    }

    suspend fun deleteCertificate(id: Int) = performAction(UiText.Resource(R.string.msg_cert_deleted)) {
        api.deleteCertificate(id)
    }

    suspend fun downloadCertificateZip(id: Int): Result<ByteArray> {
        return try {
            Result.success(api.downloadCertificateZip(id))
        } catch (e: Exception) {
            _session.update { it.copy(error = UiText.Dynamic(e.message ?: "Download failed")) }
            Result.failure(e)
        }
    }

    // ---- Users & Account ----

    suspend fun createUser(req: CreateUserRequest) = performAction(UiText.Resource(R.string.msg_user_created)) {
        api.createUser(req)
    }

    suspend fun updateUser(userIdOrMe: String, req: UpdateUserRequest) = performAction(UiText.Resource(R.string.msg_user_updated)) {
        api.updateUser(userIdOrMe, req)
    }

    suspend fun updateUserPassword(userIdOrMe: String, req: UpdateUserAuthRequest) = performAction(UiText.Resource(R.string.msg_password_updated)) {
        api.updateUserPassword(userIdOrMe, req)
    }

    suspend fun updateUserPermissions(userId: Int, req: UpdateUserPermissionsRequest) = performAction(UiText.Resource(R.string.msg_permissions_updated)) {
        api.updateUserPermissions(userId, req)
    }

    suspend fun deleteUser(userId: Int) = performAction(UiText.Resource(R.string.msg_user_deleted)) {
        api.deleteUser(userId)
    }

    suspend fun signInAsUser(userId: Int) {
        val originalToken = _session.value.impersonatedFromToken ?: api.token
        val active = _session.value.activeProfile ?: return
        try {
            val res = api.loginAsUser(userId)
            api.configure(active.baseUrl, active.basePath, res.token, active.allowInsecureTls)
            val me = api.getMe()
            _session.update {
                it.copy(
                    currentUser = me,
                    impersonatedFromToken = originalToken,
                    actionMessage = UiText.Resource(R.string.msg_signed_in_as_fmt, listOf(me.name.ifBlank { me.email }))
                )
            }
            refreshAll()
        } catch (e: Exception) {
            _session.update { it.copy(error = UiText.Dynamic(e.message ?: "Failed to sign in as user")) }
        }
    }

    suspend fun restoreAdminSession() {
        val originalToken = _session.value.impersonatedFromToken ?: return
        val active = _session.value.activeProfile ?: return
        try {
            api.configure(active.baseUrl, active.basePath, originalToken, active.allowInsecureTls)
            val me = api.getMe()
            _session.update {
                it.copy(
                    currentUser = me,
                    impersonatedFromToken = null,
                    actionMessage = UiText.Resource(R.string.msg_returned_to_fmt, listOf(me.name.ifBlank { me.email }))
                )
            }
            refreshAll()
        } catch (e: Exception) {
            _session.update { it.copy(error = UiText.Dynamic(e.message ?: "Failed to return to admin account")) }
        }
    }

    // ---- 2FA Management ----

    suspend fun getTwoFactorStatus(userIdOrMe: String = "me"): Result<TwoFactorStatusResponse> =
        runCatching { api.getTwoFactorStatus(userIdOrMe) }

    suspend fun startTwoFactorSetup(userIdOrMe: String = "me"): Result<TwoFactorSetupResponse> =
        runCatching { api.startTwoFactorSetup(userIdOrMe) }

    suspend fun enableTwoFactor(userIdOrMe: String = "me", code: String): Result<TwoFactorEnableResponse> =
        runCatching { api.enableTwoFactor(userIdOrMe, code) }

    suspend fun disableTwoFactor(userIdOrMe: String = "me", code: String): Result<Boolean> =
        runCatching { api.disableTwoFactor(userIdOrMe, code) }

    suspend fun regenerateBackupCodes(userIdOrMe: String = "me", code: String): Result<TwoFactorEnableResponse> =
        runCatching { api.regenerateBackupCodes(userIdOrMe, code) }

    // ---- Logs ----

    suspend fun getLogSources(): Result<LogSources> = runCatching { api.getLogSources() }

    suspend fun getLogTail(
        type: String,
        hostType: String? = null,
        hostId: Int? = null,
        channel: String? = null,
        lines: Int = 200,
        level: String? = null,
        search: String? = null
    ): Result<LogTail> = runCatching {
        api.getLogTail(type, hostType, hostId, channel, lines, level, search)
    }

    // ---- Settings ----

    suspend fun updateSetting(id: String, req: UpdateSettingRequest) =
        performAction(UiText.Resource(R.string.msg_setting_saved)) {
            api.updateSetting(id, req)
        }
}
