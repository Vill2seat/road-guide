package com.roadguide.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.ui.theme.ErrorPlaceholder
import com.roadguide.app.core.ui.theme.LoadingPlaceholder
import com.roadguide.app.core.ui.theme.RgColor
import com.roadguide.app.core.ui.theme.RgDimens
import com.roadguide.app.core.ui.theme.RgIcon
import com.roadguide.app.domain.model.TrackingSettingsState
import com.roadguide.app.feature.profile.viewmodel.ProfileViewModel

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {}
) {
    val profileViewModel: ProfileViewModel = hiltViewModel()
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by profileViewModel.uiState.collectAsStateWithLifecycle(lifecycleOwner)
    val trackingSettings by profileViewModel.trackingSettings.collectAsStateWithLifecycle(lifecycleOwner)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RgColor.Background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {
                ScreenState.Loading -> LoadingPlaceholder(Modifier.fillMaxSize())
                is ScreenState.Error -> ErrorPlaceholder(
                    message = state.message,
                    onRetry = profileViewModel::loadSettings,
                    modifier = Modifier.fillMaxSize()
                )
                is ScreenState.NoNetwork, is ScreenState.NoData, is ScreenState.NoLocation, is ScreenState.StaleData -> {
                    val msg = when (state) {
                        is ScreenState.NoNetwork -> state.message
                        is ScreenState.NoData -> state.message
                        is ScreenState.NoLocation -> state.message
                        is ScreenState.StaleData -> state.message
                        else -> "Unknown error"
                    }
                    ErrorPlaceholder(
                        message = msg,
                        onRetry = profileViewModel::loadSettings,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                ScreenState.Success, ScreenState.Empty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = RgDimens.Space4, vertical = RgDimens.Space4),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(RgDimens.Space3)
                    ) {
                        Text(
                            text = stringResource(R.string.nav_profile),
                            style = MaterialTheme.typography.headlineSmall,
                            color = RgColor.OnBackground,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(RgDimens.Space2))

                        // Local profile card
                        ProfileHeaderCard(settings = trackingSettings)

                        // Tracking toggle card
                        TrackingToggleCard(
                            settings = trackingSettings,
                            onTrackingToggle = { profileViewModel.toggleTracking(it) }
                        )

                        // Settings link
                        ProfileLinkCard(
                            icon = RgIcon.Settings,
                            title = stringResource(R.string.nav_settings),
                            onClick = onOpenSettings
                        )

                        // Privacy link
                        ProfileLinkCard(
                            icon = RgIcon.Shield,
                            title = stringResource(R.string.profile_privacy_data),
                            onClick = { }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeaderCard(settings: TrackingSettingsState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RgDimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = RgColor.PrimaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = RgDimens.Elevation1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(RgDimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RgDimens.Space3)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color = RgColor.Surface),
                contentAlignment = Alignment.Center
            ) {
                RgIcon.RgIconComposable(
                    icon = RgIcon.User,
                    contentDescription = null
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.profile_local_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = RgColor.OnSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.profile_units, settings.units),
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColor.OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TrackingToggleCard(
    settings: TrackingSettingsState,
    onTrackingToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RgDimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = RgColor.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = RgDimens.Elevation1)
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_tracking),
                    style = MaterialTheme.typography.titleSmall,
                    color = RgColor.OnSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = settings.trackingEnabled,
                    onCheckedChange = onTrackingToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RgColor.Primary,
                        checkedTrackColor = RgColor.PrimaryContainer,
                        uncheckedThumbColor = RgColor.OnSurfaceVariant,
                        uncheckedTrackColor = RgColor.SurfaceVariant
                    )
                )
            }
            Text(
                text = stringResource(R.string.profile_interval, settings.intervalSeconds),
                style = MaterialTheme.typography.bodySmall,
                color = RgColor.OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileLinkCard(
    icon: RgIcon.IconData,
    title: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RgDimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = RgColor.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = RgDimens.Elevation1),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(RgDimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RgDimens.Space3)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(color = RgColor.PrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    RgIcon.RgIconComposable(
                        icon = icon,
                        contentDescription = null
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = RgColor.OnSurface
                )
            }
            RgIcon.RgIconComposable(
                icon = RgIcon.ChevronRight,
                contentDescription = null
            )
        }
    }
}
