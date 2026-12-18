package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun AnimatedBreadcrumbTitle(
    title: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = title,
        modifier = modifier,
        transitionSpec = {
            (slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { fullHeight -> fullHeight / 2 } + fadeIn(tween(220)))
                .togetherWith(
                    slideOutVertically(
                        animationSpec = tween(160)
                    ) { fullHeight -> -fullHeight / 2 } + fadeOut(tween(140))
                )
        },
        label = "breadcrumb_title_transition"
    ) { targetTitle ->
        Text(
            text = targetTitle,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AnimatedCounterText(
    countText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = countText,
        modifier = modifier,
        transitionSpec = {
            (slideInVertically(tween(200)) { it / 2 } + fadeIn(tween(200)))
                .togetherWith(slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(150)))
        },
        label = "counter_text_transition"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaggeredWordRevealText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    staggerDelayMs: Long = 32L
) {
    val words = remember(text) { text.split(" ").filter { it.isNotEmpty() } }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        words.forEachIndexed { index, word ->
            var visible by remember(text, index) { mutableStateOf(false) }
            LaunchedEffect(text, index) {
                delay(index * staggerDelayMs)
                visible = true
            }
            val alpha by animateFloatAsState(
                targetValue = if (visible) 1f else 0f,
                animationSpec = tween(durationMillis = 260),
                label = "word_alpha_$index"
            )
            val translateY by animateFloatAsState(
                targetValue = if (visible) 0f else 10f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "word_offset_$index"
            )
            Text(
                text = word,
                style = style,
                color = color,
                modifier = Modifier.graphicsLayer {
                    this.alpha = alpha
                    this.translationY = translateY
                }
            )
        }
    }
}
