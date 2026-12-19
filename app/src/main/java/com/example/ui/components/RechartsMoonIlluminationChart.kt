package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.utils.HijriAstronomyCalculator
import com.example.utils.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Data model for a single day in the 30-day moon illumination forecast.
 */
data class MoonIlluminationPoint(
    val dayOffset: Int,
    val dateLabel: String,
    val fullDateLabel: String,
    val dayOfWeek: String,
    val hijriLabel: String,
    val illumination: Double,
    val moonAgeHours: Double,
    val phaseName: String,
    val phaseEmoji: String,
    val intensityCategory: String,
    val stargazingQuality: String,
    val isKeyPhase: Boolean,
    val keyPhaseTitle: String?
)

enum class ChartVisualizationMode(val title: String, val subtitle: String) {
    RECHARTS("Recharts", "React Area Line"),
    D3_SVG("D3.js", "Pure D3 SVG Curve"),
    NATIVE_CANVAS("Native Compose", "100% Offline Canvas")
}

/**
 * Computes 30 days of high-precision predicted moonlight intensity and illumination percentage data.
 */
fun generate30DayIlluminationData(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    latitude: Double,
    longitude: Double
): List<MoonIlluminationPoint> {
    val calendar = Calendar.getInstance()
    calendar.set(selectedYear, selectedMonth - 1, selectedDay)
    val list = mutableListOf<MoonIlluminationPoint>()

    val sdfShort = SimpleDateFormat("MMM dd", Locale.US)
    val sdfFull = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US)
    val sdfDay = SimpleDateFormat("EEE", Locale.US)

    for (i in 0 until 30) {
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)

        val hDate = HijriAstronomyCalculator.getTabularHijriDate(y, m, d)
        val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(y, m, d, latitude, longitude)

        val dateLabel = sdfShort.format(calendar.time)
        val fullDateLabel = sdfFull.format(calendar.time)
        val dayOfWeek = sdfDay.format(calendar.time)
        val monthName = HijriAstronomyCalculator.HIJRI_MONTHS.getOrNull(hDate.month - 1) ?: ""
        val hijriLabel = "${hDate.day} $monthName ${hDate.year} AH"

        val illum = pos.illumination.coerceIn(0.0, 100.0)
        val ageHours = pos.moonAgeHours
        val ageDays = ageHours / 24.0

        // Determine moon phase name and emoji
        val (phaseName, phaseEmoji, isKeyPhase, keyPhaseTitle) = when {
            ageDays < 1.0 || illum < 1.0 -> Quad("New Moon", "🌑", true, "New Moon Conjunction")
            ageDays in 1.0..6.5 -> Quad("Waxing Crescent", "🌒", false, null)
            ageDays in 6.5..8.5 || (illum in 45.0..55.0 && ageDays < 12.0) -> Quad("First Quarter", "🌓", true, "First Quarter (50%)")
            ageDays in 8.5..13.5 -> Quad("Waxing Gibbous", "🌔", false, null)
            ageDays in 13.5..16.5 || illum >= 97.0 -> Quad("Full Moon", "🌕", true, "Full Moon Peak (100%)")
            ageDays in 16.5..21.0 -> Quad("Waning Gibbous", "🌖", false, null)
            ageDays in 21.0..23.5 || (illum in 45.0..55.0 && ageDays >= 17.0) -> Quad("Third Quarter", "🌗", true, "Third Quarter (50%)")
            else -> Quad("Waning Crescent", "🌘", false, null)
        }

        // Moonlight intensity category & stargazing rating
        val (category, stargazing) = when {
            illum < 5.0 -> Pair("Pitch Dark Sky (<5%)", "⭐⭐⭐⭐⭐ Exceptional (Dark Sky)")
            illum < 20.0 -> Pair("Faint Moonlight (5-20%)", "⭐⭐⭐⭐ Great Stargazing")
            illum < 50.0 -> Pair("Moderate Moonlight (20-50%)", "⭐⭐⭐ Fair Visibility")
            illum < 80.0 -> Pair("Bright Gibbous Glow (50-80%)", "⭐⭐ Reduced Contrast")
            else -> Pair("Peak Moonlight Intensity (>80%)", "⭐ Night Sky Washed Out")
        }

        list.add(
            MoonIlluminationPoint(
                dayOffset = i,
                dateLabel = dateLabel,
                fullDateLabel = fullDateLabel,
                dayOfWeek = dayOfWeek,
                hijriLabel = hijriLabel,
                illumination = illum,
                moonAgeHours = ageHours,
                phaseName = phaseName,
                phaseEmoji = phaseEmoji,
                intensityCategory = category,
                stargazingQuality = stargazing,
                isKeyPhase = isKeyPhase,
                keyPhaseTitle = keyPhaseTitle
            )
        )
        calendar.add(Calendar.DAY_OF_MONTH, 1)
    }

    return list
}

private data class Quad(val first: String, val second: String, val third: Boolean, val fourth: String?)

/**
 * 30-Day Predicted Moonlight Intensity (Illumination Percentage) Line Graph Visualizer.
 * Supports D3.js SVG, React Recharts, and Jetpack Compose Native Canvas rendering modes.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RechartsMoonIlluminationChart(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    latitude: Double,
    longitude: Double,
    selectedLanguage: TranslationHelper.Language,
    modifier: Modifier = Modifier
) {
    var visualMode by remember { mutableStateOf(ChartVisualizationMode.NATIVE_CANVAS) }

    val dataPoints = remember(selectedYear, selectedMonth, selectedDay, latitude, longitude) {
        generate30DayIlluminationData(selectedYear, selectedMonth, selectedDay, latitude, longitude)
    }

    // Summary statistics
    val maxPoint = remember(dataPoints) { dataPoints.maxByOrNull { it.illumination } ?: dataPoints.first() }
    val minPoint = remember(dataPoints) { dataPoints.minByOrNull { it.illumination } ?: dataPoints.first() }
    val avgIllumination = remember(dataPoints) {
        if (dataPoints.isNotEmpty()) dataPoints.map { it.illumination }.average() else 0.0
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_moon_illumination_container")
    ) {
        // Mode Selector Bar (Recharts, D3.js, Native Canvas)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoGraph,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "30-Day Moonlight Intensity Trend",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Mode Selector Segmented Controls
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ChartVisualizationMode.values().forEach { mode ->
                        val isSelected = visualMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .clickable { visualMode = mode }
                                .testTag("chart_mode_${mode.name}")
                        ) {
                            Text(
                                text = mode.title,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Summary Metric Highlight Tiles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Peak Illumination Tile
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌕", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Peak Illumination",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format(Locale.US, "%.1f", maxPoint.illumination)}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFBBF24)
                    )
                    Text(
                        text = maxPoint.dateLabel,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Darkest Sky Tile
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌑", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Darkest Sky",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format(Locale.US, "%.1f", minPoint.illumination)}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF38BDF8)
                    )
                    Text(
                        text = minPoint.dateLabel,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Average Intensity Tile
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌓", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "30-Day Mean",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format(Locale.US, "%.1f", avgIllumination)}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "30 Days Span",
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Graph Visualization Component
        when (visualMode) {
            ChartVisualizationMode.RECHARTS -> {
                RechartsWebIlluminationVisualizer(dataPoints = dataPoints)
            }
            ChartVisualizationMode.D3_SVG -> {
                D3SvgMoonlightLineVisualizer(dataPoints = dataPoints)
            }
            ChartVisualizationMode.NATIVE_CANVAS -> {
                NativeMoonIlluminationCanvasChart(dataPoints = dataPoints)
            }
        }
    }
}

/**
 * Interactive React + Recharts Area/Line Graph implementation inside Android WebView.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RechartsWebIlluminationVisualizer(
    dataPoints: List<MoonIlluminationPoint>,
    modifier: Modifier = Modifier
) {
    val chartDataJson = remember(dataPoints) {
        val items = dataPoints.map { pt ->
            """
            {
                "dayOffset": ${pt.dayOffset},
                "date": ${org.json.JSONObject.quote(pt.dateLabel)},
                "fullDate": ${org.json.JSONObject.quote(pt.fullDateLabel)},
                "hijri": ${org.json.JSONObject.quote(pt.hijriLabel)},
                "illumination": ${String.format(Locale.US, "%.2f", pt.illumination)},
                "phaseName": ${org.json.JSONObject.quote(pt.phaseName)},
                "phaseEmoji": ${org.json.JSONObject.quote(pt.phaseEmoji)},
                "category": ${org.json.JSONObject.quote(pt.intensityCategory)},
                "stargazing": ${org.json.JSONObject.quote(pt.stargazingQuality)},
                "isKeyPhase": ${pt.isKeyPhase},
                "keyTitle": ${org.json.JSONObject.quote(pt.keyPhaseTitle ?: "")}
            }
            """.trimIndent()
        }
        "[" + items.joinToString(",") + "]"
    }

    val htmlContent = remember(chartDataJson) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                * {
                    box-sizing: border-box;
                    margin: 0;
                    padding: 0;
                    -webkit-user-select: none;
                    user-select: none;
                }
                body, html {
                    width: 100%;
                    height: 100%;
                    background: transparent;
                    background-color: #070913;
                    color: #E2E8F0;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                    overflow: hidden;
                }
                #root {
                    width: 100%;
                    height: 100%;
                }
                .custom-tooltip {
                    background: rgba(10, 15, 30, 0.95);
                    border: 1px solid rgba(56, 189, 248, 0.6);
                    border-radius: 10px;
                    padding: 8px 12px;
                    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.6);
                    font-size: 11px;
                    line-height: 1.4;
                    backdrop-filter: blur(8px);
                }
                .tooltip-date {
                    font-weight: 700;
                    color: #38BDF8;
                    font-size: 11.5px;
                }
                .tooltip-hijri {
                    color: #FBBF24;
                    font-size: 10px;
                    font-weight: 600;
                    margin-bottom: 4px;
                }
                .tooltip-phase {
                    color: #FFFFFF;
                    font-weight: 600;
                    margin-bottom: 2px;
                }
                .tooltip-value {
                    color: #38BDF8;
                    font-weight: 800;
                    font-size: 12px;
                }
                .tooltip-stargazing {
                    color: #A5B4FC;
                    font-size: 9.5px;
                    margin-top: 3px;
                }
            </style>
            <!-- React 18 & ReactDOM -->
            <script src="https://unpkg.com/react@18/umd/react.production.min.js" crossorigin></script>
            <script src="https://unpkg.com/react-dom@18/umd/react-dom.production.min.js" crossorigin></script>
            <script src="https://unpkg.com/prop-types@15.8.1/prop-types.min.js" crossorigin></script>
            <script src="https://unpkg.com/recharts@2.12.7/umd/Recharts.js" crossorigin></script>
            <script src="https://unpkg.com/@babel/standalone@7.24.7/babel.min.js" crossorigin></script>
        </head>
        <body>
            <div id="root"></div>

            <script type="text/babel">
                const { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, ReferenceLine } = Recharts;

                const data = $chartDataJson;

                const CustomTooltip = ({ active, payload }) => {
                    if (active && payload && payload.length) {
                        const item = payload[0].payload;
                        return (
                            <div className="custom-tooltip">
                                <div className="tooltip-date">{item.phaseEmoji} {item.date} ({item.fullDate.split(',')[0]})</div>
                                <div className="tooltip-hijri">{item.hijri}</div>
                                <div className="tooltip-phase">{item.phaseName}</div>
                                <div>Moonlight: <span className="tooltip-value">{item.illumination}%</span></div>
                                <div className="tooltip-stargazing">{item.stargazing}</div>
                            </div>
                        );
                    }
                    return null;
                };

                const App = () => {
                    return (
                        <div style={{ width: '100%', height: '100%', padding: '6px 4px 6px 0px' }}>
                            <ResponsiveContainer width="100%" height="95%">
                                <AreaChart
                                    data={data}
                                    margin={{ top: 8, right: 12, left: -22, bottom: 0 }}
                                >
                                    <defs>
                                        <linearGradient id="moonGlow" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="0%" stopColor="#38BDF8" stopOpacity={0.65}/>
                                            <stop offset="50%" stopColor="#818CF8" stopOpacity={0.25}/>
                                            <stop offset="100%" stopColor="#0B0A16" stopOpacity={0.0}/>
                                        </linearGradient>
                                    </defs>
                                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(255, 255, 255, 0.08)" vertical={false} />
                                    
                                    {/* 50% & 100% Reference Lines */}
                                    <ReferenceLine y={50} stroke="rgba(165, 180, 252, 0.25)" strokeDasharray="4 4" />
                                    <ReferenceLine y={100} stroke="rgba(251, 191, 36, 0.3)" strokeDasharray="2 2" />

                                    <XAxis 
                                        dataKey="date" 
                                        stroke="#94A3B8" 
                                        fontSize={9.5}
                                        tickLine={false}
                                        axisLine={{ stroke: 'rgba(255, 255, 255, 0.15)' }}
                                        interval={4}
                                    />
                                    <YAxis 
                                        stroke="#94A3B8" 
                                        fontSize={9.5}
                                        tickLine={false}
                                        axisLine={false}
                                        domain={[0, 100]}
                                        ticks={[0, 25, 50, 75, 100]}
                                        tickFormatter={(val) => val + '%'}
                                    />
                                    <Tooltip content={<CustomTooltip />} />
                                    <Area 
                                        type="monotone" 
                                        dataKey="illumination" 
                                        stroke="#38BDF8" 
                                        strokeWidth={2.5}
                                        fillOpacity={1} 
                                        fill="url(#moonGlow)" 
                                        dot={(props) => {
                                            const { cx, cy, payload } = props;
                                            if (payload.isKeyPhase) {
                                                return (
                                                    <circle 
                                                        key={`dot-` + payload.dayOffset}
                                                        cx={cx} 
                                                        cy={cy} 
                                                        r={4.5} 
                                                        fill="#FBBF24" 
                                                        stroke="#070913" 
                                                        strokeWidth={2} 
                                                    />
                                                );
                                            }
                                            return null;
                                        }}
                                        activeDot={{ r: 6, fill: '#38BDF8', stroke: '#FFFFFF', strokeWidth: 2 }}
                                    />
                                </AreaChart>
                            </ResponsiveContainer>
                        </div>
                    );
                };

                const container = document.getElementById('root');
                const root = ReactDOM.createRoot(container);
                root.render(<App />);
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
        color = Color(0xFF070913)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    com.example.utils.SafeWebViewConfigurator.applyStrictSettings(
                        webView = this,
                        enableJavaScript = true,
                        useWideViewPort = false,
                        loadWithOverviewMode = true
                    )
                    webViewClient = com.example.utils.SafeWebViewConfigurator.createSandboxedChartClient()
                    setBackgroundColor(0x00000000)
                }
            },
            update = { webView ->
                val contentHash = htmlContent.hashCode()
                if (webView.tag != contentHash) {
                    webView.tag = contentHash
                    webView.loadDataWithBaseURL(
                        "https://localhost",
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Pure D3.js SVG Line Graph Visualizer with responsive interactive scrubbing,
 * smooth curve interpolation, and illuminated glow gradient.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun D3SvgMoonlightLineVisualizer(
    dataPoints: List<MoonIlluminationPoint>,
    modifier: Modifier = Modifier
) {
    val chartDataJson = remember(dataPoints) {
        val items = dataPoints.map { pt ->
            """{"offset":${pt.dayOffset},"date":${org.json.JSONObject.quote(pt.dateLabel)},"hijri":${org.json.JSONObject.quote(pt.hijriLabel)},"illumination":${String.format(Locale.US, "%.2f", pt.illumination)},"phaseName":${org.json.JSONObject.quote(pt.phaseName)},"emoji":${org.json.JSONObject.quote(pt.phaseEmoji)},"stargazing":${org.json.JSONObject.quote(pt.stargazingQuality)},"isKey":${pt.isKeyPhase}}"""
        }
        "[" + items.joinToString(",") + "]"
    }

    val htmlContent = remember(chartDataJson) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                body, html {
                    width: 100%;
                    height: 100%;
                    background: #070913;
                    color: #E2E8F0;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                    overflow: hidden;
                }
                #chart-container {
                    width: 100%;
                    height: 100%;
                    position: relative;
                }
                svg {
                    width: 100%;
                    height: 100%;
                    overflow: visible;
                }
                .axis text {
                    fill: #94A3B8;
                    font-size: 9.5px;
                }
                .axis line, .axis path {
                    stroke: rgba(255, 255, 255, 0.12);
                }
                .grid line {
                    stroke: rgba(255, 255, 255, 0.07);
                    stroke-dasharray: 3, 3;
                }
                .tooltip-card {
                    position: absolute;
                    top: 10px;
                    right: 12px;
                    background: rgba(15, 23, 42, 0.95);
                    border: 1px solid rgba(56, 189, 248, 0.5);
                    border-radius: 8px;
                    padding: 6px 10px;
                    pointer-events: none;
                    font-size: 11px;
                    line-height: 1.35;
                    box-shadow: 0 4px 16px rgba(0,0,0,0.6);
                }
            </style>
            <!-- D3.js v7 library -->
            <script src="https://unpkg.com/d3@7.9.0/dist/d3.min.js"></script>
        </head>
        <body>
            <div id="chart-container">
                <div id="tooltip" class="tooltip-card">
                    <span id="tt-date" style="font-weight: bold; color: #38BDF8;">Touch line to scrub</span>
                </div>
            </div>

            <script>
                const data = $chartDataJson;
                const container = document.getElementById('chart-container');
                const tooltip = document.getElementById('tooltip');

                function renderChart() {
                    const width = container.clientWidth;
                    const height = container.clientHeight;
                    const margin = { top: 15, right: 15, bottom: 25, left: 35 };
                    const innerWidth = width - margin.left - margin.right;
                    const innerHeight = height - margin.top - margin.bottom;

                    d3.select('#chart-container svg').remove();

                    const svg = d3.select('#chart-container')
                        .append('svg')
                        .attr('width', width)
                        .attr('height', height);

                    const g = svg.append('g')
                        .attr('transform', 'translate(' + margin.left + ',' + margin.top + ')');

                    // Gradient definition
                    const defs = svg.append('defs');
                    const gradient = defs.append('linearGradient')
                        .attr('id', 'd3-moon-gradient')
                        .attr('x1', '0%').attr('y1', '0%')
                        .attr('x2', '0%').attr('y2', '100%');
                    gradient.append('stop').attr('offset', '0%').attr('stop-color', '#38BDF8').attr('stop-opacity', 0.6);
                    gradient.append('stop').attr('offset', '100%').attr('stop-color', '#070913').attr('stop-opacity', 0.0);

                    // Scales
                    const xScale = d3.scaleLinear()
                        .domain([0, data.length - 1])
                        .range([0, innerWidth]);

                    const yScale = d3.scaleLinear()
                        .domain([0, 100])
                        .range([innerHeight, 0]);

                    // Gridlines
                    g.append('g')
                        .attr('class', 'grid')
                        .call(d3.axisLeft(yScale).ticks(4).tickSize(-innerWidth).tickFormat(''));

                    // Area generator
                    const area = d3.area()
                        .x((d, i) => xScale(i))
                        .y0(innerHeight)
                        .y1(d => yScale(d.illumination))
                        .curve(d3.curveMonotoneX);

                    // Line generator
                    const line = d3.line()
                        .x((d, i) => xScale(i))
                        .y(d => yScale(d.illumination))
                        .curve(d3.curveMonotoneX);

                    // Draw Area
                    g.append('path')
                        .datum(data)
                        .attr('fill', 'url(#d3-moon-gradient)')
                        .attr('d', area);

                    // Draw Line Stroke
                    g.append('path')
                        .datum(data)
                        .attr('fill', 'none')
                        .attr('stroke', '#38BDF8')
                        .attr('stroke-width', 2.5)
                        .attr('d', line);

                    // Key phase markers
                    g.selectAll('.key-dot')
                        .data(data.filter(d => d.isKey))
                        .enter()
                        .append('circle')
                        .attr('class', 'key-dot')
                        .attr('cx', (d, i) => xScale(d.offset))
                        .attr('cy', d => yScale(d.illumination))
                        .attr('r', 4.5)
                        .attr('fill', '#FBBF24')
                        .attr('stroke', '#070913')
                        .attr('stroke-width', 1.5);

                    // Axes
                    const xAxis = d3.axisBottom(xScale)
                        .ticks(5)
                        .tickFormat(i => {
                            const pt = data[Math.round(i)];
                            return pt ? pt.date : '';
                        });

                    const yAxis = d3.axisLeft(yScale)
                        .ticks(4)
                        .tickFormat(d => d + '%');

                    g.append('g')
                        .attr('class', 'axis')
                        .attr('transform', 'translate(0,' + innerHeight + ')')
                        .call(xAxis);

                    g.append('g')
                        .attr('class', 'axis')
                        .call(yAxis);

                    // Interactive Scrub Focus Elements
                    const focusLine = g.append('line')
                        .attr('stroke', '#38BDF8')
                        .attr('stroke-dasharray', '3,3')
                        .attr('y1', 0)
                        .attr('y2', innerHeight)
                        .style('opacity', 0);

                    const focusCircle = g.append('circle')
                        .attr('r', 5.5)
                        .attr('fill', '#38BDF8')
                        .attr('stroke', '#FFFFFF')
                        .attr('stroke-width', 2)
                        .style('opacity', 0);

                    // Touch / Pointer handling
                    const overlay = g.append('rect')
                        .attr('width', innerWidth)
                        .attr('height', innerHeight)
                        .attr('fill', 'transparent')
                        .style('cursor', 'crosshair');

                    function updateFocus(posX) {
                        const index = Math.round(xScale.invert(posX));
                        const clamped = Math.max(0, Math.min(data.length - 1, index));
                        const pt = data[clamped];
                        if (!pt) return;

                        const cx = xScale(clamped);
                        const cy = yScale(pt.illumination);

                        focusLine.attr('x1', cx).attr('x2', cx).style('opacity', 1);
                        focusCircle.attr('cx', cx).attr('cy', cy).style('opacity', 1);

                        tooltip.innerHTML = '<div style="font-weight:bold;color:#38BDF8;">' + pt.emoji + ' ' + pt.date + ' (' + pt.phaseName + ')</div>' +
                            '<div style="color:#FEF08A;font-size:10px;">' + pt.hijri + '</div>' +
                            '<div>Illumination: <b style="color:#38BDF8;">' + pt.illumination + '%</b></div>' +
                            '<div style="color:#A5B4FC;font-size:9.5px;">' + pt.stargazing + '</div>';
                    }

                    overlay.on('touchmove mousemove touchstart', function(event) {
                        const coords = d3.pointer(event, this);
                        updateFocus(coords[0]);
                    });

                    // Set initial focus to first point
                    updateFocus(0);
                }

                window.addEventListener('resize', renderChart);
                renderChart();
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
        color = Color(0xFF070913)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    com.example.utils.SafeWebViewConfigurator.applyStrictSettings(
                        webView = this,
                        enableJavaScript = true,
                        useWideViewPort = false,
                        loadWithOverviewMode = true
                    )
                    webViewClient = com.example.utils.SafeWebViewConfigurator.createSandboxedChartClient()
                    setBackgroundColor(0x00000000)
                }
            },
            update = { webView ->
                val contentHash = htmlContent.hashCode()
                if (webView.tag != contentHash) {
                    webView.tag = contentHash
                    webView.loadDataWithBaseURL(
                        "https://localhost",
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Native Jetpack Compose Canvas Chart implementation for smooth 60fps offline scrubbing,
 * cubic Bezier area fills, and tooltip badges.
 */
@Composable
fun NativeMoonIlluminationCanvasChart(
    dataPoints: List<MoonIlluminationPoint>,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    val selectedPt = dataPoints.getOrNull(selectedIndex) ?: dataPoints.firstOrNull()

    val cyanColor = Color(0xFF38BDF8)
    val goldColor = Color(0xFFFBBF24)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("native_moon_illumination_canvas_chart")
    ) {
        // Detailed Floating Tooltip Banner
        if (selectedPt != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, cyanColor.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(10.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedPt.phaseEmoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${selectedPt.dateLabel} (${selectedPt.dayOfWeek})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = cyanColor
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${selectedPt.phaseName}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${selectedPt.hijriLabel} | ${selectedPt.stargazingQuality}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cyanColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, cyanColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", selectedPt.illumination)}%",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = cyanColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Native Canvas Area & Line Graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(dataPoints) {
                        detectTapGestures { offset ->
                            val width = size.width
                            val stepX = width / (dataPoints.size - 1).coerceAtLeast(1)
                            val idx = (offset.x / stepX).toInt().coerceIn(0, dataPoints.size - 1)
                            selectedIndex = idx
                        }
                    }
                    .pointerInput(dataPoints) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val width = size.width
                            val stepX = width / (dataPoints.size - 1).coerceAtLeast(1)
                            val idx = (change.position.x / stepX).toInt().coerceIn(0, dataPoints.size - 1)
                            selectedIndex = idx
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                val paddingBottom = 20.dp.toPx()
                val chartHeight = height - paddingBottom
                val stepX = width / (dataPoints.size - 1).coerceAtLeast(1)

                // 1. Dashed Horizontal Gridlines for 0%, 25%, 50%, 75%, 100%
                listOf(0.0, 0.25, 0.5, 0.75, 1.0).forEach { ratio ->
                    val y = chartHeight * (1.0 - ratio).toFloat()
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }

                // 2. Build Smooth Cubic Bezier Path
                val strokePath = Path()
                val fillPath = Path()

                fillPath.moveTo(0f, chartHeight)

                dataPoints.forEachIndexed { i, pt ->
                    val x = i * stepX
                    val y = chartHeight * (1f - (pt.illumination / 100f).toFloat())

                    if (i == 0) {
                        strokePath.moveTo(x, y)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = (i - 1) * stepX
                        val prevY = chartHeight * (1f - (dataPoints[i - 1].illumination / 100f).toFloat())

                        val controlX1 = prevX + (x - prevX) / 2f
                        val controlY1 = prevY
                        val controlX2 = prevX + (x - prevX) / 2f
                        val controlY2 = y

                        strokePath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                        fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, x, y)
                    }
                }

                fillPath.lineTo(width, chartHeight)
                fillPath.close()

                // 3. Draw Gradient Area Fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            cyanColor.copy(alpha = 0.5f),
                            Color(0xFF818CF8).copy(alpha = 0.2f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = chartHeight
                    )
                )

                // 4. Draw Smooth Stroke
                drawPath(
                    path = strokePath,
                    color = cyanColor,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // 5. Draw Key Phase Marker Dots (New, 1st Quarter, Full, 3rd Quarter)
                dataPoints.forEachIndexed { i, pt ->
                    if (pt.isKeyPhase) {
                        val kx = i * stepX
                        val ky = chartHeight * (1f - (pt.illumination / 100f).toFloat())
                        drawCircle(color = goldColor, radius = 4.5.dp.toPx(), center = Offset(kx, ky))
                        drawCircle(color = Color(0xFF070913), radius = 2.dp.toPx(), center = Offset(kx, ky))
                    }
                }

                // 6. Active Selected Scrubber & Bead
                val selX = selectedIndex * stepX
                val selY = chartHeight * (1f - ((dataPoints.getOrNull(selectedIndex)?.illumination ?: 0.0) / 100f).toFloat())

                drawLine(
                    color = cyanColor.copy(alpha = 0.65f),
                    start = Offset(selX, 0f),
                    end = Offset(selX, chartHeight),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )

                drawCircle(color = cyanColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(selX, selY))
                drawCircle(color = cyanColor, radius = 5.dp.toPx(), center = Offset(selX, selY))
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(selX, selY))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // X-Axis Date Intervals
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val stepIndices = listOf(0, 7, 14, 21, 29)
            stepIndices.forEach { idx ->
                val pt = dataPoints.getOrNull(idx)
                if (pt != null) {
                    Text(
                        text = pt.dateLabel,
                        fontSize = 10.sp,
                        fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == selectedIndex) cyanColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
