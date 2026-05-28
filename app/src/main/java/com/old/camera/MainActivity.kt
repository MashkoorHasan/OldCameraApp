package com.old.camera

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.old.camera.navigation.Route
import com.old.camera.ui.screens.CameraScreen
import com.old.camera.ui.screens.GalleryScreen
import com.old.camera.ui.theme.OldCameraTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OldCameraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val cameraPermissionState = rememberPermissionState(
                        Manifest.permission.CAMERA
                    )

                    if (cameraPermissionState.status.isGranted) {
                        OldCameraApp()
                    } else {
                        PermissionRequestScreen(
                            onRequestPermission = { cameraPermissionState.launchPermissionRequest() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OldCameraApp() {
    val backStack = rememberNavBackStack(Route.Camera)

    NavDisplay(
        backStack = backStack,
        onBack = { 
            if (backStack.size > 1) {
                backStack.removeAt(backStack.size - 1)
            }
        },
        entryProvider = { key ->
            when (key) {
                is Route.Camera -> NavEntry(key) { 
                    CameraScreen(
                        onNavigateToGallery = { backStack.add(Route.Gallery) }
                    ) 
                }
                is Route.Gallery -> NavEntry(key) { 
                    GalleryScreen(
                        onNavigateBack = { 
                            if (backStack.size > 1) {
                                backStack.removeAt(backStack.size - 1)
                            }
                        }
                    ) 
                }
                else -> NavEntry(key) { CameraScreen() }
            }
        }
    )
}

@Composable
fun PermissionRequestScreen(onRequestPermission: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.material3.Button(onClick = onRequestPermission) {
            androidx.compose.material3.Text("Grant Camera Permission")
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, device = "spec:width=411dp,height=891dp,navigation=buttons")
@Composable
fun AppPreview() {
    OldCameraTheme {
        OldCameraApp()
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, device = "spec:width=411dp,height=891dp,navigation=buttons")
@Composable
fun PermissionPreview() {
    OldCameraTheme {
        PermissionRequestScreen(onRequestPermission = {})
    }
}
