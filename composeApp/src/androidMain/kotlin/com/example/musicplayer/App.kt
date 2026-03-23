package com.example.musicplayer

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.musicplayer.player.MusicPlayerFactory
import com.example.musicplayer.scanner.AndroidMusicScanner
import com.example.musicplayer.settings.AndroidSettingsManager
import com.example.musicplayer.ui.MusicPlayerScreen
import com.example.musicplayer.viewmodel.MusicPlayerViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
@Preview
fun App() {
    MaterialTheme {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        
        // 请求存储权限
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        
        val permissionState = rememberPermissionState(permission)
        
        // 创建依赖
        val playerFactory = remember { MusicPlayerFactory(context) }
        val settingsManager = remember { AndroidSettingsManager(context) }
        val musicScanner = remember { AndroidMusicScanner(context) }
        
        val viewModel: MusicPlayerViewModel = viewModel {
            MusicPlayerViewModel(playerFactory, settingsManager)
        }
        
        var isScanning by remember { mutableStateOf(false) }
        var scanError by remember { mutableStateOf<String?>(null) }
        
        // 扫描音乐文件
        LaunchedEffect(permissionState.status.isGranted) {
            if (permissionState.status.isGranted) {
                scope.launch {
                    isScanning = true
                    scanError = null
                    try {
                        val songs = musicScanner.scanLocalMusic()
                        viewModel.setPlaylist(songs)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        scanError = e.message
                    } finally {
                        isScanning = false
                    }
                }
            }
        }
        
        // 权限检查界面
        if (!permissionState.status.isGranted) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "需要存储权限来访问音乐文件",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { permissionState.launchPermissionRequest() }) {
                        Text("授予权限")
                    }
                }
            }
        } else if (isScanning) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("正在扫描本地音乐...")
                }
            }
        } else {
            MusicPlayerScreen(
                viewModel = viewModel,
                onRefresh = {
                    scope.launch {
                        isScanning = true
                        scanError = null
                        try {
                            val songs = musicScanner.scanLocalMusic()
                            viewModel.setPlaylist(songs)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            scanError = e.message
                        } finally {
                            isScanning = false
                        }
                    }
                }
            )
        }
    }
}