package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.ui.theme.Motion
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.add_entry_content_description
import org.jetbrains.compose.resources.stringResource

@Composable
fun JournalFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAssistantClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val shape = MaterialTheme.shapes.large

    if (onAssistantClick != null) {
        val assistantInteractionSource = remember { MutableInteractionSource() }
        val isAssistantPressed by assistantInteractionSource.collectIsPressedAsState()
        val assistantScale by animateFloatAsState(
            targetValue = if (isAssistantPressed) 0.92f else 1f,
            animationSpec =
                tween(
                    durationMillis = Motion.stateChangeDurationMs,
                    easing = Motion.stateChangeEasing,
                ),
            label = "assistantFabScale",
        )

        val addInteractionSource = remember { MutableInteractionSource() }
        val isAddPressed by addInteractionSource.collectIsPressedAsState()
        val addScale by animateFloatAsState(
            targetValue = if (isAddPressed) 0.92f else 1f,
            animationSpec =
                tween(
                    durationMillis = Motion.stateChangeDurationMs,
                    easing = Motion.stateChangeEasing,
                ),
            label = "addFabScale",
        )

        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 6.dp,
            tonalElevation = 6.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Mic action
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                scaleX = assistantScale
                                scaleY = assistantScale
                            }.clickable(
                                interactionSource = assistantInteractionSource,
                                indication = ripple(),
                                role = Role.Button,
                                onClick = onAssistantClick,
                            ).padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice Assistant",
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Split divider
                Box(
                    modifier =
                        Modifier
                            .width(1.5.dp)
                            .height(24.dp)
                            .background(contentColor.copy(alpha = 0.2f)),
                )

                // Add entry action
                Row(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                scaleX = addScale
                                scaleY = addScale
                            }.clickable(
                                interactionSource = addInteractionSource,
                                indication = ripple(),
                                role = Role.Button,
                                onClick = onClick,
                            ).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.add_entry_content_description),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    } else {
        val fabInteractionSource = remember { MutableInteractionSource() }
        val isFabPressed by fabInteractionSource.collectIsPressedAsState()
        val fabScale by animateFloatAsState(
            targetValue = if (isFabPressed) 0.92f else 1f,
            animationSpec =
                tween(
                    durationMillis = Motion.stateChangeDurationMs,
                    easing = Motion.stateChangeEasing,
                ),
            label = "fabScale",
        )

        FloatingActionButton(
            modifier =
                modifier.graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                },
            onClick = onClick,
            interactionSource = fabInteractionSource,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            elevation =
                FloatingActionButtonDefaults.elevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 6.dp,
                ),
            content =
                content ?: {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(Res.string.add_entry_content_description),
                        modifier = Modifier.size(22.dp),
                    )
                },
        )
    }
}
