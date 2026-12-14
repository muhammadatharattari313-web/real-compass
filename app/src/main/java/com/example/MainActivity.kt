package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.CompassAppTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val adsInitialized = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                MobileAds.initialize(applicationContext) {
                    adsInitialized.value = true
                }
            }
        }

        setContent {
            CompassAppTheme {
                val viewModel: CompassViewModel = viewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val azimuthState = viewModel.azimuth.collectAsStateWithLifecycle()
                val isAdsReady by adsInitialized.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                var hasRequestedInitialPermission by rememberSaveable { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.onLocationPermissionUpdated()
                }

                val requestLocationPermissions = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }

                LaunchedEffect(Unit) {
                    if (!hasRequestedInitialPermission) {
                        hasRequestedInitialPermission = true
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!hasFine && !hasCoarse) {
                            requestLocationPermissions()
                        } else {
                            viewModel.onLocationPermissionUpdated()
                        }
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> viewModel.start()
                            Lifecycle.Event.ON_PAUSE -> viewModel.stop()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        viewModel.stop()
                    }
                }

                CompassScreen(
                    state = state,
                    azimuthProvider = { azimuthState.value },
                    hapticCues = viewModel.hapticCues,
                    adsInitialized = isAdsReady,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onRequestLocationPermission = requestLocationPermissions,
                    onRefreshLocation = viewModel::onLocationPermissionUpdated,
                    onDismissCalibrationBanner = viewModel::dismissCalibrationBanner,
                )
            }
        }
    }
}
