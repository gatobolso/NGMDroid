package com.gatobolso.ngmdroid.data

import com.gatobolso.ngmdroid.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class NpmApiException(
    val httpCode: Int,
    override val message: String
) : Exception(message)

class NpmApiClient(
    var onUnauthorized: (() -> Unit)? = null
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val pemMediaType = "application/x-pem-file".toMediaType()

    private val standardClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val insecureClient: OkHttpClient by lazy {
        val trustAll = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
        )
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, trustAll, SecureRandom())
        }
        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAll[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val longTimeoutStandardClient: OkHttpClient by lazy {
        standardClient.newBuilder()
            .readTimeout(15, TimeUnit.MINUTES)
            .build()
    }

    private val longTimeoutInsecureClient: OkHttpClient by lazy {
        insecureClient.newBuilder()
            .readTimeout(15, TimeUnit.MINUTES)
            .build()
    }

    var baseUrl: String = ""
        private set
    var basePath: String = "/"
        private set
    var token: String = ""
        private set
    var allowInsecureTls: Boolean = false
        private set

    fun configure(
        baseUrl: String,
        basePath: String = "/",
        token: String = "",
        allowInsecureTls: Boolean = false
    ) {
        this.baseUrl = normalizeBaseUrl(baseUrl)
        this.basePath = normalizeBasePath(basePath)
        this.token = token
        this.allowInsecureTls = allowInsecureTls
    }

    fun clearSession() {
        token = ""
    }

    private fun client(longTimeout: Boolean = false): OkHttpClient = when {
        longTimeout && allowInsecureTls -> longTimeoutInsecureClient
        longTimeout -> longTimeoutStandardClient
        allowInsecureTls -> insecureClient
        else -> standardClient
    }

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    fun normalizeBasePath(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed == "/") return "/"
        val withLeading = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return withLeading.trimEnd('/')
    }

    private fun apiUrl(endpoint: String, queryParams: Map<String, String?> = emptyMap()): String {
        val cleanEndpoint = endpoint.trimStart('/')
        val prefix = if (basePath == "/") "" else basePath
        val rawUrl = if (cleanEndpoint.isEmpty()) {
            "$baseUrl$prefix/api"
        } else {
            "$baseUrl$prefix/api/$cleanEndpoint"
        }
        val parsed = rawUrl.toHttpUrlOrNull()
            ?: throw NpmApiException(0, "Invalid server URL: $rawUrl")
        val builder = parsed.newBuilder()
        queryParams.forEach { (k, v) ->
            if (!v.isNullOrBlank()) {
                builder.addQueryParameter(k, v)
            }
        }
        return builder.build().toString()
    }

    private suspend inline fun <reified T> requestJson(
        method: String,
        endpoint: String,
        queryParams: Map<String, String?> = emptyMap(),
        bodyJson: String? = null,
        includeAuth: Boolean = true,
        longTimeout: Boolean = false
    ): T = withContext(Dispatchers.IO) {
        val url = apiUrl(endpoint, queryParams)
        val reqBody: RequestBody? = when {
            bodyJson != null -> bodyJson.toRequestBody(jsonMediaType)
            method == "POST" || method == "PUT" -> "".toRequestBody(jsonMediaType)
            else -> null
        }

        val reqBuilder = Request.Builder().url(url).method(method, reqBody)
        if (includeAuth && token.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        val response = client(longTimeout).newCall(reqBuilder.build()).execute()
        response.use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                if (res.code == 401 && includeAuth && token.isNotBlank()) {
                    onUnauthorized?.invoke()
                }
                throw NpmApiException(res.code, extractErrorMessage(res.code, raw))
            }
            if (T::class == Unit::class) {
                @Suppress("UNCHECKED_CAST")
                return@withContext Unit as T
            }
            json.decodeFromString<T>(raw)
        }
    }

    private fun extractErrorMessage(code: Int, rawBody: String): String {
        if (rawBody.isNotBlank()) {
            runCatching {
                val env = json.decodeFromString<NpmErrorEnvelope>(rawBody)
                val msg = env.error?.message?.takeIf { it.isNotBlank() }
                    ?: env.error?.messageI18n?.takeIf { it.isNotBlank() }
                if (msg != null) return msg
            }
        }
        return "HTTP error $code"
    }

    // ---- Health / Version / Auth ----

    suspend fun getHealth(): HealthResponse =
        requestJson("GET", "", includeAuth = false)

    suspend fun checkVersion(): VersionCheckResponse =
        requestJson("GET", "version/check")

    suspend fun login(identity: String, secret: String): LoginOutcome = withContext(Dispatchers.IO) {
        val url = apiUrl("tokens")
        val payload = json.encodeToString(TokenRequest(identity = identity, secret = secret))
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        client().newCall(request).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw NpmApiException(res.code, extractErrorMessage(res.code, raw))
            }
            val obj = json.decodeFromString<JsonObject>(raw)
            val requires2fa = obj["requires_2fa"]?.jsonPrimitive?.booleanOrNull == true
            if (requires2fa) {
                val challenge = obj["challenge_token"]?.jsonPrimitive?.content.orEmpty()
                LoginOutcome.RequiresTwoFactor(challenge)
            } else {
                LoginOutcome.Authenticated(json.decodeFromString<TokenResponse>(raw))
            }
        }
    }

    suspend fun verify2FA(challengeToken: String, code: String): TokenResponse {
        val payload = json.encodeToString(TwoFactorVerifyRequest(challengeToken, code))
        return requestJson("POST", "tokens/2fa", bodyJson = payload, includeAuth = false)
    }

    suspend fun refreshToken(): TokenResponse =
        requestJson("GET", "tokens")

    // ---- Dashboard / Reports ----

    suspend fun getHostReport(): HostReport =
        requestJson("GET", "reports/hosts")

    // ---- Proxy Hosts ----

    suspend fun getProxyHosts(query: String? = null): List<ProxyHost> =
        requestJson(
            "GET",
            "nginx/proxy-hosts",
            queryParams = mapOf(
                "expand" to "owner,access_list,certificate",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun getProxyHost(id: Int): ProxyHost =
        requestJson(
            "GET",
            "nginx/proxy-hosts/$id",
            queryParams = mapOf("expand" to "owner,access_list,certificate")
        )

    suspend fun createProxyHost(req: SaveProxyHostRequest): ProxyHost =
        requestJson(
            "POST",
            "nginx/proxy-hosts",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun updateProxyHost(id: Int, req: SaveProxyHostRequest): ProxyHost =
        requestJson(
            "PUT",
            "nginx/proxy-hosts/$id",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun deleteProxyHost(id: Int): Boolean =
        requestJson("DELETE", "nginx/proxy-hosts/$id")

    suspend fun setProxyHostEnabled(id: Int, enabled: Boolean): Boolean =
        requestJson("POST", "nginx/proxy-hosts/$id/${if (enabled) "enable" else "disable"}")

    // ---- Redirection Hosts ----

    suspend fun getRedirectionHosts(query: String? = null): List<RedirectionHost> =
        requestJson(
            "GET",
            "nginx/redirection-hosts",
            queryParams = mapOf(
                "expand" to "owner,certificate",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun createRedirectionHost(req: SaveRedirectionHostRequest): RedirectionHost =
        requestJson(
            "POST",
            "nginx/redirection-hosts",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun updateRedirectionHost(id: Int, req: SaveRedirectionHostRequest): RedirectionHost =
        requestJson(
            "PUT",
            "nginx/redirection-hosts/$id",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun deleteRedirectionHost(id: Int): Boolean =
        requestJson("DELETE", "nginx/redirection-hosts/$id")

    suspend fun setRedirectionHostEnabled(id: Int, enabled: Boolean): Boolean =
        requestJson("POST", "nginx/redirection-hosts/$id/${if (enabled) "enable" else "disable"}")

    // ---- Dead (404) Hosts ----

    suspend fun getDeadHosts(query: String? = null): List<DeadHost> =
        requestJson(
            "GET",
            "nginx/dead-hosts",
            queryParams = mapOf(
                "expand" to "owner,certificate",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun createDeadHost(req: SaveDeadHostRequest): DeadHost =
        requestJson(
            "POST",
            "nginx/dead-hosts",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun updateDeadHost(id: Int, req: SaveDeadHostRequest): DeadHost =
        requestJson(
            "PUT",
            "nginx/dead-hosts/$id",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun deleteDeadHost(id: Int): Boolean =
        requestJson("DELETE", "nginx/dead-hosts/$id")

    suspend fun setDeadHostEnabled(id: Int, enabled: Boolean): Boolean =
        requestJson("POST", "nginx/dead-hosts/$id/${if (enabled) "enable" else "disable"}")

    // ---- Streams ----

    suspend fun getStreams(query: String? = null): List<Stream> =
        requestJson(
            "GET",
            "nginx/streams",
            queryParams = mapOf(
                "expand" to "owner,certificate",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun createStream(req: SaveStreamRequest): Stream =
        requestJson(
            "POST",
            "nginx/streams",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun updateStream(id: Int, req: SaveStreamRequest): Stream =
        requestJson(
            "PUT",
            "nginx/streams/$id",
            bodyJson = json.encodeToString(req),
            longTimeout = req.certificateId is CertificateRef.New
        )

    suspend fun deleteStream(id: Int): Boolean =
        requestJson("DELETE", "nginx/streams/$id")

    suspend fun setStreamEnabled(id: Int, enabled: Boolean): Boolean =
        requestJson("POST", "nginx/streams/$id/${if (enabled) "enable" else "disable"}")

    // ---- Access Lists ----

    suspend fun getAccessLists(query: String? = null): List<AccessList> =
        requestJson(
            "GET",
            "nginx/access-lists",
            queryParams = mapOf(
                "expand" to "owner,items,clients",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun createAccessList(req: SaveAccessListRequest): AccessList =
        requestJson("POST", "nginx/access-lists", bodyJson = json.encodeToString(req))

    suspend fun updateAccessList(id: Int, req: SaveAccessListRequest): AccessList =
        requestJson("PUT", "nginx/access-lists/$id", bodyJson = json.encodeToString(req))

    suspend fun deleteAccessList(id: Int): Boolean =
        requestJson("DELETE", "nginx/access-lists/$id")

    // ---- Certificates ----

    suspend fun getCertificates(query: String? = null): List<Certificate> =
        requestJson(
            "GET",
            "nginx/certificates",
            queryParams = mapOf(
                "expand" to "owner,proxy_hosts,redirection_hosts,dead_hosts,streams",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun getDnsProviders(): List<DnsProvider> =
        requestJson("GET", "nginx/certificates/dns-providers")

    suspend fun testHttpReachability(domains: List<String>): Map<String, String> =
        requestJson(
            "POST",
            "nginx/certificates/test-http",
            bodyJson = json.encodeToString(TestHttpRequest(domains)),
            longTimeout = true
        )

    suspend fun createLetsEncryptCertificate(req: CreateLetsEncryptCertificateRequest): Certificate =
        requestJson(
            "POST",
            "nginx/certificates",
            bodyJson = json.encodeToString(req),
            longTimeout = true
        )

    suspend fun createCustomCertificate(niceName: String): Certificate =
        requestJson(
            "POST",
            "nginx/certificates",
            bodyJson = json.encodeToString(CreateCustomCertificateRequest(niceName = niceName))
        )

    suspend fun validateCustomCertificate(
        certificatePem: String,
        certificateKeyPem: String,
        intermediatePem: String?
    ): JsonObject = withContext(Dispatchers.IO) {
        val body = buildCertificateMultipart(certificatePem, certificateKeyPem, intermediatePem)
        val request = Request.Builder()
            .url(apiUrl("nginx/certificates/validate"))
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()
        client().newCall(request).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw NpmApiException(res.code, extractErrorMessage(res.code, raw))
            }
            json.decodeFromString<JsonObject>(raw)
        }
    }

    suspend fun uploadCustomCertificate(
        certificateId: Int,
        certificatePem: String,
        certificateKeyPem: String,
        intermediatePem: String?
    ): JsonObject = withContext(Dispatchers.IO) {
        val body = buildCertificateMultipart(certificatePem, certificateKeyPem, intermediatePem)
        val request = Request.Builder()
            .url(apiUrl("nginx/certificates/$certificateId/upload"))
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()
        client().newCall(request).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw NpmApiException(res.code, extractErrorMessage(res.code, raw))
            }
            json.decodeFromString<JsonObject>(raw)
        }
    }

    private fun buildCertificateMultipart(
        certificatePem: String,
        certificateKeyPem: String,
        intermediatePem: String?
    ): MultipartBody {
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
        if (certificatePem.isNotBlank()) {
            builder.addFormDataPart(
                "certificate",
                "certificate.pem",
                certificatePem.toRequestBody(pemMediaType)
            )
        }
        if (certificateKeyPem.isNotBlank()) {
            builder.addFormDataPart(
                "certificate_key",
                "certificate_key.pem",
                certificateKeyPem.toRequestBody(pemMediaType)
            )
        }
        if (!intermediatePem.isNullOrBlank()) {
            builder.addFormDataPart(
                "intermediate_certificate",
                "intermediate.pem",
                intermediatePem.toRequestBody(pemMediaType)
            )
        }
        return builder.build()
    }

    suspend fun renewCertificate(id: Int): Certificate =
        requestJson("POST", "nginx/certificates/$id/renew", longTimeout = true)

    suspend fun deleteCertificate(id: Int): Boolean =
        requestJson("DELETE", "nginx/certificates/$id")

    suspend fun downloadCertificateZip(id: Int): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl("nginx/certificates/$id/download"))
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client().newCall(request).execute().use { res ->
            if (!res.isSuccessful) {
                val err = res.body?.string().orEmpty()
                throw NpmApiException(res.code, extractErrorMessage(res.code, err))
            }
            res.body?.bytes() ?: ByteArray(0)
        }
    }

    // ---- Users & 2FA ----

    suspend fun getMe(): User =
        requestJson("GET", "users/me", queryParams = mapOf("expand" to "permissions"))

    suspend fun getUsers(query: String? = null): List<User> =
        requestJson(
            "GET",
            "users",
            queryParams = mapOf(
                "expand" to "permissions",
                "query" to query?.takeIf { it.isNotBlank() }
            )
        )

    suspend fun createUser(req: CreateUserRequest, includeAuth: Boolean = true): User =
        requestJson("POST", "users", bodyJson = json.encodeToString(req), includeAuth = includeAuth)

    suspend fun updateUser(userIdOrMe: String, req: UpdateUserRequest): User =
        requestJson("PUT", "users/$userIdOrMe", bodyJson = json.encodeToString(req))

    suspend fun updateUserPassword(userIdOrMe: String, req: UpdateUserAuthRequest): Boolean =
        requestJson("PUT", "users/$userIdOrMe/auth", bodyJson = json.encodeToString(req))

    suspend fun updateUserPermissions(userId: Int, req: UpdateUserPermissionsRequest): Boolean =
        requestJson("PUT", "users/$userId/permissions", bodyJson = json.encodeToString(req))

    suspend fun deleteUser(userId: Int): Boolean =
        requestJson("DELETE", "users/$userId")

    suspend fun loginAsUser(userId: Int): LoginAsTokenResponse =
        requestJson("POST", "users/$userId/login")

    suspend fun getTwoFactorStatus(userIdOrMe: String = "me"): TwoFactorStatusResponse =
        requestJson("GET", "users/$userIdOrMe/2fa")

    suspend fun startTwoFactorSetup(userIdOrMe: String = "me"): TwoFactorSetupResponse =
        requestJson("POST", "users/$userIdOrMe/2fa")

    suspend fun enableTwoFactor(userIdOrMe: String = "me", code: String): TwoFactorEnableResponse =
        requestJson(
            "POST",
            "users/$userIdOrMe/2fa/enable",
            bodyJson = json.encodeToString(mapOf("code" to code))
        )

    suspend fun disableTwoFactor(userIdOrMe: String = "me", code: String): Boolean =
        requestJson(
            "DELETE",
            "users/$userIdOrMe/2fa",
            queryParams = mapOf("code" to code)
        )

    suspend fun regenerateBackupCodes(userIdOrMe: String = "me", code: String): TwoFactorEnableResponse =
        requestJson(
            "POST",
            "users/$userIdOrMe/2fa/backup-codes",
            bodyJson = json.encodeToString(mapOf("code" to code))
        )

    // ---- Audit Logs ----

    suspend fun getAuditLogs(): List<AuditLog> =
        requestJson("GET", "audit-log", queryParams = mapOf("expand" to "user"))

    // ---- Log Viewer ----

    suspend fun getLogSources(): LogSources =
        requestJson("GET", "logs/sources")

    suspend fun getLogTail(
        type: String,
        hostType: String? = null,
        hostId: Int? = null,
        channel: String? = null,
        lines: Int = 200,
        level: String? = null,
        search: String? = null
    ): LogTail = requestJson(
        "GET",
        "logs/tail",
        queryParams = mapOf(
            "type" to type,
            "host_type" to hostType,
            "host_id" to hostId?.toString(),
            "channel" to channel,
            "lines" to lines.toString(),
            "level" to level?.takeIf { it.isNotBlank() },
            "search" to search?.takeIf { it.isNotBlank() }
        )
    )

    // ---- Settings ----

    suspend fun getSettings(): List<Setting> =
        requestJson("GET", "settings")

    suspend fun getSetting(id: String): Setting =
        requestJson("GET", "settings/$id")

    suspend fun updateSetting(id: String, req: UpdateSettingRequest): Setting =
        requestJson("PUT", "settings/$id", bodyJson = json.encodeToString(req))
}
