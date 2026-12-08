package com.gatobolso.ngmdroid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.gatobolso.ngmdroid.R
import com.gatobolso.ngmdroid.data.AppSessionState
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.model.AccessList
import com.gatobolso.ngmdroid.model.SaveAccessListClient
import com.gatobolso.ngmdroid.model.SaveAccessListItem
import com.gatobolso.ngmdroid.model.SaveAccessListRequest
import com.gatobolso.ngmdroid.ui.components.FullScreenEditorScaffold
import com.gatobolso.ngmdroid.ui.components.LabeledSwitchRow
import com.gatobolso.ngmdroid.ui.components.StatusPill
import com.gatobolso.ngmdroid.ui.theme.NpmAccessCyan
import com.gatobolso.ngmdroid.ui.theme.NpmTeal
import com.gatobolso.ngmdroid.ui.theme.StatusError
import com.gatobolso.ngmdroid.ui.theme.StatusSuccess
import com.gatobolso.ngmdroid.ui.theme.StatusWarning
import com.gatobolso.ngmdroid.util.UiText
import com.gatobolso.ngmdroid.util.asString
import kotlinx.coroutines.launch

@Composable
fun AccessListsScreen(
    session: AppSessionState,
    onCreateAccessList: () -> Unit,
    onEditAccessList: (Int) -> Unit,
    onDeleteAccessList: (AccessList) -> Unit
) {
    val canManage = session.currentUser?.canManage("access_lists") == true
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(session.accessLists, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) session.accessLists
        else session.accessLists.filter {
            it.name.lowercase().contains(q) ||
                it.items.any { item -> item.username.lowercase().contains(q) } ||
                it.clients.any { cl -> cl.address.lowercase().contains(q) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.access_search)) },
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
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (searchQuery.isBlank()) R.string.access_empty else R.string.access_empty_matching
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
                    items(filtered, key = { it.id }) { list ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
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
                                            text = list.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        list.owner?.let {
                                            Text(
                                                text = stringResource(
                                                    R.string.common_owner_fmt,
                                                    it.name.ifBlank { it.email }
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (canManage) {
                                        IconButton(onClick = { onEditAccessList(list.id) }) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = stringResource(R.string.common_edit)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteAccessList(list) }) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = stringResource(R.string.common_delete),
                                                tint = StatusError
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    StatusPill(stringResource(R.string.access_users_fmt, list.items.size), NpmAccessCyan)
                                    StatusPill(stringResource(R.string.access_rules_fmt, list.clients.size), StatusSuccess)
                                    StatusPill(stringResource(R.string.access_hosts_fmt, list.proxyHostCount), MaterialTheme.colorScheme.primary)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(
                                            if (list.satisfyAny) R.string.access_satisfy_any else R.string.access_satisfy_all
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (list.passAuth) {
                                        Text(
                                            text = "• ${stringResource(R.string.access_pass_auth)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusWarning
                                        )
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
                onClick = onCreateAccessList,
                containerColor = NpmTeal,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.access_add))
            }
        }
    }
}

private data class EditableAuthItem(
    val username: String,
    val password: String,
    val hint: String = ""
)

private data class EditableClientRule(
    val directive: String,
    val address: String
)

@Composable
fun AccessListEditorScreen(
    repository: NpmRepository,
    initial: AccessList?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(0) }
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var satisfyAny by remember(initial?.id) { mutableStateOf(initial?.satisfyAny ?: false) }
    var passAuth by remember(initial?.id) { mutableStateOf(initial?.passAuth ?: false) }

    val authItems = remember(initial?.id) {
        mutableStateListOf<EditableAuthItem>().apply {
            initial?.items?.forEach {
                add(EditableAuthItem(it.username, "", it.hint.orEmpty()))
            }
        }
    }
    val clientRules = remember(initial?.id) {
        mutableStateListOf<EditableClientRule>().apply {
            initial?.clients?.forEach {
                add(EditableClientRule(it.directive, it.address))
            }
        }
    }

    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<UiText?>(null) }

    fun submit() {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            errorMsg = UiText.Resource(R.string.access_err_name)
            tabIndex = 0
            return
        }
        val cleanItems = authItems.filter { it.username.isNotBlank() }.map {
            SaveAccessListItem(username = it.username.trim(), password = it.password)
        }
        val cleanClients = clientRules.filter { it.address.isNotBlank() }.map {
            SaveAccessListClient(address = it.address.trim(), directive = it.directive)
        }
        if (cleanItems.isEmpty() && cleanClients.isEmpty()) {
            errorMsg = UiText.Resource(R.string.access_err_empty)
            return
        }
        if (cleanItems.map { it.username }.distinct().size != cleanItems.size) {
            errorMsg = UiText.Resource(R.string.access_err_unique_users)
            tabIndex = 1
            return
        }
        if (initial == null && cleanItems.any { it.password.isBlank() }) {
            errorMsg = UiText.Resource(R.string.access_err_user_password)
            tabIndex = 1
            return
        }

        errorMsg = null
        isSaving = true
        scope.launch {
            val res = repository.saveAccessList(
                initial?.id,
                SaveAccessListRequest(
                    name = cleanName,
                    satisfyAny = satisfyAny,
                    passAuth = passAuth,
                    items = cleanItems,
                    clients = cleanClients
                )
            )
            isSaving = false
            res.onSuccess { onBack() }
            res.onFailure {
                errorMsg = UiText.Dynamic(it.message ?: "Failed to save access list")
            }
        }
    }

    FullScreenEditorScaffold(
        title = stringResource(if (initial == null) R.string.access_add else R.string.access_edit),
        isWorking = isSaving,
        actionLabel = stringResource(R.string.common_save),
        onBack = onBack,
        onAction = { submit() }
    ) {
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(stringResource(R.string.common_details)) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text(stringResource(R.string.access_tab_auth_fmt, authItems.size)) }
            )
            Tab(
                selected = tabIndex == 2,
                onClick = { tabIndex = 2 },
                text = { Text(stringResource(R.string.access_tab_rules_fmt, clientRules.size)) }
            )
        }

        when (tabIndex) {
            0 -> {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.access_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LabeledSwitchRow(
                    title = stringResource(R.string.access_satisfy_any),
                    subtitle = stringResource(R.string.access_satisfy_any_desc),
                    checked = satisfyAny,
                    onCheckedChange = { satisfyAny = it }
                )
                LabeledSwitchRow(
                    title = stringResource(R.string.access_pass_auth),
                    subtitle = stringResource(R.string.access_pass_auth_desc),
                    checked = passAuth,
                    onCheckedChange = { passAuth = it }
                )
            }
            1 -> {
                authItems.forEachIndexed { idx, item ->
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    stringResource(R.string.access_user_n_fmt, idx + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { authItems.removeAt(idx) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.common_delete),
                                        tint = StatusError
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = item.username,
                                onValueChange = { authItems[idx] = item.copy(username = it) },
                                label = { Text(stringResource(R.string.access_username)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = item.password,
                                onValueChange = { authItems[idx] = item.copy(password = it) },
                                label = {
                                    Text(
                                        stringResource(
                                            if (item.hint.isNotBlank()) R.string.access_password_keep
                                            else R.string.access_password
                                        )
                                    )
                                },
                                placeholder = {
                                    if (item.hint.isNotBlank()) Text(item.hint)
                                },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { authItems.add(EditableAuthItem("", "")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.access_add_user))
                }
            }
            2 -> {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.access_nginx_note),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                clientRules.forEachIndexed { idx, rule ->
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SingleChoiceSegmentedButtonRow {
                                    listOf(
                                        "allow" to R.string.access_allow,
                                        "deny" to R.string.access_deny
                                    ).forEachIndexed { dirIdx, (dir, labelRes) ->
                                        SegmentedButton(
                                            selected = rule.directive == dir,
                                            onClick = { clientRules[idx] = rule.copy(directive = dir) },
                                            shape = SegmentedButtonDefaults.itemShape(dirIdx, 2)
                                        ) {
                                            Text(stringResource(labelRes))
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { clientRules.removeAt(idx) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.common_delete),
                                        tint = StatusError
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = rule.address,
                                onValueChange = { clientRules[idx] = rule.copy(address = it) },
                                label = { Text(stringResource(R.string.access_ip_label)) },
                                placeholder = { Text("192.168.1.0/24") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { clientRules.add(EditableClientRule("allow", "")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.access_add_rule))
                }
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
