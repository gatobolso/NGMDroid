package com.gatobolso.ngmdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.ui.components.StatusPill
import com.gatobolso.ngmdroid.ui.theme.NpmAccessCyan
import com.gatobolso.ngmdroid.ui.theme.NpmCertPurple
import com.gatobolso.ngmdroid.ui.theme.NpmDeadRed
import com.gatobolso.ngmdroid.ui.theme.NpmProxyGreen
import com.gatobolso.ngmdroid.ui.theme.NpmRedirectOrange
import com.gatobolso.ngmdroid.ui.theme.NpmStreamBlue
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.util.NpmUtils

enum class HostTab {
    PROXY, REDIRECTION, STREAMS, DEAD
}

@Composable
fun DashboardScreen(
    session: AppSessionState,
    onOpenHostTab: (HostTab) -> Unit,
    onOpenAccessLists: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val user = session.currentUser
    val report = session.hostReport

    val expiringSoonCount = session.certificates.count { cert ->
        val days = NpmUtils.daysUntilExpiry(cert.expiresOn)
        days != null && days in 0..30
    }
    val expiredCount = session.certificates.count { cert ->
        val days = NpmUtils.daysUntilExpiry(cert.expiresOn)
        days != null && days < 0
    }
    val offlineProxyCount = session.proxyHosts.count { it.enabled && it.meta.nginxOnline == false }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (session.versionCheck?.updateAvailable == true) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = StatusWarning.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            NpmUtils.openUrl(
                                context,
                                "https://github.com/NginxProxyManager/nginx-proxy-manager/releases"
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = StatusWarning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.dashboard_update_available_fmt,
                                    session.versionCheck.latest.orEmpty()
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.dashboard_update_current_fmt,
                                    session.versionCheck.current.orEmpty()
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 4 Host cards (matching the web dashboard)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardHostCard(
                        count = report.proxy,
                        label = stringResource(R.string.dashboard_proxy_hosts),
                        icon = Icons.Outlined.Bolt,
                        color = NpmProxyGreen,
                        enabled = user?.canView("proxy_hosts") == true,
                        onClick = { onOpenHostTab(HostTab.PROXY) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardHostCard(
                        count = report.redirection,
                        label = stringResource(R.string.dashboard_redirection_hosts),
                        icon = Icons.AutoMirrored.Outlined.AltRoute,
                        color = NpmRedirectOrange,
                        enabled = user?.canView("redirection_hosts") == true,
                        onClick = { onOpenHostTab(HostTab.REDIRECTION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardHostCard(
                        count = report.stream,
                        label = stringResource(R.string.dashboard_streams),
                        icon = Icons.Outlined.Router,
                        color = NpmStreamBlue,
                        enabled = user?.canView("streams") == true,
                        onClick = { onOpenHostTab(HostTab.STREAMS) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardHostCard(
                        count = report.dead,
                        label = stringResource(R.string.dashboard_dead_hosts),
                        icon = Icons.Outlined.VisibilityOff,
                        color = NpmDeadRed,
                        enabled = user?.canView("dead_hosts") == true,
                        onClick = { onOpenHostTab(HostTab.DEAD) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Alerts / Health Summary
        if (offlineProxyCount > 0 || expiringSoonCount > 0 || expiredCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_attention),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (offlineProxyCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHostTab(HostTab.PROXY) }
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_offline_proxies_fmt, offlineProxyCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusError
                                )
                            }
                        }
                        if (expiredCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenCertificates)
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_expired_certs_fmt, expiredCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusError
                                )
                            }
                        }
                        if (expiringSoonCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenCertificates)
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_expiring_certs_fmt, expiringSoonCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning
                                )
                            }
                        }
                    }
                }
            }
        }

        // Security & Resources Overview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (user?.canView("access_lists") == true) {
                    DashboardQuickTile(
                        title = stringResource(R.string.dashboard_access_lists),
                        value = "${session.accessLists.size}",
                        icon = Icons.Outlined.Lock,
                        color = NpmAccessCyan,
                        onClick = onOpenAccessLists,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (user?.canView("certificates") == true) {
                    DashboardQuickTile(
                        title = stringResource(R.string.dashboard_ssl_certificates),
                        value = "${session.certificates.size}",
                        icon = Icons.Outlined.Shield,
                        color = NpmCertPurple,
                        onClick = onOpenCertificates,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Administration shortcuts (admin only)
        if (user?.isAdmin == true) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_administration),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(text = stringResource(R.string.dashboard_admin_badge), color = StatusSuccess)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenUsers,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dashboard_users_fmt, session.users.size), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAuditLogs,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dashboard_audit_fmt, session.auditLogs.size), maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenLogs,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dashboard_logs), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dashboard_settings), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHostCard(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DashboardQuickTile(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = color.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
