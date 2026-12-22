package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.device.DeviceAnalysisReport
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSourceType
import com.example.data.local.ReceiverSettings
import com.example.data.support.DiagnosticShareOption
import com.example.data.support.SupportCategory
import com.example.data.support.SupportRepository
import com.example.data.support.SupportTicket
import com.example.data.support.TicketStatus
import com.example.data.support.attemptAutoGoogleSignIn
import com.example.data.support.isVerifiedDeveloperAdmin
import com.example.data.support.launchInteractiveGoogleSignIn
import com.example.data.support.redactPlaylistUrl
import com.example.data.support.signOutGoogleAccount
import com.example.ui.SupportListUiState
import com.example.ui.SupportViewModel
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

@Composable
fun AboutAndSupportScreen(
    activePlaylist: PlaylistEntity?,
    settings: ReceiverSettings,
    deviceReport: DeviceAnalysisReport?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAuthBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto sign-in once when screen opens if not already signed in
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { user -> currentUser = user },
                onUnauthenticated = {}
            )
        }
    }

    val isAdmin = currentUser.isVerifiedDeveloperAdmin()
    var activeSection by remember(isAdmin) { mutableStateOf(0) } // 0 = About & Feedback, 1 = Developer Inbox

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("about_support_screen"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About & Feedback",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Made by Shoaib Shah • Support & Privacy-First Diagnostics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Developer Hero Card — Shoaib Shah
            item {
                DeveloperHeroCard()
            }

            // Admin Mode Switcher (ONLY visible when verified developer Shoaib Shah signs in)
            if (isAdmin) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiverFocusableCard(
                            onClick = { activeSection = 0 },
                            isSelected = activeSection == 0,
                            shape = CircleShape,
                            minHeight = 48.dp,
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).testTag("tab_about_feedback")
                        ) {
                            Text(
                                text = "Feedback & Info",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (activeSection == 0) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        ReceiverFocusableCard(
                            onClick = { activeSection = 1 },
                            isSelected = activeSection == 1,
                            shape = CircleShape,
                            minHeight = 48.dp,
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).testTag("tab_developer_inbox")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (activeSection == 1) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text(
                                    text = "Developer Inbox",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activeSection == 1) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Auth-gated Cloud Feedback & Troubleshooting
            item {
                val user = currentUser
                if (user == null) {
                    GoogleSignInSupportCard(
                        isLoading = isAuthBusy,
                        errorMessage = authError,
                        onSignInClick = {
                            isAuthBusy = true
                            authError = null
                            launchInteractiveGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = { signedInUser ->
                                    isAuthBusy = false
                                    currentUser = signedInUser
                                },
                                onAuthError = { msg ->
                                    isAuthBusy = false
                                    authError = msg
                                },
                                onAuthCancelled = {
                                    isAuthBusy = false
                                }
                            )
                        }
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        val supportViewModel: SupportViewModel = viewModel(
                            key = "support_$uid",
                            factory = viewModelFactory {
                                initializer {
                                    SupportViewModel(
                                        repository = SupportRepository(context.applicationContext),
                                        currentUserId = uid,
                                        isDeveloperAdmin = user.isVerifiedDeveloperAdmin()
                                    )
                                }
                            }
                        )
                        AuthenticatedSupportContent(
                            user = user,
                            isAdmin = user.isVerifiedDeveloperAdmin(),
                            activeSection = activeSection,
                            supportViewModel = supportViewModel,
                            activePlaylist = activePlaylist,
                            settings = settings,
                            deviceReport = deviceReport,
                            onSignOut = {
                                signOutGoogleAccount(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            }
                        )
                    }
                }
            }

            // Privacy Guarantee Card
            item {
                PrivacyPromiseCard()
            }
        }
    }
}

@Composable
private fun DeveloperHeroCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .size(64.dp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_icon_fg),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Made by Shoaib Shah",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Hi! I'm Shoaib Shah — a new developer trying to make apps that people actually enjoy using. Every feature here was built to keep your TV fast, customizable, and easy to control.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Any feedback, feature ideas, or bug reports are genuinely appreciated!",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun GoogleSignInSupportCard(
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit
) {
    SettingsGroupCard(
        title = "FEEDBACK & STREAM TROUBLESHOOTING",
        subtitle = "Sign in with Google to send feedback directly to Shoaib Shah, share an opt-in stream report for help, or check replies."
    ) {
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Button(
            onClick = onSignInClick,
            enabled = !isLoading,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("google_sign_in_support_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign in with Google")
            }
        }
    }
}

@Composable
private fun AuthenticatedSupportContent(
    user: FirebaseUser,
    isAdmin: Boolean,
    activeSection: Int,
    supportViewModel: SupportViewModel,
    activePlaylist: PlaylistEntity?,
    settings: ReceiverSettings,
    deviceReport: DeviceAnalysisReport?,
    onSignOut: () -> Unit
) {
    val myTicketsState by supportViewModel.myTicketsState.collectAsStateWithLifecycle()
    val adminTicketsState by supportViewModel.adminTicketsState.collectAsStateWithLifecycle()
    val isSubmitting by supportViewModel.isSubmitting.collectAsStateWithLifecycle()
    val statusBanner by supportViewModel.statusBanner.collectAsStateWithLifecycle()
    var localBanner by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Signed-in account bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName?.ifBlank { null } ?: "Signed-in User",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        append(user.email.orEmpty())
                        if (isAdmin) append(" • Developer Admin")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onSignOut,
                modifier = Modifier.height(48.dp).testTag("support_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out")
            }
        }

        val bannerText = localBanner ?: statusBanner
        if (!bannerText.isNullOrBlank()) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        if (isAdmin && activeSection == 1) {
            DeveloperAdminInboxSection(
                ticketsState = adminTicketsState,
                onUpdateTicket = { id, status, note ->
                    localBanner = null
                    supportViewModel.updateTicketAsAdmin(id, status, note)
                },
                onDeleteTicket = { id ->
                    localBanner = null
                    supportViewModel.deleteTicket(id)
                },
                onCopiedMessage = { msg -> localBanner = msg }
            )
        } else {
            FeedbackSubmissionCard(
                activePlaylist = activePlaylist,
                settings = settings,
                deviceReport = deviceReport,
                isSubmitting = isSubmitting,
                onSubmit = { category, message, shareLink, playlistType, diagnosticLink, deviceSummary, onDone ->
                    localBanner = null
                    supportViewModel.submitTicket(
                        category = category,
                        message = message,
                        sharePlaylistDiagnostics = shareLink,
                        playlistType = playlistType,
                        diagnosticLink = diagnosticLink,
                        deviceSummary = deviceSummary,
                        appVersion = BuildConfig.VERSION_NAME,
                        onSuccess = onDone
                    )
                }
            )

            MySubmittedTicketsCard(
                state = myTicketsState,
                onDeleteTicket = { id ->
                    localBanner = null
                    supportViewModel.deleteTicket(id)
                }
            )
        }
    }
}

@Composable
private fun FeedbackSubmissionCard(
    activePlaylist: PlaylistEntity?,
    settings: ReceiverSettings,
    deviceReport: DeviceAnalysisReport?,
    isSubmitting: Boolean,
    onSubmit: (
        category: SupportCategory,
        message: String,
        shareLink: Boolean,
        playlistType: String?,
        diagnosticLink: String?,
        deviceSummary: String?,
        onDone: () -> Unit
    ) -> Unit
) {
    var category by remember { mutableStateOf(SupportCategory.FEEDBACK) }
    var message by remember { mutableStateOf("") }
    var shareOption by remember { mutableStateOf(DiagnosticShareOption.NONE) }

    val activeSourceUrl = remember(activePlaylist) {
        when (activePlaylist?.sourceType) {
            PlaylistSourceType.M3U_URL.name -> activePlaylist.m3uUrl
            PlaylistSourceType.XTREAM.name -> activePlaylist.serverUrl
            PlaylistSourceType.M3U_LOCAL.name -> "Local file: ${activePlaylist.name}"
            else -> activePlaylist?.m3uUrl?.ifBlank { activePlaylist.serverUrl }.orEmpty()
        }
    }
    var customLinkDraft by remember(activeSourceUrl) { mutableStateOf(activeSourceUrl) }

    val deviceSummary = remember(deviceReport, settings.playerEngine, settings.themeStyle) {
        val tier = deviceReport?.tier?.label ?: settings.lastAnalyzedTier
        "$tier • ${settings.playerEngine.displayName} • ${settings.themeStyle.displayName}".take(240)
    }

    val preparedLink = remember(shareOption, customLinkDraft) {
        when (shareOption) {
            DiagnosticShareOption.NONE -> null
            DiagnosticShareOption.REDACTED_HOST -> redactPlaylistUrl(customLinkDraft)
            DiagnosticShareOption.FULL_LINK -> customLinkDraft.trim().take(500)
        }
    }

    SettingsGroupCard(
        title = "SEND FEEDBACK OR GET TROUBLESHOOTING HELP",
        subtitle = "Tell Shoaib what you like, suggest features, or report a playback issue."
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SupportCategory.entries.forEach { cat ->
                val selected = category == cat
                ReceiverFocusableCard(
                    onClick = { category = cat },
                    isSelected = selected,
                    shape = CircleShape,
                    minHeight = 48.dp,
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.testTag("support_cat_${cat.name}")
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = message,
            onValueChange = { if (it.length <= 1500) message = it },
            label = { Text("Your message or issue details") },
            placeholder = { Text("Share feedback, a bug, or which channel/playlist isn't working…") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_message_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "OPTIONAL PLAYLIST TROUBLESHOOTING LINK (OPT-IN ONLY)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DiagnosticShareOption.entries.forEach { opt ->
                val selected = shareOption == opt
                ReceiverFocusableCard(
                    onClick = { shareOption = opt },
                    isSelected = selected,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("share_opt_${opt.name}")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = opt.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (shareOption != DiagnosticShareOption.NONE) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customLinkDraft,
                onValueChange = { customLinkDraft = it },
                label = { Text("M3U or server link to troubleshoot") },
                placeholder = { Text("https://example.com/playlist.m3u") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("support_link_input")
            )
            if (!preparedLink.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Will be shared: $preparedLink",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val share = shareOption != DiagnosticShareOption.NONE && !preparedLink.isNullOrBlank()
                onSubmit(
                    category,
                    message,
                    share,
                    activePlaylist?.sourceType ?: "NONE",
                    preparedLink,
                    deviceSummary
                ) {
                    message = ""
                    shareOption = DiagnosticShareOption.NONE
                }
            },
            enabled = !isSubmitting && message.trim().length >= 3,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("submit_support_ticket_button")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send to Shoaib Shah")
            }
        }
    }
}

@Composable
private fun MySubmittedTicketsCard(
    state: SupportListUiState,
    onDeleteTicket: (String) -> Unit
) {
    SettingsGroupCard(
        title = "YOUR SUBMITTED FEEDBACK & REPLIES",
        subtitle = "Only you and the developer can see your reports. You can delete them anytime."
    ) {
        when (state) {
            is SupportListUiState.Loading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is SupportListUiState.Error -> {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is SupportListUiState.Success -> {
                if (state.tickets.isEmpty()) {
                    Text(
                        text = "You haven't submitted any feedback or support reports yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.tickets.forEach { ticket ->
                            UserTicketRow(ticket = ticket, onDelete = { onDeleteTicket(ticket.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserTicketRow(ticket: SupportTicket, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${ticket.categoryEnum().label} • ${ticket.statusEnum().label}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (ticket.statusEnum() == TicketStatus.RESOLVED) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete your report",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = ticket.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (ticket.adminNote.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Reply from Shoaib Shah:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ticket.adminNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun PrivacyPromiseCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Your Playlists Stay Private",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "LumaTV never collects your M3U links or IPTV credentials in the background. A link is only included if you explicitly choose to share it in a troubleshooting ticket above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
