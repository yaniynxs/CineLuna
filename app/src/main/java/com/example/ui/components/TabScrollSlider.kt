package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Universal Vertical Scroll Slider and Fast-Scroll Controller.
 * Provides:
 * 1. An interactive, draggable vertical slider thumb and track along the right edge of each tab.
 * 2. Visual percentage / position feedback badge when scrolling or dragging.
 * 3. Quick-jump buttons (Scroll to Top ▲ and Scroll to Bottom ▼) for instant, effortless navigation.
 * 4. Tap-to-jump on the slider track.
 */
@Composable
fun TabScrollSliderContainer(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    showQuickJumpButtons: Boolean = true,
    tagPrefix: String = "tab_scroll_slider",
    content: @Composable BoxScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    var isUserScrolling by remember { mutableStateOf(false) }

    // Detect scrolling activity to show/hide indicators smoothly
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (!isDragging) {
            isUserScrolling = true
            delay(1800)
            isUserScrolling = false
        }
    }

    val totalItems = listState.layoutInfo.totalItemsCount
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    val visibleCount = visibleItems.size

    val isScrollable = totalItems > visibleCount && totalItems > 1

    // Calculate current scroll progress (0.0f .. 1.0f)
    val scrollFraction by remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, totalItems, visibleCount) {
        derivedStateOf {
            if (totalItems <= 1 || totalItems <= visibleCount) {
                0f
            } else {
                val firstIndex = listState.firstVisibleItemIndex
                val firstOffset = listState.firstVisibleItemScrollOffset
                val itemSize = if (visibleItems.isNotEmpty()) {
                    visibleItems.first().size.toFloat().coerceAtLeast(1f)
                } else 1f

                val maxItemsToScroll = (totalItems - visibleCount).coerceAtLeast(1)
                val currentOffset = firstIndex.toFloat() + (firstOffset / itemSize)
                (currentOffset / maxItemsToScroll.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    val animatedFraction by animateFloatAsState(
        targetValue = scrollFraction,
        animationSpec = tween(durationMillis = 80),
        label = "animatedScrollFraction"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Tab main content
        content()

        // Fast-Scroll Vertical Slider
        if (isScrollable) {
            val showSliderVisuals = isDragging || isUserScrolling

            // Floating Percentage Badge
            AnimatedVisibility(
                visible = isDragging || (isUserScrolling && scrollFraction > 0.05f && scrollFraction < 0.95f),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(300)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 40.dp)
                    .zIndex(15f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("${tagPrefix}_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.UnfoldMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                scrollFraction <= 0.02f -> "Top"
                                scrollFraction >= 0.98f -> "Bottom"
                                else -> "${(scrollFraction * 100).toInt()}%"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Draggable Slider Track & Thumb Container
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 16.dp, bottom = if (showQuickJumpButtons) 88.dp else 24.dp)
                    .width(36.dp)
                    .zIndex(10f)
                    .onGloballyPositioned { coordinates ->
                        trackHeightPx = coordinates.size.height.toFloat()
                    }
                    .pointerInput(totalItems, trackHeightPx) {
                        // Tap anywhere on the slider track to jump to that fraction
                        detectTapGestures { offset ->
                            if (trackHeightPx > 0f && totalItems > 0) {
                                val tapFraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                                val targetIndex = ((tapFraction) * (totalItems - 1)).toInt().coerceIn(0, totalItems - 1)
                                coroutineScope.launch {
                                    listState.animateScrollToItem(targetIndex)
                                }
                            }
                        }
                    }
                    .pointerInput(totalItems, trackHeightPx) {
                        // Drag gestures on slider
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                            },
                            onDragEnd = {
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                if (trackHeightPx > 0f && totalItems > 0) {
                                    val dragFraction = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                                    val targetIndex = ((dragFraction) * (totalItems - 1)).toInt().coerceIn(0, totalItems - 1)
                                    coroutineScope.launch {
                                        listState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        )
                    }
                    .testTag("${tagPrefix}_track"),
                contentAlignment = Alignment.TopCenter
            ) {
                // Visual vertical track
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (showSliderVisuals) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                        )
                )

                // Draggable Slider Thumb
                val thumbHeightDp = 48.dp
                val thumbWidthDp by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else if (showSliderVisuals) 8.dp else 5.dp,
                    label = "thumbWidth"
                )

                val effectiveFraction = if (isDragging) scrollFraction else animatedFraction
                val thumbOffsetFraction = effectiveFraction.coerceIn(0f, 1f)

                // Thumb Capsule
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val availableHeight = maxHeight - thumbHeightDp
                        val currentY = availableHeight * thumbOffsetFraction

                        Box(
                            modifier = Modifier
                                .offset(y = currentY)
                                .width(thumbWidthDp)
                                .height(thumbHeightDp)
                                .shadow(if (isDragging) 6.dp else 2.dp, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = if (isDragging) listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary
                                        ) else if (showSliderVisuals) listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                            MaterialTheme.colorScheme.primary
                                        ) else listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (isDragging) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("${tagPrefix}_thumb"),
                            contentAlignment = Alignment.Center
                        ) {
                            // Subtle grip notches
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .width(thumbWidthDp - 4.dp)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(
                                                if (isDragging) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                                else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Navigation Jump Buttons (Scroll To Top & Scroll To Bottom)
            if (showQuickJumpButtons) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 16.dp)
                        .zIndex(20f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // Quick Scroll to Top button (visible when scrolled down)
                    AnimatedVisibility(
                        visible = scrollFraction > 0.08f,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(200))
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(0)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape)
                                .testTag("${tagPrefix}_btn_scroll_top"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "Scroll to top",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Quick Scroll to Bottom button (visible when not at the bottom)
                    AnimatedVisibility(
                        visible = scrollFraction < 0.92f,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(200))
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val lastIndex = (totalItems - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(lastIndex)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape)
                                .testTag("${tagPrefix}_btn_scroll_bottom"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab Scroll Slider Container for ScrollState (standard Column verticalScroll).
 */
@Composable
fun TabScrollSliderContainer(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    showQuickJumpButtons: Boolean = true,
    tagPrefix: String = "tab_scroll_slider",
    content: @Composable BoxScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    var isUserScrolling by remember { mutableStateOf(false) }

    LaunchedEffect(scrollState.value) {
        if (!isDragging) {
            isUserScrolling = true
            delay(1800)
            isUserScrolling = false
        }
    }

    val maxScroll = scrollState.maxValue
    val isScrollable = maxScroll > 0

    val scrollFraction = if (maxScroll > 0) {
        (scrollState.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedFraction by animateFloatAsState(
        targetValue = scrollFraction,
        animationSpec = tween(durationMillis = 80),
        label = "animatedScrollFraction"
    )

    Box(modifier = modifier.fillMaxSize()) {
        content()

        if (isScrollable) {
            val showSliderVisuals = isDragging || isUserScrolling

            // Floating Percentage Badge
            AnimatedVisibility(
                visible = isDragging || (isUserScrolling && scrollFraction > 0.05f && scrollFraction < 0.95f),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(300)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 40.dp)
                    .zIndex(15f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("${tagPrefix}_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.UnfoldMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                scrollFraction <= 0.02f -> "Top"
                                scrollFraction >= 0.98f -> "Bottom"
                                else -> "${(scrollFraction * 100).toInt()}%"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Draggable Slider Track & Thumb Container
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 16.dp, bottom = if (showQuickJumpButtons) 88.dp else 24.dp)
                    .width(36.dp)
                    .zIndex(10f)
                    .onGloballyPositioned { coordinates ->
                        trackHeightPx = coordinates.size.height.toFloat()
                    }
                    .pointerInput(maxScroll, trackHeightPx) {
                        detectTapGestures { offset ->
                            if (trackHeightPx > 0f && maxScroll > 0) {
                                val tapFraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                                coroutineScope.launch {
                                    scrollState.animateScrollTo((tapFraction * maxScroll).toInt())
                                }
                            }
                        }
                    }
                    .pointerInput(maxScroll, trackHeightPx) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                            },
                            onDragEnd = {
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                if (trackHeightPx > 0f && maxScroll > 0) {
                                    val dragFraction = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                                    coroutineScope.launch {
                                        scrollState.scrollTo((dragFraction * maxScroll).toInt())
                                    }
                                }
                            }
                        )
                    }
                    .testTag("${tagPrefix}_track"),
                contentAlignment = Alignment.TopCenter
            ) {
                // Visual vertical track
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (showSliderVisuals) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                        )
                )

                // Draggable Slider Thumb
                val thumbHeightDp = 48.dp
                val thumbWidthDp by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else if (showSliderVisuals) 8.dp else 5.dp,
                    label = "thumbWidth"
                )

                val effectiveFraction = if (isDragging) scrollFraction else animatedFraction
                val thumbOffsetFraction = effectiveFraction.coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val availableHeight = maxHeight - thumbHeightDp
                        val currentY = availableHeight * thumbOffsetFraction

                        Box(
                            modifier = Modifier
                                .offset(y = currentY)
                                .width(thumbWidthDp)
                                .height(thumbHeightDp)
                                .shadow(if (isDragging) 6.dp else 2.dp, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = if (isDragging) listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary
                                        ) else if (showSliderVisuals) listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                            MaterialTheme.colorScheme.primary
                                        ) else listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (isDragging) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("${tagPrefix}_thumb"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .width(thumbWidthDp - 4.dp)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(
                                                if (isDragging) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                                else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Navigation Jump Buttons
            if (showQuickJumpButtons) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 16.dp)
                        .zIndex(20f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    AnimatedVisibility(
                        visible = scrollFraction > 0.08f,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(200))
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(0)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape)
                                .testTag("${tagPrefix}_btn_scroll_top"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "Scroll to top",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = scrollFraction < 0.92f,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(200))
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(maxScroll)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(4.dp, CircleShape)
                                .testTag("${tagPrefix}_btn_scroll_bottom"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
