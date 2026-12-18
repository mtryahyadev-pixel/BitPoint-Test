package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppScreen
import com.example.game.DrivingViewModel
import com.example.ui.DrivingTestScreen
import com.example.ui.HomeScreen
import com.example.ui.theme.BitePointTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DrivingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BitePointTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                when (screen) {
                    AppScreen.HOME -> {
                        HomeScreen(
                            progress = progress,
                            onStartExam = { viewModel.startNextRecommendedExam() },
                            onStartPractice = { viewModel.startStage(0) },
                            onSelectStage = { id -> viewModel.startStage(id) },
                        )
                    }
                    AppScreen.DRIVING -> {
                        DrivingTestScreen(
                            state = uiState,
                            onFrameStep = viewModel::onFrameStep,
                            onBack = viewModel::goHome,
                            onReset = viewModel::resetCurrentStage,
                            onToggleAudio = viewModel::toggleAudio,
                            onToggleHaptics = viewModel::toggleHaptics,
                            onClutchChange = viewModel::setClutch,
                            onBrakeChange = viewModel::setBrake,
                            onGasChange = viewModel::setGas,
                            onShiftGear = viewModel::shiftGear,
                            onToggleHandbrake = viewModel::toggleHandbrake,
                            onStartIgnition = viewModel::startIgnition,
                            onPracticeSlopeChange = viewModel::setPracticeSlope,
                            onToggleClutchHold = viewModel::toggleClutchHold,
                            onToggleBiteGuide = viewModel::toggleBiteGuide,
                            onNextStage = viewModel::startStage,
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}
