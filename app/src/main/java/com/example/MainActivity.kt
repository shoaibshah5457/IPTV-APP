package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.ReceiverScreen
import com.example.ui.SatBoxApp
import com.example.ui.SatBoxViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SatBoxViewModel by viewModels()
    private var inPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SatBoxApp(
                viewModel = viewModel,
                isInPictureInPictureMode = inPipMode
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val state = viewModel.uiState.value

        // Dedicated Android TV & Remote Control behavior while watching fullscreen Live TV / VOD
        if (state.hasPlaylists &&
            state.currentScreen == ReceiverScreen.LIVE_TV &&
            !state.isControlsLocked
        ) {
            // Direct numeric channel entry (0-9) like a classic satellite receiver
            val digit = when (keyCode) {
                KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> 0
                KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> 1
                KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> 2
                KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> 3
                KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> 4
                KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> 5
                KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> 6
                KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> 7
                KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> 8
                KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> 9
                else -> null
            }
            if (digit != null && !state.isChannelListOpen && !state.isTrackSheetOpen && !state.isDesignPickerOpen) {
                viewModel.onRemoteDigitPressed(digit)
                return true
            }

            if (!state.isChannelListOpen && !state.isTrackSheetOpen && !state.isDesignPickerOpen) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (state.numericDialBuffer.isNotEmpty()) {
                            viewModel.commitNumericDial()
                            return true
                        } else if (!state.isInfoBannerVisible) {
                            return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.OK)
                        }
                    }

                    KeyEvent.KEYCODE_CHANNEL_UP,
                    KeyEvent.KEYCODE_PAGE_UP -> {
                        viewModel.zapChannel(1)
                        return true
                    }

                    KeyEvent.KEYCODE_CHANNEL_DOWN,
                    KeyEvent.KEYCODE_PAGE_DOWN -> {
                        viewModel.zapChannel(-1)
                        return true
                    }

                    KeyEvent.KEYCODE_LAST_CHANNEL -> {
                        viewModel.recallPreviousChannel()
                        return true
                    }

                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (!state.isInfoBannerVisible) {
                            return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.UP)
                        }
                    }

                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (!state.isInfoBannerVisible) {
                            return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.DOWN)
                        }
                    }

                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!state.isInfoBannerVisible) {
                            if (state.currentChannel?.isMovie == true) {
                                viewModel.playerController.seekBy(-10_000L)
                                viewModel.showInfoBannerTemporarily()
                                return true
                            }
                            return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.LEFT)
                        }
                    }

                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!state.isInfoBannerVisible) {
                            if (state.currentChannel?.isMovie == true) {
                                viewModel.playerController.seekBy(10_000L)
                                viewModel.showInfoBannerTemporarily()
                                return true
                            }
                            return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.RIGHT)
                        }
                    }

                    KeyEvent.KEYCODE_INFO -> {
                        return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.INFO)
                    }

                    KeyEvent.KEYCODE_MENU -> {
                        return viewModel.dispatchRemoteAction(com.example.data.local.RemoteKeySlot.MENU)
                    }

                    KeyEvent.KEYCODE_VOLUME_MUTE -> {
                        viewModel.toggleMute()
                        return true
                    }

                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        viewModel.playerController.togglePlayPause()
                        viewModel.showInfoBannerTemporarily()
                        return true
                    }
                }
            } else if (state.isChannelListOpen) {
                when (keyCode) {
                    KeyEvent.KEYCODE_CHANNEL_UP -> {
                        viewModel.cycleLiveGroup(-1)
                        return true
                    }

                    KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        viewModel.cycleLiveGroup(1)
                        return true
                    }
                }
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        val telemetry = viewModel.playerTelemetry.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            state.currentScreen == ReceiverScreen.LIVE_TV &&
            telemetry.isPlaying
        ) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode) {
            viewModel.playerController.pauseForBackground()
        }
    }
}
