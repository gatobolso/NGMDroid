package com.gatobolso.ngmdroid.ui.screens

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.AccessList
import com.gatobolso.ngmdroid.model.Certificate
import com.gatobolso.ngmdroid.model.DeadHost
import com.gatobolso.ngmdroid.model.DnsProvider
import com.gatobolso.ngmdroid.model.HostMeta
import com.gatobolso.ngmdroid.model.ProxyHost
import com.gatobolso.ngmdroid.model.ProxyLocationRequest
import com.gatobolso.ngmdroid.model.RedirectionHost
import com.gatobolso.ngmdroid.model.SaveDeadHostRequest
import com.gatobolso.ngmdroid.model.SaveProxyHostRequest
import com.gatobolso.ngmdroid.model.SaveRedirectionHostRequest
import com.gatobolso.ngmdroid.model.SaveStreamRequest
import com.gatobolso.ngmdroid.model.Stream
import com.gatobolso.ngmdroid.ui.components.DomainChipsInput
import com.gatobolso.ngmdroid.ui.components.FullScreenEditorScaffold
import com.gatobolso.ngmdroid.ui.components.LabeledSwitchRow
import com.gatobolso.ngmdroid.ui.components.SslFormState
import com.gatobolso.ngmdroid.ui.components.SslOptionsSection
import com.gatobolso.ngmdroid.ui.components.StatusPill
import com.gatobolso.ngmdroid.ui.theme.NpmAccessCyan
import com.gatobolso.ngmdroid.ui.theme.NpmCertPurple
import com.gatobolso.ngmdroid.ui.theme.NpmDeadRed
import com.gatobolso.ngmdroid.ui.theme.NpmProxyGreen
import com.gatobolso.ngmdroid.ui.theme.NpmRedirectOrange
import com.gatobolso.ngmdroid.ui.theme.NpmStreamBlue
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.util.NpmUtils
import com.gatobolso.ngmdroid.util.UiText
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.launch

private fun mergePendingDomains(domains: List<String>, pending: String): List<String> {
    val extra = pending.split(",", " ", "\n")
        .map { it.trim() }
        .filter { it.isNotBlank() }
    return (domains + extra).distinct()
}

private fun HostTab.sectionKey(): String = when (this) {
    HostTab.PROXY -> "proxy_hosts"
    HostTab.REDIRECTION -> "redirection_hosts"
    HostTab.STREAMS -> "streams"
    HostTab.DEAD -> "dead_hosts"
}

@StringRes
private fun HostTab.labelRes(): Int = when (this) {
    HostTab.PROXY -> R.string.hosts_tab_proxy
    HostTab.REDIRECTION -> R.string.hosts_tab_redirection
    HostTab.STREAMS -> R.string.hosts_tab_streams
    HostTab.DEAD -> R.string.hosts_tab_dead
}

@Composable
fun HostsScreen(
    repository: NpmRepository,
    session: AppSessionState,
    selectedTab: HostTab,
    onSelectTab: (HostTab) -> Unit,
    onViewHostLogs: (hostType: String, hostId: Int) -> Unit,
    onCreateHost: (HostTab) -> Unit,
    onEditProxyHost: (Int) -> Unit,
    onEditRedirectionHost: (Int) -> Unit,
    onEditStream: (Int) -> Unit,
    onEditDeadHost: (Int) -> Unit,
    onDeleteProxyHost: (ProxyHost) -> Unit,
    onDeleteRedirectionHost: (RedirectionHost) -> Unit,
    onDeleteStream: (Stream) -> Unit,
    onDeleteDeadHost: (DeadHost) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user = session.currentUser

    val visibleTabs = remember(user) {
        HostTab.entries.filter { user?.canView(it.sectionKey()) == true }
    }

    LaunchedEffect(visibleTabs, selectedTab) {
        if (visibleTabs.isNotEmpty() && selectedTab !in visibleTabs) {
            onSelectTab(visibleTabs.first())
        }
    }

    if (visibleTabs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.hosts_no_permission),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val activeTab = if (selectedTab in visibleTabs) selectedTab else visibleTabs.first()
    val canManageActive = user?.canManage(activeTab.sectionKey()) == true
    val isAdmin = user?.isAdmin == true

    var searchQuery by remember { mutableStateOf("") }

    val filteredProxies = remember(session.proxyHosts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.proxyHosts
        else session.proxyHosts.filter {
            it.domainNames.any { d -> d.lowercase().contains(q) } ||
                it.forwardHost.lowercase().contains(q) ||
                it.forwardPort.toString().contains(q)
        }
    }

    val filteredRedirs = remember(session.redirectionHosts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.redirectionHosts
        else session.redirectionHosts.filter {
            it.domainNames.any { d -> d.lowercase().contains(q) } ||
                it.forwardDomainName.lowercase().contains(q)
        }
    }

    val filteredStreams = remember(session.streams, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.streams
        else session.streams.filter {
            it.incomingPort.toString().contains(q) ||
                it.forwardingHost.lowercase().contains(q) ||
                it.forwardingPort.toString().contains(q)
        }
    }

    val filteredDeads = remember(session.deadHosts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.deadHosts
        else session.deadHosts.filter {
            it.domainNames.any { d -> d.lowercase().contains(q) }
        }
    }

    val activeTabLabel = stringResource(activeTab.labelRes())

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            val activeIdx = visibleTabs.indexOf(activeTab).coerceAtLeast(0)
            if (visibleTabs.size > 1) {
                PrimaryScrollableTabRow(
                    selectedTabIndex = activeIdx,
                    edgePadding = 12.dp
                ) {
                    visibleTabs.forEach { tab ->
                        val count = when (tab) {
                            HostTab.PROXY -> session.proxyHosts.size
                            HostTab.REDIRECTION -> session.redirectionHosts.size
                            HostTab.STREAMS -> session.streams.size
                            HostTab.DEAD -> session.deadHosts.size
                        }
                        Tab(
                            selected = tab == activeTab,
                            onClick = { onSelectTab(tab) },
                            text = { Text("${stringResource(tab.labelRes())} ($count)") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(stringResource(R.string.hosts_search_fmt, activeTabLabel.lowercase()))
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            when (activeTab) {
                HostTab.PROXY -> {
                    if (filteredProxies.isEmpty()) {
                        EmptyHostsState(
                            icon = Icons.Outlined.Bolt,
                            title = stringResource(
                                if (searchQuery.isBlank()) R.string.hosts_empty_proxy
                                else R.string.hosts_empty_matching
                            )
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredProxies, key = { it.id }) { host ->
                                ProxyHostCard(
                                    host = host,
                                    canManage = canManageActive,
                                    isAdmin = isAdmin,
                                    onOpenDomain = { domain ->
                                        val scheme = if (host.certificateId > 0) "https" else "http"
                                        NpmUtils.openUrl(context, "$scheme://$domain")
                                    },
                                    onToggle = { enabled ->
                                        scope.launch { repository.toggleProxyHost(host.id, enabled) }
                                    },
                                    onEdit = { onEditProxyHost(host.id) },
                                    onViewLogs = { onViewHostLogs("proxy", host.id) },
                                    onDelete = { onDeleteProxyHost(host) }
                                )
                            }
                        }
                    }
                }
                HostTab.REDIRECTION -> {
                    if (filteredRedirs.isEmpty()) {
                        EmptyHostsState(
                            icon = Icons.AutoMirrored.Outlined.AltRoute,
                            title = stringResource(
                                if (searchQuery.isBlank()) R.string.hosts_empty_redirection
                                else R.string.hosts_empty_matching
                            )
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredRedirs, key = { it.id }) { host ->
                                RedirectionHostCard(
                                    host = host,
                                    canManage = canManageActive,
                                    isAdmin = isAdmin,
                                    onOpenDomain = { domain ->
                                        val scheme = if (host.certificateId > 0) "https" else "http"
                                        NpmUtils.openUrl(context, "$scheme://$domain")
                                    },
                                    onToggle = { enabled ->
                                        scope.launch { repository.toggleRedirectionHost(host.id, enabled) }
                                    },
                                    onEdit = { onEditRedirectionHost(host.id) },
                                    onViewLogs = { onViewHostLogs("redirection", host.id) },
                                    onDelete = { onDeleteRedirectionHost(host) }
                                )
                            }
                        }
                    }
                }
                HostTab.STREAMS -> {
                    if (filteredStreams.isEmpty()) {
                        EmptyHostsState(
                            icon = Icons.Outlined.Router,
                            title = stringResource(
                                if (searchQuery.isBlank()) R.string.hosts_empty_streams
                                else R.string.hosts_empty_matching
                            )
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredStreams, key = { it.id }) { stream ->
                                StreamCard(
                                    stream = stream,
                                    canManage = canManageActive,
                                    isAdmin = isAdmin,
                                    onToggle = { enabled ->
                                        scope.launch { repository.toggleStream(stream.id, enabled) }
                                    },
                                    onEdit = { onEditStream(stream.id) },
                                    onViewLogs = { onViewHostLogs("stream", stream.id) },
                                    onDelete = { onDeleteStream(stream) }
                                )
                            }
                        }
                    }
                }
                HostTab.DEAD -> {
                    if (filteredDeads.isEmpty()) {
                        EmptyHostsState(
                            icon = Icons.Outlined.VisibilityOff,
                            title = stringResource(
                                if (searchQuery.isBlank()) R.string.hosts_empty_dead
                                else R.string.hosts_empty_matching
                            )
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredDeads, key = { it.id }) { host ->
                                DeadHostCard(
                                    host = host,
                                    canManage = canManageActive,
                                    isAdmin = isAdmin,
                                    onOpenDomain = { domain ->
                                        val scheme = if (host.certificateId > 0) "https" else "http"
                                        NpmUtils.openUrl(context, "$scheme://$domain")
                                    },
                                    onToggle = { enabled ->
                                        scope.launch { repository.toggleDeadHost(host.id, enabled) }
                                    },
                                    onEdit = { onEditDeadHost(host.id) },
                                    onViewLogs = { onViewHostLogs("dead", host.id) },
                                    onDelete = { onDeleteDeadHost(host) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (canManageActive) {
            FloatingActionButton(
                onClick = { onCreateHost(activeTab) },
                containerColor = NpmTeal,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = activeTabLabel)
            }
        }
    }
}

@Composable
private fun EmptyHostsState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HostStatusPill(enabled: Boolean, meta: HostMeta) {
    when {
        !enabled -> StatusPill(stringResource(R.string.common_disabled), MaterialTheme.colorScheme.onSurfaceVariant)
        meta.nginxOnline == true -> StatusPill(stringResource(R.string.common_online), StatusSuccess)
        meta.nginxOnline == false -> StatusPill(stringResource(R.string.common_offline), StatusError)
        else -> StatusPill(stringResource(R.string.common_unknown), StatusWarning)
    }
}

@Composable
private fun NginxErrorNote(meta: HostMeta) {
    if (!meta.nginxErr.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = StatusError.copy(alpha = 0.1f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = meta.nginxErr,
                style = MaterialTheme.typography.labelSmall,
                color = StatusError,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProxyHostCard(
    host: ProxyHost,
    canManage: Boolean,
    isAdmin: Boolean,
    onOpenDomain: (String) -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onViewLogs: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        host.domainNames.forEach { domain ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = NpmProxyGreen.copy(alpha = 0.12f),
                                modifier = Modifier.clickable { onOpenDomain(domain) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = domain,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NpmProxyGreen
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = domain,
                                        tint = NpmProxyGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "-> ${host.forwardScheme}://${host.forwardHost}:${host.forwardPort}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canManage) {
                    Switch(
                        checked = host.enabled,
                        onCheckedChange = onToggle
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HostStatusPill(host.enabled, host.meta)
                if (host.certificateId > 0) {
                    val certName = host.certificate?.niceName?.ifBlank {
                        host.certificate.domainNames.firstOrNull()
                    } ?: "SSL #${host.certificateId}"
                    StatusPill(
                        text = if (host.sslForced) stringResource(R.string.hosts_forced_suffix, certName) else certName,
                        color = NpmCertPurple
                    )
                } else {
                    StatusPill(stringResource(R.string.hosts_http_only), MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (host.accessListId > 0) {
                    StatusPill(
                        text = host.accessList?.name ?: "Access #${host.accessListId}",
                        color = NpmAccessCyan
                    )
                }
                if (host.locations.isNotEmpty()) {
                    StatusPill(stringResource(R.string.hosts_locations_fmt, host.locations.size), NpmStreamBlue)
                }
            }

            NginxErrorNote(host.meta)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = host.owner?.let {
                        stringResource(R.string.common_owner_fmt, it.name.ifBlank { it.email })
                    }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (isAdmin) {
                        IconButton(onClick = onViewLogs) {
                            Icon(Icons.Outlined.Description, contentDescription = stringResource(R.string.hosts_view_logs))
                        }
                    }
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.common_edit))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.common_delete), tint = StatusError)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RedirectionHostCard(
    host: RedirectionHost,
    canManage: Boolean,
    isAdmin: Boolean,
    onOpenDomain: (String) -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onViewLogs: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        host.domainNames.forEach { domain ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = NpmRedirectOrange.copy(alpha = 0.14f),
                                modifier = Modifier.clickable { onOpenDomain(domain) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = domain,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NpmRedirectOrange
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = domain,
                                        tint = NpmRedirectOrange,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${host.forwardHttpCode} -> ${host.forwardScheme}://${host.forwardDomainName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canManage) {
                    Switch(checked = host.enabled, onCheckedChange = onToggle)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HostStatusPill(host.enabled, host.meta)
                if (host.certificateId > 0) {
                    val certName = host.certificate?.niceName?.ifBlank {
                        host.certificate.domainNames.firstOrNull()
                    } ?: "SSL #${host.certificateId}"
                    StatusPill(certName, NpmCertPurple)
                } else {
                    StatusPill(stringResource(R.string.hosts_http_only), MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (host.preservePath) {
                    StatusPill(stringResource(R.string.hosts_preserve_path), NpmStreamBlue)
                }
            }

            NginxErrorNote(host.meta)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = host.owner?.let {
                        stringResource(R.string.common_owner_fmt, it.name.ifBlank { it.email })
                    }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (isAdmin) {
                        IconButton(onClick = onViewLogs) {
                            Icon(Icons.Outlined.Description, contentDescription = stringResource(R.string.hosts_view_logs))
                        }
                    }
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.common_edit))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.common_delete), tint = StatusError)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamCard(
    stream: Stream,
    canManage: Boolean,
    isAdmin: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onViewLogs: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ":${stream.incomingPort} -> ${stream.forwardingHost}:${stream.forwardingPort}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                if (canManage) {
                    Switch(checked = stream.enabled, onCheckedChange = onToggle)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HostStatusPill(stream.enabled, stream.meta)
                if (stream.tcpForwarding) StatusPill("TCP", NpmStreamBlue)
                if (stream.udpForwarding) StatusPill("UDP", NpmTeal)
                if (stream.certificateId > 0) {
                    val certName = stream.certificate?.niceName?.ifBlank {
                        stream.certificate.domainNames.firstOrNull()
                    } ?: "SSL #${stream.certificateId}"
                    StatusPill(certName, NpmCertPurple)
                }
            }

            NginxErrorNote(stream.meta)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stream.owner?.let {
                        stringResource(R.string.common_owner_fmt, it.name.ifBlank { it.email })
                    }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (isAdmin) {
                        IconButton(onClick = onViewLogs) {
                            Icon(Icons.Outlined.Description, contentDescription = stringResource(R.string.hosts_view_logs))
                        }
                    }
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.common_edit))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.common_delete), tint = StatusError)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeadHostCard(
    host: DeadHost,
    canManage: Boolean,
    isAdmin: Boolean,
    onOpenDomain: (String) -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onViewLogs: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    host.domainNames.forEach { domain ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = NpmDeadRed.copy(alpha = 0.12f),
                            modifier = Modifier.clickable { onOpenDomain(domain) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = domain,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NpmDeadRed
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = domain,
                                    tint = NpmDeadRed,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                if (canManage) {
                    Switch(checked = host.enabled, onCheckedChange = onToggle)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HostStatusPill(host.enabled, host.meta)
                if (host.certificateId > 0) {
                    val certName = host.certificate?.niceName?.ifBlank {
                        host.certificate.domainNames.firstOrNull()
                    } ?: "SSL #${host.certificateId}"
                    StatusPill(certName, NpmCertPurple)
                } else {
                    StatusPill(stringResource(R.string.hosts_http_only), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            NginxErrorNote(host.meta)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = host.owner?.let {
                        stringResource(R.string.common_owner_fmt, it.name.ifBlank { it.email })
                    }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (isAdmin) {
                        IconButton(onClick = onViewLogs) {
                            Icon(Icons.Outlined.Description, contentDescription = stringResource(R.string.hosts_view_logs))
                        }
                    }
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.common_edit))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.common_delete), tint = StatusError)
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// Full-Screen Host Editors
// =====================================================================

private data class EditableProxyLocation(
    val path: String = "",
    val forwardScheme: String = "http",
    val forwardHost: String = "",
    val forwardPort: String = "80",
    val accessListId: Int = 0,
    val advancedConfig: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyHostEditorScreen(
    repository: NpmRepository,
    initial: ProxyHost?,
    accessLists: List<AccessList>,
    certificates: List<Certificate>,
    dnsProviders: List<DnsProvider>,
    defaultEmail: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }

    var domains by remember(initial?.id) { mutableStateOf(initial?.domainNames ?: emptyList()) }
    var pendingDomain by remember { mutableStateOf("") }
    var forwardScheme by remember(initial?.id) { mutableStateOf(initial?.forwardScheme ?: "http") }
    var forwardHost by remember(initial?.id) { mutableStateOf(initial?.forwardHost.orEmpty()) }
    var forwardPort by remember(initial?.id) { mutableStateOf(initial?.forwardPort?.toString() ?: "80") }
    var accessListId by remember(initial?.id) { mutableIntStateOf(initial?.accessListId ?: 0) }
    var cachingEnabled by remember(initial?.id) { mutableStateOf(initial?.cachingEnabled ?: false) }
    var blockExploits by remember(initial?.id) { mutableStateOf(initial?.blockExploits ?: false) }
    var allowWebsocketUpgrade by remember(initial?.id) { mutableStateOf(initial?.allowWebsocketUpgrade ?: false) }
    var trustForwardedProto by remember(initial?.id) { mutableStateOf(initial?.trustForwardedProto ?: false) }
    var advancedConfig by remember(initial?.id) { mutableStateOf(initial?.advancedConfig.orEmpty()) }

    val locations = remember(initial?.id) {
        mutableStateListOf<EditableProxyLocation>().apply {
            initial?.locations?.forEach {
                add(
                    EditableProxyLocation(
                        path = it.path,
                        forwardScheme = it.forwardScheme,
                        forwardHost = it.forwardHost,
                        forwardPort = it.forwardPort.toString(),
                        accessListId = it.accessListId,
                        advancedConfig = it.advancedConfig
                    )
                )
            }
        }
    }

    var sslState by remember(initial?.id) {
        mutableStateOf(
            SslFormState(
                selectedCertId = initial?.certificateId ?: 0,
                sslForced = initial?.sslForced ?: false,
                http2Support = initial?.http2Support ?: false,
                hstsEnabled = initial?.hstsEnabled ?: false,
                hstsSubdomains = initial?.hstsSubdomains ?: false,
                letsencryptEmail = defaultEmail
            )
        )
    }

    var accessMenuExpanded by remember { mutableStateOf(false) }
    var testResults by remember { mutableStateOf<Map<String, String>?>(null) }
    var isTestingHttp by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        val finalDomains = mergePendingDomains(domains, pendingDomain)
        if (finalDomains.isEmpty()) {
            errorMsg = UiText.Resource(R.string.hosts_err_domain)
            tabIndex = 0
            return
        }
        val cleanHost = forwardHost.trim()
        val portNum = forwardPort.toIntOrNull()
        if (cleanHost.isBlank() || portNum == null || portNum !in 1..65535) {
            errorMsg = UiText.Resource(R.string.hosts_err_forward_host_port)
            tabIndex = 0
            return
        }
        val cleanLocations = mutableListOf<ProxyLocationRequest>()
        for (loc in locations) {
            val lp = loc.forwardPort.toIntOrNull()
            if (loc.path.isBlank() || loc.forwardHost.isBlank() || lp == null || lp !in 1..65535) {
                errorMsg = UiText.Resource(R.string.hosts_err_location)
                tabIndex = 1
                return
            }
            cleanLocations += ProxyLocationRequest(
                path = loc.path.trim(),
                advancedConfig = loc.advancedConfig,
                forwardScheme = loc.forwardScheme,
                forwardHost = loc.forwardHost.trim(),
                forwardPort = lp,
                accessListId = loc.accessListId
            )
        }
        if (sslState.selectedCertId == -1) {
            if (!sslState.letsencryptAgree) {
                errorMsg = UiText.Resource(R.string.hosts_err_tos)
                tabIndex = 2
                return
            }
            if (sslState.dnsChallenge && (sslState.dnsProvider.isBlank() || sslState.dnsCredentials.isBlank())) {
                errorMsg = UiText.Resource(R.string.hosts_err_dns)
                tabIndex = 2
                return
            }
        }

        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.saveProxyHost(
                initial?.id,
                SaveProxyHostRequest(
                    domainNames = finalDomains,
                    forwardScheme = forwardScheme,
                    forwardHost = cleanHost,
                    forwardPort = portNum,
                    accessListId = accessListId,
                    certificateId = sslState.certificateRef,
                    sslForced = sslState.sslForced,
                    cachingEnabled = cachingEnabled,
                    blockExploits = blockExploits,
                    allowWebsocketUpgrade = allowWebsocketUpgrade,
                    http2Support = sslState.http2Support,
                    hstsEnabled = sslState.hstsEnabled,
                    hstsSubdomains = sslState.hstsSubdomains,
                    trustForwardedProto = trustForwardedProto,
                    advancedConfig = advancedConfig,
                    locations = cleanLocations,
                    meta = sslState.toHostMeta()
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save proxy host") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.hosts_add_proxy else R.string.hosts_edit_proxy),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 0.dp) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(R.string.common_details)) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(R.string.hosts_tab_locations_fmt, locations.size)) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(stringResource(R.string.common_ssl)) })
            Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text(stringResource(R.string.common_advanced)) })
        }

        when (tabIndex) {
            0 -> {
                DomainChipsInput(
                    domains = domains,
                    pendingText = pendingDomain,
                    onPendingTextChange = { pendingDomain = it },
                    onDomainsChange = { domains = it }
                )

                Text(stringResource(R.string.hosts_forward_scheme), style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("http", "https").forEachIndexed { idx, scheme ->
                        SegmentedButton(
                            selected = forwardScheme == scheme,
                            onClick = { forwardScheme = scheme },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) {
                            Text(scheme.uppercase())
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = forwardHost,
                        onValueChange = { forwardHost = it },
                        label = { Text(stringResource(R.string.hosts_forward_host_ip)) },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = forwardPort,
                        onValueChange = { v -> if (v.all { it.isDigit() }) forwardPort = v },
                        label = { Text(stringResource(R.string.common_port)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                val selectedAccessName = if (accessListId == 0) {
                    stringResource(R.string.hosts_publicly_accessible)
                } else {
                    accessLists.firstOrNull { it.id == accessListId }?.name ?: "Access #$accessListId"
                }

                ExposedDropdownMenuBox(
                    expanded = accessMenuExpanded,
                    onExpandedChange = { accessMenuExpanded = !accessMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedAccessName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.hosts_access_list)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accessMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = accessMenuExpanded,
                        onDismissRequest = { accessMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.hosts_publicly_accessible)) },
                            onClick = {
                                accessMenuExpanded = false
                                accessListId = 0
                            }
                        )
                        accessLists.forEach { list ->
                            DropdownMenuItem(
                                text = { Text(list.name) },
                                onClick = {
                                    accessMenuExpanded = false
                                    accessListId = list.id
                                }
                            )
                        }
                    }
                }

                LabeledSwitchRow(stringResource(R.string.hosts_cache_assets), checked = cachingEnabled, onCheckedChange = { cachingEnabled = it })
                LabeledSwitchRow(stringResource(R.string.hosts_block_exploits), checked = blockExploits, onCheckedChange = { blockExploits = it })
                LabeledSwitchRow(stringResource(R.string.hosts_websockets), checked = allowWebsocketUpgrade, onCheckedChange = { allowWebsocketUpgrade = it })
                LabeledSwitchRow(
                    title = stringResource(R.string.hosts_trust_proto),
                    subtitle = stringResource(R.string.hosts_trust_proto_desc),
                    checked = trustForwardedProto,
                    onCheckedChange = { trustForwardedProto = it }
                )
            }
            1 -> {
                locations.forEachIndexed { idx, loc ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.hosts_location_n_fmt, idx + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { locations.removeAt(idx) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.common_delete), tint = StatusError)
                                }
                            }
                            OutlinedTextField(
                                value = loc.path,
                                onValueChange = { locations[idx] = loc.copy(path = it) },
                                label = { Text(stringResource(R.string.hosts_location_path)) },
                                placeholder = { Text("/api") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                listOf("http", "https").forEachIndexed { sIdx, scheme ->
                                    SegmentedButton(
                                        selected = loc.forwardScheme == scheme,
                                        onClick = { locations[idx] = loc.copy(forwardScheme = scheme) },
                                        shape = SegmentedButtonDefaults.itemShape(sIdx, 2)
                                    ) {
                                        Text(scheme.uppercase())
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = loc.forwardHost,
                                    onValueChange = { locations[idx] = loc.copy(forwardHost = it) },
                                    label = { Text(stringResource(R.string.hosts_forward_host)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(2f)
                                )
                                OutlinedTextField(
                                    value = loc.forwardPort,
                                    onValueChange = { v ->
                                        if (v.all { it.isDigit() }) locations[idx] = loc.copy(forwardPort = v)
                                    },
                                    label = { Text(stringResource(R.string.common_port)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            var locAccessExpanded by remember(idx) { mutableStateOf(false) }
                            val locAccessName = if (loc.accessListId == 0) {
                                stringResource(R.string.hosts_publicly_accessible)
                            } else {
                                accessLists.firstOrNull { it.id == loc.accessListId }?.name ?: "Access #${loc.accessListId}"
                            }
                            ExposedDropdownMenuBox(
                                expanded = locAccessExpanded,
                                onExpandedChange = { locAccessExpanded = !locAccessExpanded }
                            ) {
                                OutlinedTextField(
                                    value = locAccessName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.hosts_access_list)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locAccessExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = locAccessExpanded,
                                    onDismissRequest = { locAccessExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.hosts_publicly_accessible)) },
                                        onClick = {
                                            locAccessExpanded = false
                                            locations[idx] = loc.copy(accessListId = 0)
                                        }
                                    )
                                    accessLists.forEach { list ->
                                        DropdownMenuItem(
                                            text = { Text(list.name) },
                                            onClick = {
                                                locAccessExpanded = false
                                                locations[idx] = loc.copy(accessListId = list.id)
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = loc.advancedConfig,
                                onValueChange = { locations[idx] = loc.copy(advancedConfig = it) },
                                label = { Text(stringResource(R.string.hosts_custom_nginx_opt)) },
                                minLines = 2,
                                maxLines = 6,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { locations.add(EditableProxyLocation()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.hosts_add_location))
                }
            }
            2 -> {
                SslOptionsSection(
                    state = sslState,
                    onStateChange = { sslState = it },
                    certificates = certificates,
                    dnsProviders = dnsProviders,
                    showHttpOptions = true,
                    onLoadDnsProviders = { scope.launch { repository.loadDnsProvidersIfNeeded() } },
                    onTestHttpReachability = {
                        val targetDomains = mergePendingDomains(domains, pendingDomain)
                        if (targetDomains.isEmpty()) {
                            errorMsg = UiText.Resource(R.string.hosts_err_test_domains)
                            return@SslOptionsSection
                        }
                        isTestingHttp = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.testHttpReachability(targetDomains)
                            isTestingHttp = false
                            res.onSuccess { testResults = it }
                            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Reachability check failed") }
                        }
                    },
                    testResults = testResults,
                    isTestingHttp = isTestingHttp
                )
            }
            3 -> {
                OutlinedTextField(
                    value = advancedConfig,
                    onValueChange = { advancedConfig = it },
                    label = { Text(stringResource(R.string.hosts_custom_nginx)) },
                    minLines = 8,
                    maxLines = 18,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            HorizontalDivider()
            Text(
                text = err,
                color = StatusError,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedirectionHostEditorScreen(
    repository: NpmRepository,
    initial: RedirectionHost?,
    certificates: List<Certificate>,
    dnsProviders: List<DnsProvider>,
    defaultEmail: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }

    var domains by remember(initial?.id) { mutableStateOf(initial?.domainNames ?: emptyList()) }
    var pendingDomain by remember { mutableStateOf("") }
    var forwardScheme by remember(initial?.id) { mutableStateOf(initial?.forwardScheme ?: "auto") }
    var forwardHttpCode by remember(initial?.id) { mutableIntStateOf(initial?.forwardHttpCode ?: 301) }
    var forwardDomainName by remember(initial?.id) { mutableStateOf(initial?.forwardDomainName.orEmpty()) }
    var preservePath by remember(initial?.id) { mutableStateOf(initial?.preservePath ?: false) }
    var blockExploits by remember(initial?.id) { mutableStateOf(initial?.blockExploits ?: false) }
    var advancedConfig by remember(initial?.id) { mutableStateOf(initial?.advancedConfig.orEmpty()) }

    var sslState by remember(initial?.id) {
        mutableStateOf(
            SslFormState(
                selectedCertId = initial?.certificateId ?: 0,
                sslForced = initial?.sslForced ?: false,
                http2Support = initial?.http2Support ?: false,
                hstsEnabled = initial?.hstsEnabled ?: false,
                hstsSubdomains = initial?.hstsSubdomains ?: false,
                letsencryptEmail = defaultEmail
            )
        )
    }

    var codeExpanded by remember { mutableStateOf(false) }
    var testResults by remember { mutableStateOf<Map<String, String>?>(null) }
    var isTestingHttp by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    val httpCodes = listOf(
        300 to "300 Multiple Choices",
        301 to "301 Moved Permanently",
        302 to "302 Found",
        303 to "303 See Other",
        307 to "307 Temporary Redirect",
        308 to "308 Permanent Redirect"
    )

    fun submit() {
        val finalDomains = mergePendingDomains(domains, pendingDomain)
        if (finalDomains.isEmpty()) {
            errorMsg = UiText.Resource(R.string.hosts_err_domain)
            tabIndex = 0
            return
        }
        if (forwardDomainName.isBlank()) {
            errorMsg = UiText.Resource(R.string.hosts_err_forward_domain)
            tabIndex = 0
            return
        }
        if (sslState.selectedCertId == -1) {
            if (!sslState.letsencryptAgree) {
                errorMsg = UiText.Resource(R.string.hosts_err_tos)
                tabIndex = 1
                return
            }
            if (sslState.dnsChallenge && (sslState.dnsProvider.isBlank() || sslState.dnsCredentials.isBlank())) {
                errorMsg = UiText.Resource(R.string.hosts_err_dns)
                tabIndex = 1
                return
            }
        }

        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.saveRedirectionHost(
                initial?.id,
                SaveRedirectionHostRequest(
                    domainNames = finalDomains,
                    forwardScheme = forwardScheme,
                    forwardHttpCode = forwardHttpCode,
                    forwardDomainName = forwardDomainName.trim(),
                    preservePath = preservePath,
                    certificateId = sslState.certificateRef,
                    sslForced = sslState.sslForced,
                    blockExploits = blockExploits,
                    http2Support = sslState.http2Support,
                    hstsEnabled = sslState.hstsEnabled,
                    hstsSubdomains = sslState.hstsSubdomains,
                    advancedConfig = advancedConfig,
                    meta = sslState.toHostMeta()
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save redirection host") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.hosts_add_redirection else R.string.hosts_edit_redirection),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(R.string.common_details)) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(R.string.common_ssl)) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(stringResource(R.string.common_advanced)) })
        }

        when (tabIndex) {
            0 -> {
                DomainChipsInput(
                    domains = domains,
                    pendingText = pendingDomain,
                    onPendingTextChange = { pendingDomain = it },
                    onDomainsChange = { domains = it }
                )

                Text(stringResource(R.string.hosts_forward_scheme), style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("auto", "http", "https").forEachIndexed { idx, scheme ->
                        SegmentedButton(
                            selected = forwardScheme == scheme,
                            onClick = { forwardScheme = scheme },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) {
                            Text(scheme.uppercase())
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = codeExpanded,
                    onExpandedChange = { codeExpanded = !codeExpanded }
                ) {
                    OutlinedTextField(
                        value = httpCodes.firstOrNull { it.first == forwardHttpCode }?.second ?: "$forwardHttpCode",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.hosts_http_code)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = codeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = codeExpanded,
                        onDismissRequest = { codeExpanded = false }
                    ) {
                        httpCodes.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    codeExpanded = false
                                    forwardHttpCode = code
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = forwardDomainName,
                    onValueChange = { forwardDomainName = it },
                    label = { Text(stringResource(R.string.hosts_forward_domain)) },
                    placeholder = { Text("target.example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LabeledSwitchRow(stringResource(R.string.hosts_preserve_path), checked = preservePath, onCheckedChange = { preservePath = it })
                LabeledSwitchRow(stringResource(R.string.hosts_block_exploits), checked = blockExploits, onCheckedChange = { blockExploits = it })
            }
            1 -> {
                SslOptionsSection(
                    state = sslState,
                    onStateChange = { sslState = it },
                    certificates = certificates,
                    dnsProviders = dnsProviders,
                    showHttpOptions = true,
                    onLoadDnsProviders = { scope.launch { repository.loadDnsProvidersIfNeeded() } },
                    onTestHttpReachability = {
                        val targetDomains = mergePendingDomains(domains, pendingDomain)
                        if (targetDomains.isEmpty()) {
                            errorMsg = UiText.Resource(R.string.hosts_err_test_domains)
                            return@SslOptionsSection
                        }
                        isTestingHttp = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.testHttpReachability(targetDomains)
                            isTestingHttp = false
                            res.onSuccess { testResults = it }
                            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Reachability check failed") }
                        }
                    },
                    testResults = testResults,
                    isTestingHttp = isTestingHttp
                )
            }
            2 -> {
                OutlinedTextField(
                    value = advancedConfig,
                    onValueChange = { advancedConfig = it },
                    label = { Text(stringResource(R.string.hosts_custom_nginx)) },
                    minLines = 8,
                    maxLines = 18,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            HorizontalDivider()
            Text(
                text = err,
                color = StatusError,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun StreamEditorScreen(
    repository: NpmRepository,
    initial: Stream?,
    certificates: List<Certificate>,
    dnsProviders: List<DnsProvider>,
    defaultEmail: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }

    var incomingPort by remember(initial?.id) {
        mutableStateOf(initial?.incomingPort?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var forwardingHost by remember(initial?.id) { mutableStateOf(initial?.forwardingHost.orEmpty()) }
    var forwardingPort by remember(initial?.id) {
        mutableStateOf(initial?.forwardingPort?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var tcpForwarding by remember(initial?.id) { mutableStateOf(initial?.tcpForwarding ?: true) }
    var udpForwarding by remember(initial?.id) { mutableStateOf(initial?.udpForwarding ?: false) }

    var domains by remember { mutableStateOf(emptyList<String>()) }
    var pendingDomain by remember { mutableStateOf("") }
    var sslState by remember(initial?.id) {
        mutableStateOf(
            SslFormState(
                selectedCertId = initial?.certificateId ?: 0,
                letsencryptEmail = defaultEmail
            )
        )
    }

    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        val inPort = incomingPort.toIntOrNull()
        val outPort = forwardingPort.toIntOrNull()
        if (inPort == null || inPort !in 1..65535) {
            errorMsg = UiText.Resource(R.string.hosts_err_incoming_port)
            tabIndex = 0
            return
        }
        if (forwardingHost.isBlank() || outPort == null || outPort !in 1..65535) {
            errorMsg = UiText.Resource(R.string.hosts_err_forward_host_port)
            tabIndex = 0
            return
        }
        if (!tcpForwarding && !udpForwarding) {
            errorMsg = UiText.Resource(R.string.hosts_err_protocol)
            tabIndex = 0
            return
        }

        val certDomains = mergePendingDomains(domains, pendingDomain)
        if (sslState.selectedCertId == -1) {
            if (certDomains.isEmpty()) {
                errorMsg = UiText.Resource(R.string.hosts_err_cert_domains)
                tabIndex = 1
                return
            }
            if (!sslState.letsencryptAgree) {
                errorMsg = UiText.Resource(R.string.hosts_err_tos)
                tabIndex = 1
                return
            }
            if (sslState.dnsChallenge && (sslState.dnsProvider.isBlank() || sslState.dnsCredentials.isBlank())) {
                errorMsg = UiText.Resource(R.string.hosts_err_dns)
                tabIndex = 1
                return
            }
        }

        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.saveStream(
                initial?.id,
                SaveStreamRequest(
                    incomingPort = inPort,
                    forwardingHost = forwardingHost.trim(),
                    forwardingPort = outPort,
                    tcpForwarding = tcpForwarding,
                    udpForwarding = udpForwarding,
                    certificateId = sslState.certificateRef,
                    domainNames = if (sslState.selectedCertId == -1) certDomains else null,
                    meta = sslState.toHostMeta()
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save stream") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.hosts_add_stream else R.string.hosts_edit_stream),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(R.string.common_details)) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(R.string.common_ssl)) })
        }

        when (tabIndex) {
            0 -> {
                OutlinedTextField(
                    value = incomingPort,
                    onValueChange = { v -> if (v.all { it.isDigit() }) incomingPort = v },
                    label = { Text(stringResource(R.string.hosts_incoming_port)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = forwardingHost,
                        onValueChange = { forwardingHost = it },
                        label = { Text(stringResource(R.string.hosts_forward_host)) },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = forwardingPort,
                        onValueChange = { v -> if (v.all { it.isDigit() }) forwardingPort = v },
                        label = { Text(stringResource(R.string.common_port)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                LabeledSwitchRow(
                    title = stringResource(R.string.hosts_tcp_forwarding),
                    checked = tcpForwarding,
                    onCheckedChange = { checked ->
                        tcpForwarding = checked
                        if (!checked && !udpForwarding) udpForwarding = true
                    }
                )
                LabeledSwitchRow(
                    title = stringResource(R.string.hosts_udp_forwarding),
                    checked = udpForwarding,
                    onCheckedChange = { checked ->
                        udpForwarding = checked
                        if (!checked && !tcpForwarding) tcpForwarding = true
                    }
                )
            }
            1 -> {
                if (sslState.selectedCertId == -1) {
                    DomainChipsInput(
                        domains = domains,
                        pendingText = pendingDomain,
                        onPendingTextChange = { pendingDomain = it },
                        onDomainsChange = { domains = it },
                        label = stringResource(R.string.hosts_cert_domains)
                    )
                }
                SslOptionsSection(
                    state = sslState,
                    onStateChange = { sslState = it },
                    certificates = certificates,
                    dnsProviders = dnsProviders,
                    showHttpOptions = false,
                    onLoadDnsProviders = { scope.launch { repository.loadDnsProvidersIfNeeded() } }
                )
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            HorizontalDivider()
            Text(
                text = err,
                color = StatusError,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun DeadHostEditorScreen(
    repository: NpmRepository,
    initial: DeadHost?,
    certificates: List<Certificate>,
    dnsProviders: List<DnsProvider>,
    defaultEmail: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }

    var domains by remember(initial?.id) { mutableStateOf(initial?.domainNames ?: emptyList()) }
    var pendingDomain by remember { mutableStateOf("") }
    var advancedConfig by remember(initial?.id) { mutableStateOf(initial?.advancedConfig.orEmpty()) }

    var sslState by remember(initial?.id) {
        mutableStateOf(
            SslFormState(
                selectedCertId = initial?.certificateId ?: 0,
                sslForced = initial?.sslForced ?: false,
                http2Support = initial?.http2Support ?: false,
                hstsEnabled = initial?.hstsEnabled ?: false,
                hstsSubdomains = initial?.hstsSubdomains ?: false,
                letsencryptEmail = defaultEmail
            )
        )
    }

    var testResults by remember { mutableStateOf<Map<String, String>?>(null) }
    var isTestingHttp by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        val finalDomains = mergePendingDomains(domains, pendingDomain)
        if (finalDomains.isEmpty()) {
            errorMsg = UiText.Resource(R.string.hosts_err_domain)
            tabIndex = 0
            return
        }
        if (sslState.selectedCertId == -1) {
            if (!sslState.letsencryptAgree) {
                errorMsg = UiText.Resource(R.string.hosts_err_tos)
                tabIndex = 1
                return
            }
            if (sslState.dnsChallenge && (sslState.dnsProvider.isBlank() || sslState.dnsCredentials.isBlank())) {
                errorMsg = UiText.Resource(R.string.hosts_err_dns)
                tabIndex = 1
                return
            }
        }

        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.saveDeadHost(
                initial?.id,
                SaveDeadHostRequest(
                    domainNames = finalDomains,
                    certificateId = sslState.certificateRef,
                    sslForced = sslState.sslForced,
                    http2Support = sslState.http2Support,
                    hstsEnabled = sslState.hstsEnabled,
                    hstsSubdomains = sslState.hstsSubdomains,
                    advancedConfig = advancedConfig,
                    meta = sslState.toHostMeta()
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Failed to save 404 host") }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.hosts_add_dead else R.string.hosts_edit_dead),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(R.string.common_details)) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(R.string.common_ssl)) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(stringResource(R.string.common_advanced)) })
        }

        when (tabIndex) {
            0 -> {
                DomainChipsInput(
                    domains = domains,
                    pendingText = pendingDomain,
                    onPendingTextChange = { pendingDomain = it },
                    onDomainsChange = { domains = it }
                )
            }
            1 -> {
                SslOptionsSection(
                    state = sslState,
                    onStateChange = { sslState = it },
                    certificates = certificates,
                    dnsProviders = dnsProviders,
                    showHttpOptions = true,
                    onLoadDnsProviders = { scope.launch { repository.loadDnsProvidersIfNeeded() } },
                    onTestHttpReachability = {
                        val targetDomains = mergePendingDomains(domains, pendingDomain)
                        if (targetDomains.isEmpty()) {
                            errorMsg = UiText.Resource(R.string.hosts_err_test_domains)
                            return@SslOptionsSection
                        }
                        isTestingHttp = true
                        errorMsg = null
                        scope.launch {
                            val res = repository.testHttpReachability(targetDomains)
                            isTestingHttp = false
                            res.onSuccess { testResults = it }
                            res.onFailure { errorMsg = UiText.Dynamic(it.message ?: "Reachability check failed") }
                        }
                    },
                    testResults = testResults,
                    isTestingHttp = isTestingHttp
                )
            }
            2 -> {
                OutlinedTextField(
                    value = advancedConfig,
                    onValueChange = { advancedConfig = it },
                    label = { Text(stringResource(R.string.hosts_custom_nginx)) },
                    minLines = 8,
                    maxLines = 18,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val err = errorMsg?.asString()
        if (!err.isNullOrBlank()) {
            HorizontalDivider()
            Text(
                text = err,
                color = StatusError,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
