package com.gatobolso.ngmdroid.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

object FlexibleBooleanSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleBoolean", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean {
        val jsonDecoder = decoder as? JsonDecoder
        if (jsonDecoder != null) {
            val element = jsonDecoder.decodeJsonElement()
            if (element is JsonPrimitive) {
                element.booleanOrNull?.let { return it }
                element.intOrNull?.let { return it != 0 }
                val raw = element.content.lowercase()
                if (raw == "true" || raw == "1") return true
                if (raw == "false" || raw == "0") return false
            }
            return false
        }
        return decoder.decodeBoolean()
    }

    override fun serialize(encoder: Encoder, value: Boolean) {
        encoder.encodeBoolean(value)
    }
}

typealias FlexBool = @Serializable(with = FlexibleBooleanSerializer::class) Boolean

/**
 * Certificate ID can be an integer (0 for none, >0 for existing cert) or "new" when requesting
 * a new Let's Encrypt certificate inline from a host editor.
 */
@Serializable(with = CertificateRef.Serializer::class)
sealed class CertificateRef {
    data class Id(val id: Int) : CertificateRef()
    data object New : CertificateRef()

    object Serializer : KSerializer<CertificateRef> {
        override val descriptor: SerialDescriptor =
            PrimitiveSerialDescriptor("CertificateRef", PrimitiveKind.STRING)

        override fun deserialize(decoder: Decoder): CertificateRef {
            val jsonDecoder = decoder as? JsonDecoder
            if (jsonDecoder != null) {
                val el = jsonDecoder.decodeJsonElement()
                if (el is JsonPrimitive) {
                    if (el.content == "new") return New
                    return Id(el.intOrNull ?: 0)
                }
            }
            return Id(0)
        }

        override fun serialize(encoder: Encoder, value: CertificateRef) {
            val jsonEncoder = encoder as? JsonEncoder
            when (value) {
                is Id -> jsonEncoder?.encodeJsonElement(JsonPrimitive(value.id))
                    ?: encoder.encodeInt(value.id)
                is New -> jsonEncoder?.encodeJsonElement(JsonPrimitive("new"))
                    ?: encoder.encodeString("new")
            }
        }
    }
}

@Serializable
data class ServerProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val basePath: String = "/",
    val savedIdentity: String = "",
    val token: String = "",
    val tokenExpires: String = "",
    val allowInsecureTls: Boolean = false
)

@Serializable
data class AppVersion(
    val major: Int = 0,
    val minor: Int = 0,
    val revision: Int = 0
) {
    override fun toString(): String = "$major.$minor.$revision"
}

@Serializable
data class HealthResponse(
    val status: String = "",
    val version: AppVersion = AppVersion(),
    @SerialName("setup")
    val setup: FlexBool = true
)

@Serializable
data class VersionCheckResponse(
    val current: String? = null,
    val latest: String? = null,
    @SerialName("update_available")
    val updateAvailable: FlexBool = false
)

@Serializable
data class TokenRequest(
    val identity: String,
    val secret: String,
    val scope: String = "user"
)

@Serializable
data class TwoFactorVerifyRequest(
    @SerialName("challenge_token")
    val challengeToken: String,
    val code: String
)

@Serializable
data class TokenResponse(
    val token: String = "",
    val expires: String = ""
)

sealed class LoginOutcome {
    data class Authenticated(val token: TokenResponse) : LoginOutcome()
    data class RequiresTwoFactor(val challengeToken: String) : LoginOutcome()
}

@Serializable
data class LoginAsTokenResponse(
    val token: String = "",
    val expires: String = "",
    val user: User? = null
)

@Serializable
data class TwoFactorStatusResponse(
    val enabled: FlexBool = false,
    @SerialName("backup_codes_remaining")
    val backupCodesRemaining: Int = 0
)

@Serializable
data class TwoFactorSetupResponse(
    val secret: String = "",
    @SerialName("otpauth_url")
    val otpauthUrl: String = ""
)

@Serializable
data class TwoFactorEnableResponse(
    @SerialName("backup_codes")
    val backupCodes: List<String> = emptyList()
)

@Serializable
data class HostReport(
    val proxy: Int = 0,
    val redirection: Int = 0,
    val stream: Int = 0,
    val dead: Int = 0
)

@Serializable
data class UserPermissionMeta(
    @SerialName("proxy_host_ids")
    val proxyHostIds: List<Int> = emptyList()
)

@Serializable
data class UserPermissions(
    val id: Int? = null,
    @SerialName("created_on")
    val createdOn: String? = null,
    @SerialName("modified_on")
    val modifiedOn: String? = null,
    @SerialName("user_id")
    val userId: Int? = null,
    val visibility: String = "user",
    @SerialName("proxy_hosts")
    val proxyHosts: String = "hidden",
    @SerialName("redirection_hosts")
    val redirectionHosts: String = "hidden",
    @SerialName("dead_hosts")
    val deadHosts: String = "hidden",
    val streams: String = "hidden",
    @SerialName("access_lists")
    val accessLists: String = "hidden",
    val certificates: String = "hidden",
    val meta: UserPermissionMeta? = null
)

@Serializable
data class User(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("is_disabled")
    val isDisabled: FlexBool = false,
    val email: String = "",
    val name: String = "",
    val nickname: String = "",
    val avatar: String = "",
    val roles: List<String> = emptyList(),
    val permissions: UserPermissions? = null
) {
    val isAdmin: Boolean
        get() = roles.any { it.equals("admin", ignoreCase = true) }

    fun permissionLevel(section: String): String {
        if (isAdmin) return "manage"
        val p = permissions ?: return "hidden"
        return when (section) {
            "proxy_hosts" -> p.proxyHosts
            "redirection_hosts" -> p.redirectionHosts
            "dead_hosts" -> p.deadHosts
            "streams" -> p.streams
            "access_lists" -> p.accessLists
            "certificates" -> p.certificates
            else -> "hidden"
        }
    }

    fun canView(section: String): Boolean {
        val level = permissionLevel(section)
        return level == "view" || level == "manage"
    }

    fun canManage(section: String): Boolean = permissionLevel(section) == "manage"
}

@Serializable
data class UserAuthPayload(
    val type: String = "password",
    val secret: String
)

@Serializable
data class CreateUserRequest(
    val name: String,
    val nickname: String,
    val email: String,
    val roles: List<String> = emptyList(),
    @SerialName("is_disabled")
    val isDisabled: Boolean = false,
    val auth: UserAuthPayload? = null
)

@Serializable
data class UpdateUserRequest(
    val name: String? = null,
    val nickname: String? = null,
    val email: String? = null,
    val roles: List<String>? = null,
    @SerialName("is_disabled")
    val isDisabled: Boolean? = null
)

@Serializable
data class UpdateUserAuthRequest(
    val type: String = "password",
    val current: String? = null,
    val secret: String
)

@Serializable
data class UpdateUserPermissionsRequest(
    val visibility: String,
    @SerialName("proxy_hosts")
    val proxyHosts: String,
    @SerialName("redirection_hosts")
    val redirectionHosts: String,
    @SerialName("dead_hosts")
    val deadHosts: String,
    val streams: String,
    @SerialName("access_lists")
    val accessLists: String,
    val certificates: String,
    val meta: UserPermissionMeta? = null
)

@Serializable
data class HostMeta(
    @SerialName("nginx_online")
    val nginxOnline: FlexBool? = null,
    @SerialName("nginx_err")
    val nginxErr: String? = null,
    @SerialName("letsencrypt_agree")
    val letsencryptAgree: FlexBool? = null,
    @SerialName("letsencrypt_email")
    val letsencryptEmail: String? = null,
    @SerialName("dns_challenge")
    val dnsChallenge: FlexBool? = null,
    @SerialName("dns_provider")
    val dnsProvider: String? = null,
    @SerialName("dns_provider_credentials")
    val dnsProviderCredentials: String? = null,
    @SerialName("propagation_seconds")
    val propagationSeconds: Int? = null,
    @SerialName("key_type")
    val keyType: String? = null
)

@Serializable
data class ProxyLocation(
    val path: String = "",
    @SerialName("advanced_config")
    val advancedConfig: String = "",
    @SerialName("forward_scheme")
    val forwardScheme: String = "http",
    @SerialName("forward_host")
    val forwardHost: String = "",
    @SerialName("forward_port")
    val forwardPort: Int = 80,
    @SerialName("access_list_id")
    val accessListId: Int = 0,
    @SerialName("access_list")
    val accessList: AccessList? = null
)

@Serializable
data class ProxyLocationRequest(
    val path: String,
    @SerialName("advanced_config")
    val advancedConfig: String = "",
    @SerialName("forward_scheme")
    val forwardScheme: String,
    @SerialName("forward_host")
    val forwardHost: String,
    @SerialName("forward_port")
    val forwardPort: Int,
    @SerialName("access_list_id")
    val accessListId: Int = 0
)

@Serializable
data class ProxyHost(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    @SerialName("domain_names")
    val domainNames: List<String> = emptyList(),
    @SerialName("forward_scheme")
    val forwardScheme: String = "http",
    @SerialName("forward_host")
    val forwardHost: String = "",
    @SerialName("forward_port")
    val forwardPort: Int = 80,
    @SerialName("access_list_id")
    val accessListId: Int = 0,
    @SerialName("certificate_id")
    val certificateId: Int = 0,
    @SerialName("ssl_forced")
    val sslForced: FlexBool = false,
    @SerialName("caching_enabled")
    val cachingEnabled: FlexBool = false,
    @SerialName("block_exploits")
    val blockExploits: FlexBool = false,
    @SerialName("advanced_config")
    val advancedConfig: String = "",
    val meta: HostMeta = HostMeta(),
    @SerialName("allow_websocket_upgrade")
    val allowWebsocketUpgrade: FlexBool = false,
    @SerialName("http2_support")
    val http2Support: FlexBool = false,
    val enabled: FlexBool = true,
    val locations: List<ProxyLocation> = emptyList(),
    @SerialName("hsts_enabled")
    val hstsEnabled: FlexBool = false,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: FlexBool = false,
    @SerialName("trust_forwarded_proto")
    val trustForwardedProto: FlexBool = false,
    val owner: User? = null,
    @SerialName("access_list")
    val accessList: AccessList? = null,
    val certificate: Certificate? = null
)

@Serializable
data class SaveProxyHostRequest(
    @SerialName("domain_names")
    val domainNames: List<String>,
    @SerialName("forward_scheme")
    val forwardScheme: String,
    @SerialName("forward_host")
    val forwardHost: String,
    @SerialName("forward_port")
    val forwardPort: Int,
    @SerialName("access_list_id")
    val accessListId: Int,
    @SerialName("certificate_id")
    val certificateId: CertificateRef,
    @SerialName("ssl_forced")
    val sslForced: Boolean,
    @SerialName("caching_enabled")
    val cachingEnabled: Boolean,
    @SerialName("block_exploits")
    val blockExploits: Boolean,
    @SerialName("allow_websocket_upgrade")
    val allowWebsocketUpgrade: Boolean,
    @SerialName("http2_support")
    val http2Support: Boolean,
    @SerialName("hsts_enabled")
    val hstsEnabled: Boolean,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: Boolean,
    @SerialName("trust_forwarded_proto")
    val trustForwardedProto: Boolean,
    @SerialName("advanced_config")
    val advancedConfig: String,
    val locations: List<ProxyLocationRequest> = emptyList(),
    val meta: HostMeta? = null
)

@Serializable
data class RedirectionHost(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    @SerialName("domain_names")
    val domainNames: List<String> = emptyList(),
    @SerialName("forward_domain_name")
    val forwardDomainName: String = "",
    @SerialName("preserve_path")
    val preservePath: FlexBool = false,
    @SerialName("certificate_id")
    val certificateId: Int = 0,
    @SerialName("ssl_forced")
    val sslForced: FlexBool = false,
    @SerialName("block_exploits")
    val blockExploits: FlexBool = false,
    @SerialName("advanced_config")
    val advancedConfig: String = "",
    val meta: HostMeta = HostMeta(),
    @SerialName("http2_support")
    val http2Support: FlexBool = false,
    @SerialName("forward_scheme")
    val forwardScheme: String = "auto",
    @SerialName("forward_http_code")
    val forwardHttpCode: Int = 301,
    val enabled: FlexBool = true,
    @SerialName("hsts_enabled")
    val hstsEnabled: FlexBool = false,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: FlexBool = false,
    val owner: User? = null,
    val certificate: Certificate? = null
)

@Serializable
data class SaveRedirectionHostRequest(
    @SerialName("domain_names")
    val domainNames: List<String>,
    @SerialName("forward_scheme")
    val forwardScheme: String,
    @SerialName("forward_http_code")
    val forwardHttpCode: Int,
    @SerialName("forward_domain_name")
    val forwardDomainName: String,
    @SerialName("preserve_path")
    val preservePath: Boolean,
    @SerialName("certificate_id")
    val certificateId: CertificateRef,
    @SerialName("ssl_forced")
    val sslForced: Boolean,
    @SerialName("block_exploits")
    val blockExploits: Boolean,
    @SerialName("http2_support")
    val http2Support: Boolean,
    @SerialName("hsts_enabled")
    val hstsEnabled: Boolean,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: Boolean,
    @SerialName("advanced_config")
    val advancedConfig: String,
    val meta: HostMeta? = null
)

@Serializable
data class DeadHost(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    @SerialName("domain_names")
    val domainNames: List<String> = emptyList(),
    @SerialName("certificate_id")
    val certificateId: Int = 0,
    @SerialName("ssl_forced")
    val sslForced: FlexBool = false,
    @SerialName("advanced_config")
    val advancedConfig: String = "",
    val meta: HostMeta = HostMeta(),
    @SerialName("http2_support")
    val http2Support: FlexBool = false,
    val enabled: FlexBool = true,
    @SerialName("hsts_enabled")
    val hstsEnabled: FlexBool = false,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: FlexBool = false,
    val owner: User? = null,
    val certificate: Certificate? = null
)

@Serializable
data class SaveDeadHostRequest(
    @SerialName("domain_names")
    val domainNames: List<String>,
    @SerialName("certificate_id")
    val certificateId: CertificateRef,
    @SerialName("ssl_forced")
    val sslForced: Boolean,
    @SerialName("http2_support")
    val http2Support: Boolean,
    @SerialName("hsts_enabled")
    val hstsEnabled: Boolean,
    @SerialName("hsts_subdomains")
    val hstsSubdomains: Boolean,
    @SerialName("advanced_config")
    val advancedConfig: String,
    val meta: HostMeta? = null
)

@Serializable
data class Stream(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    @SerialName("incoming_port")
    val incomingPort: Int = 0,
    @SerialName("forwarding_host")
    val forwardingHost: String = "",
    @SerialName("forwarding_port")
    val forwardingPort: Int = 0,
    @SerialName("tcp_forwarding")
    val tcpForwarding: FlexBool = true,
    @SerialName("udp_forwarding")
    val udpForwarding: FlexBool = false,
    val meta: HostMeta = HostMeta(),
    val enabled: FlexBool = true,
    @SerialName("certificate_id")
    val certificateId: Int = 0,
    val owner: User? = null,
    val certificate: Certificate? = null
)

@Serializable
data class SaveStreamRequest(
    @SerialName("incoming_port")
    val incomingPort: Int,
    @SerialName("forwarding_host")
    val forwardingHost: String,
    @SerialName("forwarding_port")
    val forwardingPort: Int,
    @SerialName("tcp_forwarding")
    val tcpForwarding: Boolean,
    @SerialName("udp_forwarding")
    val udpForwarding: Boolean,
    @SerialName("certificate_id")
    val certificateId: CertificateRef,
    @SerialName("domain_names")
    val domainNames: List<String>? = null,
    val meta: HostMeta? = null
)

@Serializable
data class AccessListItem(
    val id: Int? = null,
    @SerialName("created_on")
    val createdOn: String? = null,
    @SerialName("modified_on")
    val modifiedOn: String? = null,
    @SerialName("access_list_id")
    val accessListId: Int? = null,
    val username: String = "",
    val password: String = "",
    val hint: String? = null
)

@Serializable
data class AccessListClient(
    val id: Int? = null,
    @SerialName("created_on")
    val createdOn: String? = null,
    @SerialName("modified_on")
    val modifiedOn: String? = null,
    @SerialName("access_list_id")
    val accessListId: Int? = null,
    val address: String = "",
    val directive: String = "allow"
)

@Serializable
data class AccessList(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    val name: String = "",
    @SerialName("satisfy_any")
    val satisfyAny: FlexBool = false,
    @SerialName("pass_auth")
    val passAuth: FlexBool = false,
    @SerialName("proxy_host_count")
    val proxyHostCount: Int = 0,
    val owner: User? = null,
    val items: List<AccessListItem> = emptyList(),
    val clients: List<AccessListClient> = emptyList()
)

@Serializable
data class SaveAccessListItem(
    val username: String,
    val password: String
)

@Serializable
data class SaveAccessListClient(
    val address: String,
    val directive: String
)

@Serializable
data class SaveAccessListRequest(
    val name: String,
    @SerialName("satisfy_any")
    val satisfyAny: Boolean,
    @SerialName("pass_auth")
    val passAuth: Boolean,
    val items: List<SaveAccessListItem>,
    val clients: List<SaveAccessListClient>
)

@Serializable
data class CertificateMeta(
    @SerialName("dns_challenge")
    val dnsChallenge: FlexBool? = null,
    @SerialName("dns_provider")
    val dnsProvider: String? = null,
    @SerialName("propagation_seconds")
    val propagationSeconds: Int? = null,
    @SerialName("key_type")
    val keyType: String? = null,
    @SerialName("letsencrypt_email")
    val letsencryptEmail: String? = null,
    @SerialName("letsencrypt_agree")
    val letsencryptAgree: FlexBool? = null,
    val certificate: JsonElement? = null,
    @SerialName("certificate_key")
    val certificateKey: JsonElement? = null,
    @SerialName("intermediate_certificate")
    val intermediateCertificate: JsonElement? = null
)

@Serializable
data class Certificate(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("owner_user_id")
    val ownerUserId: Int = 0,
    val provider: String = "",
    @SerialName("nice_name")
    val niceName: String = "",
    @SerialName("domain_names")
    val domainNames: List<String> = emptyList(),
    @SerialName("expires_on")
    val expiresOn: String = "",
    val meta: CertificateMeta = CertificateMeta(),
    val owner: User? = null,
    @SerialName("proxy_hosts")
    val proxyHosts: List<ProxyHost> = emptyList(),
    @SerialName("redirection_hosts")
    val redirectionHosts: List<RedirectionHost> = emptyList(),
    @SerialName("dead_hosts")
    val deadHosts: List<DeadHost> = emptyList(),
    val streams: List<Stream> = emptyList()
) {
    val inUseCount: Int
        get() = proxyHosts.size + redirectionHosts.size + deadHosts.size + streams.size
}

@Serializable
data class CreateLetsEncryptCertificateRequest(
    val provider: String = "letsencrypt",
    @SerialName("domain_names")
    val domainNames: List<String>,
    val meta: HostMeta
)

@Serializable
data class CreateCustomCertificateRequest(
    val provider: String = "other",
    @SerialName("nice_name")
    val niceName: String
)

@Serializable
data class DnsProvider(
    val id: String = "",
    val name: String = "",
    val credentials: String = ""
)

@Serializable
data class TestHttpRequest(
    val domains: List<String>
)

@Serializable
data class CertificateDates(
    val from: Long = 0,
    val to: Long = 0
)

@Serializable
data class ValidatedCertInfo(
    val cn: String? = null,
    val issuer: String? = null,
    val dates: CertificateDates? = null
)

@Serializable
data class AuditLog(
    val id: Int = 0,
    @SerialName("created_on")
    val createdOn: String = "",
    @SerialName("modified_on")
    val modifiedOn: String = "",
    @SerialName("user_id")
    val userId: Int = 0,
    @SerialName("object_type")
    val objectType: String = "",
    @SerialName("object_id")
    val objectId: Int = 0,
    val action: String = "",
    val meta: JsonObject? = null,
    val user: User? = null
)

@Serializable
data class LogSourceLabel(
    val label: String = ""
)

@Serializable
data class LogHostOption(
    val id: Int = 0,
    val label: String = ""
)

@Serializable
data class LogSources(
    val system: LogSourceLabel = LogSourceLabel("System"),
    val letsencrypt: LogSourceLabel = LogSourceLabel("Let's Encrypt"),
    val hosts: Map<String, List<LogHostOption>> = emptyMap()
)

@Serializable
data class LogTail(
    val lines: List<String> = emptyList(),
    val size: Long = 0,
    val truncated: FlexBool = false,
    val exists: FlexBool = true
)

@Serializable
data class SettingMeta(
    val redirect: String? = null,
    val html: String? = null
)

@Serializable
data class Setting(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val value: String = "",
    val meta: SettingMeta = SettingMeta()
)

@Serializable
data class UpdateSettingRequest(
    val value: String,
    val meta: SettingMeta
)

@Serializable
data class NpmErrorDetail(
    val code: Int? = null,
    val message: String? = null,
    @SerialName("message_i18n")
    val messageI18n: String? = null
)

@Serializable
data class NpmErrorEnvelope(
    val error: NpmErrorDetail? = null
)
