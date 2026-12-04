package pk.lrc.ems.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.PermissionLabels
import pk.lrc.ems.data.PortalUser
import pk.lrc.ems.data.UsersData
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.Avatar
import pk.lrc.ems.ui.components.ConfirmDialog
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.FormPage
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.ListPadding
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.NoAccess
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.SwitchRow
import pk.lrc.ems.ui.components.TopBar
import pk.lrc.ems.ui.theme.Ems

/** Users list is kept here so the edit screen can reuse it without another request. */
private var lastUsers: UsersData? = null

private fun initials(name: String) =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "U" }

@Composable
fun UsersScreen() {
    val app = app()
    if (!app.can("users")) { NoAccess("Users"); return }
    var data by remember { mutableStateOf(lastUsers) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        error = null
        try { val d = Api.users(); lastUsers = d; data = d } catch (e: Exception) { error = e.message }
    }

    Box(Modifier.fillMaxSize().background(Ems.Bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Users & permissions", data?.let { "${it.users.size} users" } ?: "")
            val d = data
            when {
                error != null && d == null -> ErrorState(error ?: "") { reload++ }
                d == null -> LoadingBlock()
                d.users.isEmpty() -> EmptyState(Icons.Rounded.SupervisorAccount, "No users")
                else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("admin and farhan always have full access. New users start with no access until you tick their permissions.", color = Ems.Muted, fontSize = 12.sp)
                    }
                    items(d.users, key = { it.id }) { u -> UserRow(u) { if (u.editable) app.open(Screen.UserEdit(u.id)) } }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { app.open(Screen.UserEdit(null)) },
            icon = { Icon(Icons.Rounded.PersonAdd, null) },
            text = { Text("New user", fontWeight = FontWeight.Bold) },
            containerColor = Ems.Blue, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(18.dp),
        )
    }
}

@Composable
private fun UserRow(u: PortalUser, onClick: () -> Unit) {
    EmsCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(initials(u.fullname), size = 46.dp, fontSize = 16)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.fullname + if (u.isMe) "  (you)" else "", fontWeight = FontWeight.Bold, color = Ems.Ink, maxLines = 1)
                Text("@${u.username}", color = Ems.Muted, fontSize = 12.sp)
            }
            if (!u.active) Pill("Disabled", Ems.Muted, Color(0xFFEEF1F6))
        }
        Spacer(Modifier.height(10.dp))
        when {
            u.superAdmin -> Pill("Full access", Ems.Violet, Ems.VioletSoft)
            u.permissions.isEmpty() -> Pill("No access yet", Ems.Red, Ems.RedSoft)
            else -> Text(u.permissions.joinToString(" · ") { PermissionLabels[it] ?: it }, color = Ems.Ink2, fontSize = 12.sp, maxLines = 2)
        }
    }
}

@Composable
fun UserEditScreen(id: Int?) {
    val app = app()
    if (!app.can("users")) { NoAccess("User"); return }
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf(lastUsers) }
    var initialized by remember { mutableStateOf(false) }

    var fullname by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var superAdmin by remember { mutableStateOf(false) }
    val perms = remember { mutableStateListOf<String>() }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (data == null) try { val d = Api.users(); lastUsers = d; data = d } catch (e: Exception) { error = e.message }
    }
    val d = data
    val existing = d?.users?.firstOrNull { it.id == id }
    LaunchedEffect(d) {
        if (d != null && !initialized) {
            existing?.let { u ->
                fullname = u.fullname; username = u.username; email = u.email; active = u.active; superAdmin = u.superAdmin
                perms.clear(); if (!u.superAdmin) perms.addAll(u.permissions)
            }
            initialized = true
        }
    }
    if (d == null || !initialized) { Column(Modifier.fillMaxSize().background(Ems.Bg)) { TopBar("User"); if (error != null) ErrorState(error ?: "") else LoadingBlock() }; return }

    val fixed = existing?.fixed == true
    val isMe = existing?.isMe == true

    fun save() {
        if (fullname.isBlank() || username.isBlank()) { error = "Full name and username are required."; return }
        if (id == null && password.length < 6) { error = "Password must be at least 6 characters."; return }
        saving = true; error = null
        scope.launch {
            try {
                val msg = Api.saveUser(id, fullname.trim(), username.trim(), email.trim(), password, active, superAdmin, perms.toList())
                lastUsers = null
                app.showMessage(msg)
                app.nav.back()
            } catch (e: Exception) { error = e.message } finally { saving = false }
        }
    }

    FormPage(
        title = if (id == null) "New user" else (existing?.fullname ?: "Edit user"),
        subtitle = if (id == null) "Choose what this user can open" else "@${existing?.username ?: ""}",
        bottom = { GradientButton(if (id == null) "Create user" else "Save changes", onClick = { save() }, loading = saving, icon = Icons.Rounded.Check, modifier = Modifier.fillMaxWidth()) },
    ) {
        if (error != null) MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline)
        EmsCard {
            Text("Account", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            EmsTextField(fullname, { fullname = it }, "Full name", leading = Icons.Rounded.Person)
            Spacer(Modifier.height(10.dp))
            EmsTextField(username, { username = it.trim() }, "Username", leading = Icons.Rounded.AlternateEmail, enabled = !fixed)
            Spacer(Modifier.height(10.dp))
            EmsTextField(email, { email = it }, "Email (optional)", leading = Icons.Rounded.Mail)
            Spacer(Modifier.height(10.dp))
            EmsTextField(password, { password = it }, if (id == null) "Password (min 6)" else "New password (leave empty to keep)", leading = Icons.Rounded.Lock, visualTransformation = PasswordVisualTransformation())
            Spacer(Modifier.height(12.dp))
            SwitchRow("Account active", "Turn off to block login", active, enabled = !fixed && !isMe) { active = it }
        }
        EmsCard {
            Text("Access", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(10.dp))
            if (fixed) {
                Pill("Main account · always full access", Ems.Violet, Ems.VioletSoft)
            } else {
                if (d.canMakeSuper) {
                    SwitchRow("Super Admin - full access", "Can open everything, like admin & farhan", superAdmin, color = Ems.Violet) { superAdmin = it }
                }
                if (!superAdmin) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { perms.clear(); d.catalog.flatMap { it.items }.filter { it.canGrant }.forEach { perms.add(it.key) } }) { Text("Select all") }
                        TextButton(onClick = { perms.clear() }) { Text("Clear") }
                    }
                    d.catalog.forEach { group ->
                        Text(group.label.uppercase(), color = Ems.Muted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                        group.items.forEach { item ->
                            val checked = perms.contains(item.key)
                            val enabled = item.canGrant && !(isMe && !app.user!!.superAdmin)
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = enabled) { if (checked) perms.remove(item.key) else perms.add(item.key) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { c -> if (c) perms.add(item.key) else perms.remove(item.key) }, enabled = enabled,
                                    colors = CheckboxDefaults.colors(checkedColor = Ems.Blue))
                                Column(Modifier.weight(1f)) {
                                    Text(item.label, fontWeight = FontWeight.Bold, color = if (enabled) Ems.Ink else Ems.Muted)
                                    Text(item.description, color = Ems.Muted, fontSize = 12.sp)
                                }
                            }
                        }
                        HorizontalDivider(color = Ems.Line, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        if (existing != null && !fixed && !isMe) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        try { app.showMessage(Api.setUserStatus(existing.id, !existing.active)); lastUsers = null; app.nav.back() } catch (e: Exception) { error = e.message }
                    }
                }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(if (existing.active) "Disable" else "Enable", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Delete, null, tint = Ems.Red); Text(" Delete", color = Ems.Red, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (confirmDelete && existing != null) {
        ConfirmDialog("Delete ${existing.username}?", "This user will not be able to login again.", onConfirm = {
            scope.launch {
                try { app.showMessage(Api.deleteUser(existing.id)); lastUsers = null; app.nav.back() } catch (e: Exception) { error = e.message }
            }
        }, onDismiss = { confirmDelete = false })
    }
}
