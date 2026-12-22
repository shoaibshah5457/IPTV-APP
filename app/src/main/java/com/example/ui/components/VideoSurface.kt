package com.example.ui.components

import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerEngineType
import com.example.player.PlayerTelemetry
import com.example.ui.theme.LocalReceiverVisualSpec

@OptIn(UnstableApi::class)
@Composable
fun ReceiverVideoSurface(
    exoPlayer: ExoPlayer,
    telemetry: PlayerTelemetry,
    aspectRatioMode: AspectRatioMode,
    channelName: String?,
    onAttachNativeSurface: (SurfaceHolder?) -> Unit,
    onRelaunchExternal: () -> Unit,
    onRetry: () -> Unit,
    onOpenChannelList: () -> Unit,
    onSwitchPlayerEngine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visualSpec = LocalReceiverVisualSpec.current
    val videoModifier = when (aspectRatioMode) {
        AspectRatioMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f)
        AspectRatioMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f)
        else -> Modifier.fillMaxSize()
    }

    val resizeMode = when (aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL,
        AspectRatioMode.RATIO_16_9,
        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when (telemetry.activeEngine) {
            PlayerEngineType.MEDIA3_HARDWARE,
            PlayerEngineType.MEDIA3_COMPATIBILITY -> {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            keepScreenOn = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                        view.resizeMode = resizeMode
                    },
                    modifier = videoModifier
                )
            }

            PlayerEngineType.NATIVE_MEDIA_PLAYER -> {
                val nativeAspectMod = if (aspectRatioMode == AspectRatioMode.FIT &&
                    telemetry.videoWidth > 0 && telemetry.videoHeight > 0
                ) {
                    Modifier.aspectRatio(telemetry.videoWidth.toFloat() / telemetry.videoHeight.toFloat())
                } else {
                    videoModifier
                }

                DisposableEffect(Unit) {
                    onDispose { onAttachNativeSurface(null) }
                }

                AndroidView(
                    factory = { ctx ->
                        SurfaceView(ctx).apply {
                            keepScreenOn = true
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) {
                                    onAttachNativeSurface(holder)
                                }

                                override fun surfaceChanged(
                                    holder: SurfaceHolder,
                                    format: Int,
                                    width: Int,
                                    height: Int
                                ) {
                                    onAttachNativeSurface(holder)
                                }

                                override fun surfaceDestroyed(holder: SurfaceHolder) {
                                    onAttachNativeSurface(null)
                                }
                            })
                        }
                    },
                    modifier = nativeAspectMod
                )
            }

            PlayerEngineType.EXTERNAL_PLAYER -> {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 440.dp)
                        .clip(RoundedCornerShape(visualSpec.panelCornerRadius))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                        .border(
                            visualSpec.osdBorderWidth,
                            MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(visualSpec.panelCornerRadius)
                        )
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = channelName ?: "External Player Mode",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Streams are sent to your chosen external player (VLC, MX Player, Kodi, etc.).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRelaunchExternal,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("relaunch_external_player_button")
                        ) {
                            Text("Open Player")
                        }
                        OutlinedButton(
                            onClick = onSwitchPlayerEngine,
                            modifier = Modifier.testTag("external_switch_engine_button")
                        ) {
                            Text("Built-in Player")
                        }
                    }
                }
            }
        }

        // Buffering broadcast tuner badge
        if (telemetry.isBuffering && telemetry.errorMessage == null) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(visualSpec.panelCornerRadius))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.82f))
                    .border(
                        visualSpec.osdBorderWidth,
                        MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(visualSpec.panelCornerRadius)
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (channelName != null) "Tuning $channelName…" else "Tuning signal…",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = telemetry.activeEngine.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Classic Receiver "No Signal" OSD Error Card
        val err = telemetry.errorMessage
        if (err != null) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 460.dp)
                    .clip(RoundedCornerShape(visualSpec.panelCornerRadius))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    .border(
                        visualSpec.osdBorderWidth,
                        MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                        RoundedCornerShape(visualSpec.panelCornerRadius)
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.SignalWifiOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = channelName ?: "No Signal",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("retry_stream_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.action_retry))
                    }
                    OutlinedButton(
                        onClick = onSwitchPlayerEngine,
                        modifier = Modifier.testTag("error_switch_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Player")
                    }
                    OutlinedButton(
                        onClick = onOpenChannelList,
                        modifier = Modifier.testTag("error_open_channels_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.List,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.action_channels))
                    }
                }
            }
        }
    }
}
