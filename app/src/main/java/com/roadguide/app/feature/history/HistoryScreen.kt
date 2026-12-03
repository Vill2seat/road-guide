package com.roadguide.app.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.ui.components.EmptyState
import com.roadguide.app.core.ui.components.RouteListItem
import com.roadguide.app.core.ui.theme.ErrorPlaceholder
import com.roadguide.app.core.ui.theme.LoadingPlaceholder
import com.roadguide.app.core.ui.theme.RgDimens
import com.roadguide.app.core.ui.theme.RgIcon
import com.roadguide.app.feature.history.viewmodel.HistoryViewModel

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier
) {
    val historyViewModel: HistoryViewModel = hiltViewModel()
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by historyViewModel.uiState.collectAsStateWithLifecycle(lifecycleOwner)
    val reports by historyViewModel.reports.collectAsStateWithLifecycle(lifecycleOwner)

    val screenState = uiState

    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (screenState) {
                ScreenState.Loading -> LoadingPlaceholder(modifier = Modifier.fillMaxSize())
                is ScreenState.Error -> ErrorPlaceholder(
                    message = screenState.message,
                    onRetry = { historyViewModel.loadData() },
                    modifier = Modifier.fillMaxSize()
                )
                is ScreenState.NoNetwork, is ScreenState.NoData, is ScreenState.NoLocation, is ScreenState.StaleData -> {
                    val msg = when (screenState) {
                        is ScreenState.NoNetwork -> screenState.message
                        is ScreenState.NoData -> screenState.message
                        is ScreenState.NoLocation -> screenState.message
                        is ScreenState.StaleData -> screenState.message
                        else -> "Unknown error"
                    }
                    ErrorPlaceholder(
                        message = msg,
                        onRetry = { historyViewModel.loadData() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                ScreenState.Success, ScreenState.Empty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = RgDimens.Space4)
                    ) {
                        Text(
                            text = stringResource(R.string.screen_history),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(RgDimens.Space2))
                        Text(
                            text = stringResource(R.string.history_reports_count, reports.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(RgDimens.Space4))

                        if (reports.isEmpty()) {
                            EmptyState(
                                icon = RgIcon.History,
                                title = stringResource(R.string.history_empty_title),
                                description = stringResource(R.string.history_empty_description),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            reports.forEach { report ->
                                RouteListItem(
                                    route = report,
                                    aqiLabel = "Средний AQI",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(RgDimens.Space3))
                            }
                        }
                    }
                }
            }
        }
    }
}
