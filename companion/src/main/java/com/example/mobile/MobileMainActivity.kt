package com.example.mobile

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobile.ui.CleanCardBg
import com.example.mobile.ui.CleanHairline
import com.example.mobile.ui.CleanObsidian
import com.example.mobile.ui.CleanStatusDot
import com.example.mobile.ui.CleanStudioBackdrop
import com.example.mobile.ui.CleanTextPrimary
import com.example.mobile.ui.CleanTextSecondary
import com.example.mobile.ui.ConnectScreen
import com.example.mobile.ui.RemindersScreen
import com.example.mobile.ui.RemoteVoiceScreen
import com.example.mobile.ui.UpdatesScreen

class MobileMainActivity : ComponentActivity() {

    private val companionViewModel: CompanionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        companionViewModel.handleLaunchTabExtra(
            intent?.getStringExtra(CompanionNotificationHelper.EXTRA_OPEN_TAB)
        )
        setContent {
            IHomeMobileCompanionRoot(viewModel = companionViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        companionViewModel.handleLaunchTabExtra(
            intent.getStringExtra(CompanionNotificationHelper.EXTRA_OPEN_TAB)
        )
    }

    override fun onResume() {
        super.onResume()
        companionViewModel.refreshHardwareAndNetwork()
    }
}

private val CleanMonochromeScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = Color(0xFFD4D4D4),
    onSecondary = Color.Black,
    background = Color(0xFF0A0A0A),
    onBackground = Color.White,
    surface = Color(0xFF141414),
    onSurface = Color.White
)

@Composable
private fun IHomeMobileCompanionRoot(viewModel: CompanionViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CompanionNotificationHelper.canPostNotifications(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    MaterialTheme(colorScheme = CleanMonochromeScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CleanStudioBackdrop)
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    CleanMobileTopBar(
                        isConnected = connectionState.isConnected,
                        onTapConnection = { viewModel.selectTab(CompanionTab.CONNECT) }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = CleanCardBg,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        CompanionTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val activeIcon = when (tab) {
                                CompanionTab.REMOTE -> Icons.Rounded.SettingsRemote
                                CompanionTab.CONNECT -> Icons.Rounded.Devices
                                CompanionTab.UPDATES -> Icons.Rounded.SystemUpdate
                                CompanionTab.REMINDERS -> Icons.Rounded.Alarm
                            }
                            val inactiveIcon = when (tab) {
                                CompanionTab.REMOTE -> Icons.Outlined.SettingsRemote
                                CompanionTab.CONNECT -> Icons.Outlined.Devices
                                CompanionTab.UPDATES -> Icons.Outlined.SystemUpdate
                                CompanionTab.REMINDERS -> Icons.Outlined.Alarm
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) activeIcon else inactiveIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CleanObsidian,
                                    selectedTextColor = Color.White,
                                    indicatorColor = Color.White,
                                    unselectedIconColor = CleanTextSecondary,
                                    unselectedTextColor = CleanTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        CompanionTab.REMOTE -> RemoteVoiceScreen(
                            connectionState = connectionState,
                            voiceState = voiceState,
                            onSelectTransport = viewModel::selectTransport,
                            onSelectLanguage = viewModel::setVoiceLanguage,
                            onStartVoice = { viewModel.voiceManager.startListening() },
                            onStopVoice = { viewModel.voiceManager.stopListening() },
                            onSendVoiceText = { viewModel.sendVoiceTranscriptToTv(it) },
                            onSendCommand = viewModel::sendRemoteCommand,
                            onGoToConnect = { viewModel.selectTab(CompanionTab.CONNECT) }
                        )

                        CompanionTab.CONNECT -> ConnectScreen(
                            state = connectionState,
                            onSelectTransport = viewModel::selectTransport,
                            onScanWifi = viewModel::scanWifiTvs,
                            onSelectDiscoveredDevice = viewModel::selectDiscoveredTv,
                            onUpdateWifiFields = viewModel::updateWifiFields,
                            onConnectWifi = viewModel::connectWifiTv,
                            onUpdateWirelessDebugFields = viewModel::updateWirelessDebugFields,
                            onConnectWirelessDebug = viewModel::connectWirelessDebugTv,
                            onRefreshHardware = viewModel::refreshHardwareAndNetwork,
                            onOpenBluetoothSettings = viewModel::openAndroidBluetoothSettings,
                            onOpenWifiSettings = viewModel::openAndroidWifiSettings
                        )

                        CompanionTab.UPDATES -> UpdatesScreen(
                            updateState = updateState,
                            connectionState = connectionState,
                            onCheckUpdates = { viewModel.checkForTvUpdates(forceNotify = false) },
                            onToggleAutoNotify = viewModel::toggleAutoNotifyUpdates,
                            onSendTestUpdateNotification = viewModel::sendTestUpdateNotification,
                            onPickLocalApk = viewModel::onPickLocalApk,
                            onPushWirelessUpdate = viewModel::pushUpdateOverWirelessDebugging,
                            onStopLanServer = viewModel::stopLanServer,
                            onUpdateFeedUrl = viewModel::updateFeedUrl,
                            onGoToConnect = { viewModel.selectTab(CompanionTab.CONNECT) }
                        )

                        CompanionTab.REMINDERS -> RemindersScreen(
                            reminders = reminders,
                            onAddReminder = viewModel::addReminder,
                            onAddQuickTimer = viewModel::addQuickTimerReminder,
                            onToggleReminder = viewModel::toggleReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onTestReminder = viewModel::testReminderNotification
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        color = Color.Black,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanMobileTopBar(
    isConnected: Boolean,
    onTapConnection: () -> Unit
) {
    Surface(
        color = Color(0xE80A0A0A),
        border = BorderStroke(0.5.dp, CleanHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = CleanTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.companion_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = CleanTextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1A1A1A),
                border = BorderStroke(1.dp, CleanHairline),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onTapConnection)
                    .testTag("topbar_connection_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CleanStatusDot(isLive = isConnected)
                    Text(
                        text = if (isConnected) "TV Online" else "Connect TV",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
