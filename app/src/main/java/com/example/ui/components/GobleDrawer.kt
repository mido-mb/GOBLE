package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import com.example.R
import com.example.data.local.SessionEntity
import com.example.domain.model.ChatSection
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.IbmPlexArabicFontFamily
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback

@Composable
fun GobleModalDrawer(
    drawerWidth: Dp,
    userName: String,
    currentRoute: String,
    groupedSessions: Map<ChatSection, List<SessionEntity>>,
    activeSessionId: Long?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNewChat: (temporary: Boolean) -> Unit,
    onOpenSession: (Long) -> Unit,
    onTogglePin: (SessionEntity) -> Unit,
    onRequestRename: (SessionEntity) -> Unit,
    onRequestDelete: (SessionEntity) -> Unit,
) {
    val tokens = LocalGobleColors.current
    ModalDrawerSheet(
        modifier = Modifier.width(drawerWidth),
        drawerContainerColor = tokens.surface,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        GobleDrawerBody(
            userName = userName,
            currentRoute = currentRoute,
            groupedSessions = groupedSessions,
            activeSessionId = activeSessionId,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onNavigate = onNavigate,
            onNewChat = onNewChat,
            onOpenSession = onOpenSession,
            onTogglePin = onTogglePin,
            onRequestRename = onRequestRename,
            onRequestDelete = onRequestDelete,
        )
    }
}

@Composable
fun GoblePermanentDrawer(
    userName: String,
    currentRoute: String,
    groupedSessions: Map<ChatSection, List<SessionEntity>>,
    activeSessionId: Long?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNewChat: (temporary: Boolean) -> Unit,
    onOpenSession: (Long) -> Unit,
    onTogglePin: (SessionEntity) -> Unit,
    onRequestRename: (SessionEntity) -> Unit,
    onRequestDelete: (SessionEntity) -> Unit,
) {
    val tokens = LocalGobleColors.current
    PermanentDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = tokens.surface,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        GobleDrawerBody(
            userName = userName,
            currentRoute = currentRoute,
            groupedSessions = groupedSessions,
            activeSessionId = activeSessionId,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onNavigate = onNavigate,
            onNewChat = onNewChat,
            onOpenSession = onOpenSession,
            onTogglePin = onTogglePin,
            onRequestRename = onRequestRename,
            onRequestDelete = onRequestDelete,
        )
    }
}

@Composable
private fun GobleDrawerBody(
    userName: String,
    currentRoute: String,
    groupedSessions: Map<ChatSection, List<SessionEntity>>,
    activeSessionId: Long?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNewChat: (temporary: Boolean) -> Unit,
    onOpenSession: (Long) -> Unit,
    onTogglePin: (SessionEntity) -> Unit,
    onRequestRename: (SessionEntity) -> Unit,
    onRequestDelete: (SessionEntity) -> Unit,
) {
    val colors = LocalGobleColors.current

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GobleLogoMark(size = 28.dp)
            Text(
                text = stringResource(R.string.brand_name),
                fontFamily = IbmPlexArabicFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Primary Actions: New Chat & Temporary Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .goblePressScale()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onNewChat(false) }
                    .testTag("drawer_new_chat"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.drawer_new_chat),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onNewChat(true) }
                    .testTag("drawer_temp_chat"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.drawer_temporary_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Drawer Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.drawer_search_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = colors.cardBorder,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                DrawerNavRow(Icons.Rounded.Home, stringResource(R.string.nav_home), currentRoute == "home") {
                    onNavigate("home")
                }
                DrawerNavRow(Icons.Rounded.Code, stringResource(R.string.nav_artifacts), currentRoute == "artifacts") {
                    onNavigate("artifacts")
                }
                DrawerNavRow(Icons.Rounded.Folder, stringResource(R.string.nav_projects), currentRoute == "projects") {
                    onNavigate("projects")
                }
                DrawerNavRow(Icons.Rounded.SmartToy, stringResource(R.string.nav_assistants), currentRoute == "assistants") {
                    onNavigate("assistants")
                }
                DrawerNavRow(Icons.Rounded.Psychology, stringResource(R.string.nav_memory), currentRoute == "memory") {
                    onNavigate("memory")
                }
                DrawerNavRow(Icons.Rounded.Bookmark, stringResource(R.string.nav_saved), currentRoute == "saved") {
                    onNavigate("saved")
                }
                DrawerNavRow(Icons.Rounded.AutoAwesome, stringResource(R.string.nav_tools), currentRoute == "tools") {
                    onNavigate("tools")
                }
            }

            item {
                HorizontalDivider(
                    color = colors.cardBorder,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
                Text(
                    text = stringResource(R.string.drawer_section_chats),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            if (groupedSessions.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isBlank()) stringResource(R.string.drawer_empty_chats)
                        else stringResource(R.string.drawer_no_results),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            } else {
                groupedSessions.forEach { (section, list) ->
                    item(key = "sec_${section.name}") {
                        val labelRes = when (section) {
                            ChatSection.PINNED -> R.string.drawer_pinned
                            ChatSection.TODAY -> R.string.drawer_today
                            ChatSection.YESTERDAY -> R.string.drawer_yesterday
                            ChatSection.EARLIER -> R.string.drawer_earlier
                        }
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    items(list, key = { it.id }) { session ->
                        SwipeableSessionDrawerRow(
                            session = session,
                            selected = currentRoute == "chat" && session.id == activeSessionId,
                            onClick = { onOpenSession(session.id) },
                            onTogglePin = { onTogglePin(session) },
                            onRename = { onRequestRename(session) },
                            onDelete = { onRequestDelete(session) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = colors.cardBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable { onNavigate("settings") }
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag("drawer_settings"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userName.ifBlank { "الملف الشخصي" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(R.string.footer_signature),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.textSecondary.copy(alpha = 0.65f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 0.dp, bottom = 10.dp)
                .testTag("drawer_footer_signature"),
        )
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else ColorTransparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ColorTransparent = androidx.compose.ui.graphics.Color.Transparent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableSessionDrawerRow(
    session: SessionEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                feedback.perform(GobleFeedbackEvent.DELETE)
                onDelete()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.error.copy(alpha = 0.14f))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = tokens.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) {
        SessionDrawerRow(
            session = session,
            selected = selected,
            onClick = onClick,
            onTogglePin = onTogglePin,
            onRename = onRename,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun SessionDrawerRow(
    session: SessionEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (session.isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(14.dp),
            )
        }
        Text(
            text = session.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (session.isPinned) R.string.action_unpin else R.string.action_pin)) },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = { menuOpen = false; onTogglePin() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_rename)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onRename() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}
