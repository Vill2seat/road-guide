package com.roadguide.app.feature.dailyreport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.ui.theme.ErrorPlaceholder
import com.roadguide.app.core.ui.theme.LoadingPlaceholder
import com.roadguide.app.core.ui.theme.RgColor
import com.roadguide.app.core.ui.theme.RgDimens
import com.roadguide.app.core.ui.theme.RgIcon
import com.roadguide.app.data.local.entity.DailyReport
import com.roadguide.app.feature.dailyreport.viewmodel.DailyReportViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun DailyReportScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    onOpenPlanner: () -> Unit = {}
) {
    val dailyReportViewModel: DailyReportViewModel = hiltViewModel()
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by dailyReportViewModel.uiState.collectAsStateWithLifecycle(lifecycleOwner)
    val report by dailyReportViewModel.report.collectAsStateWithLifecycle(lifecycleOwner)
    val recentReports by dailyReportViewModel.recentReports.collectAsStateWithLifecycle(lifecycleOwner)
    val selectedDate by dailyReportViewModel.selectedDate.collectAsStateWithLifecycle(lifecycleOwner)
    val displayDate = remember(selectedDate) {
        runCatching {
            LocalDate.parse(selectedDate)
                .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
        }.getOrDefault(selectedDate)
    }

    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { padding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
            when (val state = uiState) {
                ScreenState.Loading -> LoadingPlaceholder(modifier = Modifier.fillMaxSize())
                is ScreenState.Error -> ErrorPlaceholder(
                    message = state.message,
                    onRetry = { dailyReportViewModel.refresh() },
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
                        onRetry = { dailyReportViewModel.refresh() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                ScreenState.Success, ScreenState.Empty -> {
                    val reportValue = report
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(RgDimens.Space4)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                RgIcon.RgIconComposable(
                                    icon = RgIcon.Back,
                                    contentDescription = stringResource(R.string.common_back)
                                )
                            }
                            Text(
                                text = stringResource(R.string.daily_report_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(RgDimens.Space2))
                        Text(
                            text = stringResource(R.string.daily_report_day_label, displayDate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(RgDimens.Space4))

                        if (reportValue == null) {
                            EmptyDailyReportState()
                        } else {
                            ScoreCard(report = reportValue)
                            Spacer(modifier = Modifier.height(RgDimens.Space4))
                            StatisticsCard(report = reportValue)
                            Spacer(modifier = Modifier.height(RgDimens.Space4))
                            ContributorsChartCard(report = reportValue)
                            Spacer(modifier = Modifier.height(RgDimens.Space4))
                            DataQualityCard(report = reportValue)
                            Spacer(modifier = Modifier.height(RgDimens.Space4))
                            RecommendationsCard(report = reportValue)
                            Spacer(modifier = Modifier.height(RgDimens.Space4))
                        }

                        RecentReportsList(
                            reports = recentReports,
                            selectedDate = selectedDate,
                            onSelectDate = dailyReportViewModel::loadReportForDate
                        )
                        Button(
                            onClick = { dailyReportViewModel.refresh() },
                            shape = RoundedCornerShape(RgDimens.RadiusButton),
                            colors = ButtonDefaults.buttonColors(containerColor = RgColor.Primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.daily_report_refresh), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(RgDimens.Space2))
                        Button(
                            onClick = onOpenTimeline,
                            shape = RoundedCornerShape(RgDimens.RadiusButton),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RgColor.PrimaryContainer,
                                contentColor = RgColor.OnSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.tracker_open_timeline))
                        }
                        Button(
                            onClick = onOpenPlanner,
                            shape = RoundedCornerShape(RgDimens.RadiusButton),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RgColor.PrimaryContainer,
                                contentColor = RgColor.OnSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.daily_report_compare_routes))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDailyReportState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RgDimens.EmptyStateMinHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        RgIcon.RgIconComposable(
            icon = RgIcon.Calendar,
            modifier = Modifier.size(RgDimens.IconXLarge)
        )
        Spacer(modifier = Modifier.height(RgDimens.Space3))
        Text(
            text = stringResource(R.string.daily_report_no_exposure_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.daily_report_no_exposure_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScoreCard(report: DailyReport) {
    val scoreColor = scoreColorFor(report.totalScore)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val scoreProgress = if (report.totalScore.isFinite()) {
        report.totalScore.coerceIn(0.0, 100.0).toFloat() / 100f
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = RgDimens.Space3),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(RgDimens.ScoreGaugeSize)) {
                    val strokeWidth = RgDimens.ScoreGaugeStroke.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = 360f * scoreProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${report.totalScore.toInt()}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.daily_report_score_out_of),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.daily_report_score_title),
                style = MaterialTheme.typography.titleMedium,
                color = scoreColor,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(RgDimens.Space2))
            ExposurePill(score = report.totalScore)

            Spacer(modifier = Modifier.height(RgDimens.Space3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                StatChip(
                    label = stringResource(R.string.daily_report_confidence),
                    value = formatDailyPercentage(report.confidence),
                    color = qualityColorFor(report.confidence)
                )
                StatChip(
                    label = stringResource(R.string.daily_report_coverage),
                    value = formatDailyPercentage(report.coverage),
                    color = qualityColorFor(report.coverage)
                )
            }
        }
    }
}

@Composable
private fun DataQualityCard(report: DailyReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4),
            verticalArrangement = Arrangement.spacedBy(RgDimens.Space3)
        ) {
            Text(
                text = stringResource(R.string.daily_report_data_quality),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.daily_report_coverage),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(formatDailyPercentage(report.coverage))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.daily_report_confidence),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(formatDailyPercentage(report.confidence))
            }
            Text(
                stringResource(R.string.daily_report_estimate_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatisticsCard(report: DailyReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Text(
                text = stringResource(R.string.daily_report_stats_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(RgDimens.Space3))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RgDimens.Space2)
            ) {
                StatItem(
                    label = stringResource(R.string.daily_report_distance),
                    value = stringResource(
                        R.string.daily_report_distance_km,
                        report.totalDistanceMeters / 1000.0
                    ),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = stringResource(R.string.daily_report_travel_time),
                    value = formatDuration(report.totalDurationSeconds),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(RgDimens.Space3))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RgDimens.Space2)
            ) {
                StatItem(
                    label = stringResource(R.string.daily_report_places),
                    value = report.visitedPlacesCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = stringResource(R.string.daily_report_coverage),
                    value = formatDailyPercentage(report.coverage),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(RgDimens.Space2))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RgDimens.Space2)
            ) {
                StatItem(
                    label = stringResource(R.string.daily_report_walking),
                    value = formatDuration(report.walkingDurationSeconds),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = stringResource(R.string.daily_report_transport),
                    value = formatDuration(report.transportDurationSeconds),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = stringResource(R.string.daily_report_stationary),
                    value = formatDuration(report.stationaryDurationSeconds),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RecommendationsCard(report: DailyReport) {
    val recommendations = parseRecommendations(report.recommendationsJson)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Text(
                text = stringResource(R.string.daily_report_recommendations_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(RgDimens.Space3))

            if (recommendations.isEmpty()) {
                Text(
                    text = stringResource(R.string.daily_report_recommendations_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    recommendations.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RgIcon.RgIconComposable(
                                icon = RgIcon.Info,
                                modifier = Modifier.size(RgDimens.IconMedium)
                            )
                            Spacer(modifier = Modifier.width(RgDimens.Space2))
                            Text(
                                text = rec,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(RgDimens.Space2))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentReportsList(
    reports: List<DailyReport>,
    selectedDate: String,
    onSelectDate: (String) -> Unit
) {
    if (reports.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.daily_report_recent_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = RgDimens.Space2)
        )

        reports.forEach { report ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = RgDimens.Space1),
                onClick = { onSelectDate(report.date) },
                colors = CardDefaults.cardColors(
                    containerColor = if (report.date == selectedDate) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(RgDimens.Space2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = report.date,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.daily_report_score_value,
                                report.totalScore.toInt()
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = scoreColorFor(report.totalScore)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = stringResource(
                            R.string.daily_report_distance_km,
                            report.totalDistanceMeters / 1000.0
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            }
        }
    }
}

@Composable
private fun ExposurePill(score: Double) {
    val band = exposureScoreBand(score)
    val label = when (band) {
        ExposureScoreBand.LOW -> stringResource(R.string.aqi_band_good)
        ExposureScoreBand.MODERATE -> stringResource(R.string.aqi_band_moderate)
        ExposureScoreBand.HIGH -> stringResource(R.string.aqi_band_high)
        ExposureScoreBand.VERY_HIGH -> stringResource(R.string.aqi_band_very_high)
    }
    Card(
        shape = RoundedCornerShape(RgDimens.ExposurePillRadius),
        colors = CardDefaults.cardColors(containerColor = RgColor.WarningContainer)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = RgColor.OnSurface,
            modifier = Modifier
                .heightIn(min = RgDimens.ExposurePillHeight)
                .padding(horizontal = RgDimens.Space4, vertical = RgDimens.Space1)
        )
    }
}

@Composable
private fun ContributorsChartCard(report: DailyReport) {
    val data = remember(report.topContributorsJson) {
        parseTopContributors(report.topContributorsJson)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(RgDimens.Space4)) {
            Text(
                text = stringResource(R.string.daily_report_stats_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(RgDimens.Space3))
            if (data.isEmpty()) {
                Text(
                    text = stringResource(R.string.daily_report_recommendations_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ExposureBarChart(data)
            }
        }
    }
}

@Composable
private fun ExposureBarChart(data: List<ChartDatum>) {
    val maxScore = (data.maxOfOrNull { it.score } ?: 0.0).coerceAtLeast(1.0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RgDimens.ChartHeight),
        horizontalArrangement = Arrangement.spacedBy(RgDimens.ChartBarGap),
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { datum ->
            val fraction = (datum.score / maxScore).toFloat().coerceIn(0.08f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(RgDimens.ChartBarRadius))
                    .background(chartColorFor(datum.score))
            )
        }
    }
}

private data class ChartDatum(val label: String, val score: Double)

private fun parseTopContributors(json: String): List<ChartDatum> {
    val trimmed = json.trim()
    if (trimmed == "[]" || trimmed.isEmpty()) return emptyList()
    val labelRegex = Regex("\"label\"\\s*:\\s*\"([^\"]*)\"")
    val scoreRegex = Regex("\"score\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")
    val labels = labelRegex.findAll(trimmed).map { it.groupValues[1] }.toList()
    val scores = scoreRegex.findAll(trimmed)
        .map { it.groupValues[1].toDoubleOrNull() ?: 0.0 }
        .toList()
    return scores.indices.map { index ->
        ChartDatum(label = labels.getOrElse(index) { "" }, score = scores[index])
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
        Spacer(modifier = Modifier.height(RgDimens.Space1))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(RgDimens.Space1))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    return stringResource(R.string.daily_report_minutes, minutes)
}

private fun chartColorFor(score: Double): Color {
    return when (exposureScoreBand(score)) {
        ExposureScoreBand.LOW -> RgColor.PrimaryBrand
        ExposureScoreBand.MODERATE -> RgColor.ChartTeal
        ExposureScoreBand.HIGH -> RgColor.ChartAmber
        ExposureScoreBand.VERY_HIGH -> RgColor.ExposureHigh
    }
}

private fun scoreColorFor(score: Double): Color {
    return when (exposureScoreBand(score)) {
        ExposureScoreBand.LOW -> RgColor.ExposureGood
        ExposureScoreBand.MODERATE -> RgColor.ExposureModerate
        ExposureScoreBand.HIGH -> RgColor.ExposureHigh
        ExposureScoreBand.VERY_HIGH -> RgColor.ExposureVeryHigh
    }
}

private fun qualityColorFor(value: Double): Color {
    return when (dataQualityBand(value)) {
        DataQualityBand.HIGH -> RgColor.ExposureGood
        DataQualityBand.MODERATE -> RgColor.ExposureModerate
        DataQualityBand.LOW -> RgColor.ExposureHigh
        DataQualityBand.VERY_LOW -> RgColor.ExposureVeryHigh
    }
}

private fun parseRecommendations(json: String): List<String> {
    val trimmed = json.trim()
    if (trimmed == "[]" || trimmed.isEmpty()) return emptyList()
    val content = trimmed.removeSurrounding("[", "]")
    return content.split(",").map { it.trim().removeSurrounding("\"", "\"") }.filter { it.isNotEmpty() }
}
