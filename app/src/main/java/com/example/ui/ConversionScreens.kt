package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.os.Build
import kotlin.math.roundToInt
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ConversionHistory
import com.example.ui.theme.*
import com.example.util.ImageProcessor
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.log10
import kotlin.math.pow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    LaunchedEffect(Unit) {
        delay(2000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // High-fidelity premium glassmorphic rounded card containing the rotating sync arrows logo
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .background(color = SleekContainer, shape = RoundedCornerShape(32.dp))
                    .border(1.5.dp, SleekBorder, RoundedCornerShape(32.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.ic_launcher_foreground),
                    contentDescription = "ByteConverter Logo",
                    modifier = Modifier
                        .size(110.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "ByteConverter",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = TextSleekPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Sleek Format Conversion",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSleekSecondary
            )
        }
    }
}

@Composable
fun PresetItemRow(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkGrey80)
            .border(1.dp, DividerDark, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(CyanPrimary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CyanPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MainNavigationScreen(viewModel: ConversionViewModel) {
    var showSplashScreen by remember { mutableStateOf(true) }

    if (showSplashScreen) {
        SplashScreen(onTimeout = { showSplashScreen = false })
    } else {
        var currentTab by remember { mutableStateOf(0) }
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        
        val history by viewModel.conversionHistory.collectAsStateWithLifecycle()
        val totalConversions = history.size
        val successfulConversions = history.count { it.isSuccess }
        val successRate = if (totalConversions > 0) (successfulConversions.toFloat() / totalConversions * 100).toInt() else 100
        val totalBytesSaved = history.filter { it.isSuccess }.sumOf { (it.originalSize - it.convertedSize).coerceAtLeast(0L) }
        val spaceSavedStr = formatFileSize(totalBytesSaved)

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = AmoledBlack,
                    drawerTonalElevation = 0.dp,
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                        .drawBehind {
                            drawLine(
                                color = DividerDark,
                                start = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Branding Drawer Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(color = DarkGrey80, shape = RoundedCornerShape(12.dp))
                                    .border(1.dp, DividerDark, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = com.example.R.drawable.ic_launcher_foreground),
                                    contentDescription = "App Logo",
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "BYTECONVERTER",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 2.sp
                                    ),
                                    color = CyanPrimary
                                )
                                Text(
                                    text = "OFFLINE PRO UTILITY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = TextSecondaryDark
                                )
                            }
                        }

                        Divider(color = DividerDark, thickness = 1.dp)

                        // Section 1: Dynamic Statistics (Real-time storage saved!)
                        Text(
                            text = "COMPRESSION INSIGHTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = TextSecondaryDark
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
                            border = BorderStroke(1.dp, DividerDark)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Storage Saved",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondaryDark
                                        )
                                        Text(
                                            text = spaceSavedStr,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = CyanPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                color = CyanPrimary.copy(alpha = 0.1f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Trending Down",
                                            tint = CyanPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Total Jobs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryDark
                                        )
                                        Text(
                                            text = "$totalConversions",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Success Rate",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryDark
                                        )
                                        Text(
                                            text = "$successRate%",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Divider(color = DividerDark, thickness = 1.dp)

                        // Section 2: Preset Quick-Apply Profiles
                        Text(
                            text = "CONVERSION PRESETS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = TextSecondaryDark
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetItemRow(
                                title = "Web Optimizer (WEBP)",
                                description = "Ultra compression, 75% quality",
                                icon = Icons.Default.Cloud,
                                onClick = {
                                    viewModel.setTargetFormat("WEBP")
                                    viewModel.setQuality(75)
                                    viewModel.setKeepOriginalResolution(true)
                                    viewModel.setRemoveMetadata(true)
                                    scope.launch {
                                        drawerState.close()
                                        snackbarHostState.showSnackbar("Preset 'Web Optimizer (WEBP)' Applied")
                                    }
                                }
                            )

                            PresetItemRow(
                                title = "Lossless Archival (PNG)",
                                description = "100% maximum fidelity, keep metadata",
                                icon = Icons.Default.Folder,
                                onClick = {
                                    viewModel.setTargetFormat("PNG")
                                    viewModel.setQuality(100)
                                    viewModel.setKeepOriginalResolution(true)
                                    viewModel.setRemoveMetadata(false)
                                    scope.launch {
                                        drawerState.close()
                                        snackbarHostState.showSnackbar("Preset 'Lossless Archival (PNG)' Applied")
                                    }
                                }
                            )

                            PresetItemRow(
                                title = "Social Media Pro (JPG)",
                                description = "Fast share, 1200px resolution resize",
                                icon = Icons.Default.Share,
                                onClick = {
                                    viewModel.setTargetFormat("JPG")
                                    viewModel.setQuality(95)
                                    viewModel.setKeepOriginalResolution(false)
                                    viewModel.setResizeDimensions(1200, 1200)
                                    viewModel.setRemoveMetadata(true)
                                    scope.launch {
                                        drawerState.close()
                                        snackbarHostState.showSnackbar("Preset 'Social Media Pro (JPG)' Applied")
                                    }
                                }
                            )

                            PresetItemRow(
                                title = "Ultra Compact (WEBP)",
                                description = "Space saver, 50% quality, 800px resize",
                                icon = Icons.Default.Bolt,
                                onClick = {
                                    viewModel.setTargetFormat("WEBP")
                                    viewModel.setQuality(50)
                                    viewModel.setKeepOriginalResolution(false)
                                    viewModel.setResizeDimensions(800, 800)
                                    viewModel.setRemoveMetadata(true)
                                    scope.launch {
                                        drawerState.close()
                                        snackbarHostState.showSnackbar("Preset 'Ultra Compact (WEBP)' Applied")
                                    }
                                }
                            )
                        }

                        Divider(color = DividerDark, thickness = 1.dp)

                        // Section 3: Privacy Shield Switch
                        Text(
                            text = "PRIVACY SHIELD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = TextSecondaryDark
                        )

                        val stripMeta by viewModel.removeMetadata.collectAsStateWithLifecycle()
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
                            border = BorderStroke(1.dp, DividerDark)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Strip Exif Metadata",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Remove location parameters, camera settings, and timestamps automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryDark
                                        )
                                    }
                                    Switch(
                                        checked = stripMeta,
                                        onCheckedChange = { viewModel.setRemoveMetadata(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CyanPrimary,
                                            checkedTrackColor = CyanPrimary.copy(alpha = 0.3f),
                                            uncheckedThumbColor = TextSecondaryDark,
                                            uncheckedTrackColor = DividerDark
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // App Credits Footer
                        Text(
                            text = "Version 2.4.0 PRO • Built Offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0F0E13),
                                AmoledBlack
                            )
                        )
                    ),
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmoledBlack)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.size(48.dp).testTag("open_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Sidebar",
                                tint = CyanPrimary
                            )
                        }
                        
                        Text(
                            text = when (currentTab) {
                                0 -> "BYTECONVERTER"
                                1 -> "HISTORY"
                                else -> "PREFERENCES"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 3.sp
                            ),
                            color = CyanPrimary
                        )
                        
                        if (currentTab == 1) {
                            IconButton(
                                onClick = { viewModel.clearHistory() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clear History",
                                    tint = CyanPrimary
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = "Quick Stats",
                                    tint = CyanPrimary
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        NavigationBar(
                            containerColor = DarkGrey80.copy(alpha = 0.95f),
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(BorderStroke(1.dp, DividerDark.copy(alpha = 0.5f)), RoundedCornerShape(24.dp))
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = { Icon(Icons.Default.Transform, contentDescription = "Convert") },
                                label = { Text("Converter", style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    unselectedIconColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    unselectedTextColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    indicatorColor = CyanPrimary.copy(alpha = 0.15f)
                                )
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = { Icon(Icons.Default.History, contentDescription = "History") },
                                label = { Text("History", style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    unselectedIconColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    unselectedTextColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    indicatorColor = CyanPrimary.copy(alpha = 0.15f)
                                )
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                label = { Text("Settings", style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    unselectedIconColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    unselectedTextColor = TextSecondaryDark.copy(alpha = 0.7f),
                                    indicatorColor = CyanPrimary.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        0 -> ConverterTabScreen(viewModel)
                        1 -> HistoryTabScreen(viewModel)
                        2 -> MoreTabScreen(viewModel)
                    }
                }
            }
        }
    }
}

// --- TAB 1: CONVERTER ---

@Composable
fun ConverterTabScreen(viewModel: ConversionViewModel) {
    val context = LocalContext.current
    val selectedImages by viewModel.selectedImages.collectAsStateWithLifecycle()
    val metadata by viewModel.selectedImagesMetadata.collectAsStateWithLifecycle()
    val isConverting by viewModel.isConverting.collectAsStateWithLifecycle()
    val queue by viewModel.conversionQueue.collectAsStateWithLifecycle()

    var showCameraPicker by remember { mutableStateOf(false) }

    // Launcher for Gallery Picker (Multiple images)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.selectImages(context, uris)
        }
    }

    // Launcher for Camera (creates local URI then launches camera)
    val cameraUriTemp = remember { mutableStateOf<Uri?>(null) }
    
    // Quick helper to generate camera URI
    fun createCameraImageUri(): Uri? {
        val resolver = context.contentResolver
        val contentValues = android.content.ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "camera_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/ByteConverter")
            }
        }
        return resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraUriTemp.value?.let { uri ->
                viewModel.addSelectedImage(context, uri)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val tempUri = createCameraImageUri()
            if (tempUri != null) {
                cameraUriTemp.value = tempUri
                cameraLauncher.launch(tempUri)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Glow Header
        AppHeaderSection()

        if (isConverting || queue.isNotEmpty()) {
            // Queue View
            ConversionQueuePanel(viewModel)
        } else {
            // Dashboard Selector Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SelectionCard(
                    modifier = Modifier.weight(1f),
                    title = "Browse Gallery",
                    subtitle = "Select multiple images",
                    icon = Icons.Default.PhotoLibrary,
                    onClick = { galleryLauncher.launch("image/*") }
                )
                SelectionCard(
                    modifier = Modifier.weight(1f),
                    title = "Camera Capture",
                    subtitle = "Take picture now",
                    icon = Icons.Default.CameraAlt,
                    onClick = {
                        val hasCameraPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.CAMERA
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        
                        if (hasCameraPermission) {
                            val tempUri = createCameraImageUri()
                            if (tempUri != null) {
                                cameraUriTemp.value = tempUri
                                cameraLauncher.launch(tempUri)
                            }
                        } else {
                            permissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    }
                )
            }

            // Drag and Drop simulated zone
            DragAndDropZone {
                galleryLauncher.launch("image/*")
            }

            // List of selected images if any
            if (selectedImages.isNotEmpty()) {
                Text(
                    text = "Selected Images (${selectedImages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedImages.forEach { uri ->
                        val meta = metadata[uri]
                        SelectedImageItemRow(
                            uri = uri,
                            meta = meta,
                            onRemove = { viewModel.removeSelectedImage(uri) }
                        )
                    }
                }

                // Configuration Panel
                ConfigurationPanel(viewModel)

                // Convert CTA Button
                GradientButton(
                    text = if (selectedImages.size > 1) "Convert All" else "Convert",
                    onClick = { viewModel.startBatchConversion(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )

                // Clear Selection Button
                OutlinedButton(
                    onClick = { viewModel.clearSelection() },
                    border = BorderStroke(1.dp, DividerDark),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear Selection", fontWeight = FontWeight.SemiBold)
                }
            } else {
                // Empty state or quick links
                QuickFavoritesSection(viewModel)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun AppHeaderSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Aesthetic minimalist custom monochrome icon/logo
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(Color(0xFF16151A), RoundedCornerShape(22.dp))
                .border(BorderStroke(1.dp, DividerDark.copy(alpha = 0.5f)), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Transform,
                contentDescription = "ByteConverter Logo",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "BYTE CONVERTER",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "SECURE LOCAL IMAGE ENGINE",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            ),
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SelectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(130.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF16151A)),
        border = BorderStroke(1.dp, DividerDark.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(CyanPrimary.copy(alpha = 0.2f), CyanPrimary.copy(alpha = 0.02f))
                        ),
                        shape = CircleShape
                    )
                    .border(1.dp, CyanPrimary.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = CyanPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DragAndDropZone(onBrowse: () -> Unit) {
    val stroke = Stroke(
        width = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF121115))
            .border(1.dp, DividerDark.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .drawBehind {
                drawRoundRect(
                    color = CyanPrimary.copy(alpha = 0.4f),
                    style = stroke,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx())
                )
            }
            .clickable(onClick = onBrowse),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(CyanPrimary.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .border(1.dp, CyanPrimary.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = "Upload",
                    tint = CyanPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "Import Images",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "Tap to browse local device storage",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }
    }
}

@Composable
fun SelectedImageItemRow(
    uri: Uri,
    meta: ImageProcessor.ImageMetadata?,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGrey80),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = uri,
                contentDescription = "Selected image preview",
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meta?.name ?: "Loading...",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta != null) {
                    Text(
                        text = "${meta.format} • ${formatFileSize(meta.size)} • ${meta.width}x${meta.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove item",
                    tint = TextSecondaryDark
                )
            }
        }
    }
}

// --- CONFIGURATION PANEL ---

@Composable
fun ConfigurationPanel(viewModel: ConversionViewModel) {
    val targetFormat by viewModel.targetFormat.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val keepOriginalResolution by viewModel.keepOriginalResolution.collectAsStateWithLifecycle()
    val resizeWidth by viewModel.resizeWidth.collectAsStateWithLifecycle()
    val resizeHeight by viewModel.resizeHeight.collectAsStateWithLifecycle()
    val customName by viewModel.customName.collectAsStateWithLifecycle()
    val removeMetadata by viewModel.removeMetadata.collectAsStateWithLifecycle()

    val formats = listOf("PNG", "JPG", "WEBP")
    val focusManager = LocalFocusManager.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGrey80),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Conversion Options",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary
            )

            // Format Selector Row
            Column {
                Text(
                    text = "Output Format",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    formats.forEach { format ->
                        val selected = targetFormat == format
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) CyanPrimary.copy(alpha = 0.15f) else Color.Black)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) CyanPrimary else DividerDark,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.setTargetFormat(format) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = format,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) CyanPrimary else Color.White
                            )
                        }
                    }
                }
            }

            // Modern, Highly Visual Quality Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
                    .border(BorderStroke(1.dp, DividerDark.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                val isPng = targetFormat == "PNG"
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Quality Adjust",
                            tint = if (isPng) TextSecondaryDark else CyanPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Compression Quality",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isPng) TextSecondaryDark else Color.White
                        )
                    }
                    
                    // Dynamic Badge Pill
                    val (badgeText, badgeBg, badgeContentColor) = when {
                        isPng -> Triple("Lossless PNG", CyanPrimary.copy(alpha = 0.15f), CyanPrimary)
                        quality <= 30 -> Triple("Eco Saver", Color(0xFFE57373).copy(alpha = 0.15f), Color(0xFFEF5350))
                        quality <= 70 -> Triple("Balanced", Color(0xFF64B5F6).copy(alpha = 0.15f), Color(0xFF42A5F5))
                        quality <= 90 -> Triple("High Quality", CyanPrimary.copy(alpha = 0.15f), CyanPrimary)
                        else -> Triple("Max Fidelity", Color(0xFF81C784).copy(alpha = 0.15f), Color(0xFF66BB6A))
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeContentColor
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPng) "Fixed at 100%" else "Slide to adjust ratio",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                    Text(
                        text = if (isPng) "100%" else "$quality%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isPng) TextSecondaryDark else CyanPrimary
                    )
                }
                
                // The Slider component itself
                Slider(
                    value = if (isPng) 100f else quality.toFloat(),
                    onValueChange = { if (!isPng) viewModel.setQuality(it.roundToInt()) },
                    valueRange = 1f..100f,
                    enabled = !isPng,
                    colors = SliderDefaults.colors(
                        thumbColor = CyanPrimary,
                        activeTrackColor = CyanPrimary,
                        inactiveTrackColor = DividerDark,
                        disabledThumbColor = DividerDark,
                        disabledActiveTrackColor = DividerDark.copy(alpha = 0.5f),
                        disabledInactiveTrackColor = DividerDark.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                
                // Visual Anchor markers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("1%", "25%", "50%", "75%", "100%").forEach { stepLabel ->
                        val stepValue = when(stepLabel) {
                            "1%" -> 1
                            "25%" -> 25
                            "50%" -> 50
                            "75%" -> 75
                            else -> 100
                        }
                        // Highlights current anchor if the quality is close/equal or if it's the current tier
                        val isHighlighted = !isPng && (
                            (stepValue == 1 && quality <= 15) ||
                            (stepValue == 25 && quality in 16..37) ||
                            (stepValue == 50 && quality in 38..62) ||
                            (stepValue == 75 && quality in 63..87) ||
                            (stepValue == 100 && quality >= 88)
                        )
                        Text(
                            text = stepLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isHighlighted) CyanPrimary else TextSecondaryDark.copy(alpha = 0.6f)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Dynamic subtext/description
                val dynamicDesc = when {
                    isPng -> "Lossless archiving: Perfect visual quality. Best for editing and source backups, though file size will remain large."
                    quality <= 30 -> "Aggressive compression: Reduces files to ultra-compact sizes. Ideal for limited storage, high-speed loading, or slow network emails."
                    quality <= 70 -> "Standard compression: Offers an optimal balance of visual quality and storage savings. Perfect for general web publishing and standard usage."
                    quality <= 90 -> "High compression: Exceptional clarity with solid file size reduction. Highly recommended for photo sharing and portfolios."
                    else -> "Maximum visual fidelity: Retains pixel-perfect details. Suitable for high-definition displays and archiving with minor compression."
                }
                
                Text(
                    text = dynamicDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Keep original resolution option
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keep Original Resolution",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Maintain exact dimensions",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                }
                Switch(
                    checked = keepOriginalResolution,
                    onCheckedChange = { viewModel.setKeepOriginalResolution(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyanPrimary,
                        checkedTrackColor = CyanPrimary.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextSecondaryDark,
                        uncheckedTrackColor = DividerDark
                    )
                )
            }

            // Custom dimensions inputs if keeping resolution is disabled
            AnimatedVisibility(
                visible = !keepOriginalResolution,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = if (resizeWidth == 0) "" else resizeWidth.toString(),
                        onValueChange = { viewModel.setResizeDimensions(it.toIntOrNull() ?: 0, resizeHeight) },
                        label = { Text("Width (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPrimary,
                            unfocusedBorderColor = DividerDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (resizeHeight == 0) "" else resizeHeight.toString(),
                        onValueChange = { viewModel.setResizeDimensions(resizeWidth, it.toIntOrNull() ?: 0) },
                        label = { Text("Height (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPrimary,
                            unfocusedBorderColor = DividerDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // EXIF metadata stripping option
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Remove Metadata",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Strip EXIF, location and device info",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                }
                Switch(
                    checked = removeMetadata,
                    onCheckedChange = { viewModel.setRemoveMetadata(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyanPrimary,
                        checkedTrackColor = CyanPrimary.copy(alpha = 0.3f),
                        uncheckedThumbColor = TextSecondaryDark,
                        uncheckedTrackColor = DividerDark
                    )
                )
            }

            // Custom rename field
            OutlinedTextField(
                value = customName,
                onValueChange = { viewModel.setCustomName(it) },
                label = { Text("Rename Converted Files (Optional)") },
                placeholder = { Text("Enter prefix name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPrimary,
                    unfocusedBorderColor = DividerDark,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// --- QUEUE PANEL & LIVE TRACKER ---

@Composable
fun ConversionQueuePanel(viewModel: ConversionViewModel) {
    val queue by viewModel.conversionQueue.collectAsStateWithLifecycle()
    val isConverting by viewModel.isConverting.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Summary statistics for completed queue
    val completedCount = queue.count { it.status == ConversionViewModel.QueueItem.Status.SUCCESS }
    val failedCount = queue.count { it.status == ConversionViewModel.QueueItem.Status.FAILED }
    val totalCount = queue.size

    val originalTotalSize = queue.sumOf { it.size }
    val convertedTotalSize = queue.sumOf { it.resultSize }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGrey80),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isConverting) "Converting Batch..." else "Processing Queue Complete",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isConverting) CyanPrimary else AccentTeal
                )
                if (isConverting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = CyanPrimary,
                        strokeWidth = 2.dp
                    )
                }
            }

            // Statistics dashboard
            if (!isConverting && completedCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                        .border(1.dp, DividerDark, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Disk Space Savings",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        val savedBytes = originalTotalSize - convertedTotalSize
                        val percentSaved = if (originalTotalSize > 0) {
                            (savedBytes.toFloat() / originalTotalSize * 100).roundToInt()
                        } else 0

                        Text(
                            text = "${percentSaved}% Space Saved",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = CyanPrimary
                        )
                        
                        Text(
                            text = "Original: ${formatFileSize(originalTotalSize)}  •  Converted: ${formatFileSize(convertedTotalSize)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Scrollable Queue list
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                queue.forEach { item ->
                    QueueItemRow(item = item)
                }
            }

            // Actions Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isConverting) {
                    OutlinedButton(
                        onClick = { viewModel.cancelConversion() },
                        border = BorderStroke(1.dp, Color(0xFFD32F2F)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel Batch", fontWeight = FontWeight.Bold)
                    }
                } else {
                    GradientButton(
                        text = "New Batch",
                        onClick = { viewModel.clearSelection() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QueueItemRow(item: ConversionViewModel.QueueItem) {
    val context = LocalContext.current
    val progressAnim by animateFloatAsState(targetValue = item.progress, label = "progress")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = "Queue image preview",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkGrey80),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Size: ${formatFileSize(item.size)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                }

                // Status Pill / Action
                when (item.status) {
                    ConversionViewModel.QueueItem.Status.QUEUED -> {
                        Text(
                            text = "Queued",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ConversionViewModel.QueueItem.Status.PROCESSING -> {
                        Text(
                            text = "Converting...",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ConversionViewModel.QueueItem.Status.SUCCESS -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatFileSize(item.resultSize),
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentTeal,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = AccentTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    ConversionViewModel.QueueItem.Status.FAILED -> {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Failed",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Progress Bar
            if (item.status == ConversionViewModel.QueueItem.Status.PROCESSING) {
                LinearProgressIndicator(
                    progress = { progressAnim },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = CyanPrimary,
                    trackColor = DividerDark,
                )
            }

            // Action row if success
            if (item.status == ConversionViewModel.QueueItem.Status.SUCCESS && item.resultUri != null) {
                Divider(color = DividerDark, thickness = 0.5.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { openFile(context, item.resultUri) },
                        colors = ButtonDefaults.textButtonColors(contentColor = CyanPrimary)
                    ) {
                        Text("Open File", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { shareFile(context, item.resultUri) },
                        colors = ButtonDefaults.textButtonColors(contentColor = CyanPrimary)
                    ) {
                        Text("Share", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

// --- QUICK FAVORITES SECTION ---

@Composable
fun QuickFavoritesSection(viewModel: ConversionViewModel) {
    val favorites by viewModel.favoriteFormats.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val defaultPairs = listOf(
        "JPG" to "PNG",
        "PNG" to "JPG",
        "JPG" to "WEBP",
        "WEBP" to "PNG",
        "PNG" to "WEBP"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Favorite Format Presets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Tap any preset to preconfigure output rules instantly",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryDark
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            items(defaultPairs) { pair ->
                val (src, dst) = pair
                var isFav by remember { mutableStateOf(false) }
                
                LaunchedEffect(favorites) {
                    viewModel.isFavorite(src, dst) { isFav = it }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clickable {
                            viewModel.setTargetFormat(dst)
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkGrey80),
                    border = BorderStroke(1.dp, if (isFav) CyanPrimary else DividerDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = src,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondaryDark
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "To",
                                tint = CyanPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = dst,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        IconButton(
                            onClick = { viewModel.toggleFavorite(src, dst) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) CyanPrimary else TextSecondaryDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 2: CONVERSION HISTORY ---

@Composable
fun HistoryTabScreen(viewModel: ConversionViewModel) {
    val history by viewModel.conversionHistory.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Conversion History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${history.size} files converted on-device",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }
            if (history.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearHistory() }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear History",
                        tint = Color(0xFFD32F2F)
                    )
                }
            }
        }

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "Empty History",
                        tint = DividerDark,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "History Empty",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondaryDark
                    )
                    Text(
                        text = "Converted files appear here automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(history) { item ->
                    HistoryItemRow(item = item, context = context, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun HistoryItemRow(
    item: ConversionHistory,
    context: Context,
    viewModel: ConversionViewModel
) {
    var showCompareDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGrey80),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = item.sourceFormat,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Converted to",
                            tint = CyanPrimary,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = item.targetFormat,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Date stamp
                val dateStr = remember(item.timestamp) {
                    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                    sdf.format(Date(item.timestamp))
                }
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }

            if (item.isSuccess) {
                Divider(color = DividerDark, thickness = 0.5.dp)
                
                val savedBytes = item.originalSize - item.convertedSize
                val percentSaved = if (item.originalSize > 0) {
                    (savedBytes.toFloat() / item.originalSize * 100).roundToInt()
                } else 0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Original: ${formatFileSize(item.originalSize)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = DividerDark
                        )
                        Text(
                            text = "Saved: $percentSaved%",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Options block
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.convertedUri.isNotBlank()) {
                            IconButton(
                                onClick = { showCompareDialog = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Compare,
                                    contentDescription = "Compare original and converted",
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { openFile(context, Uri.parse(item.convertedUri)) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = "Open converted image",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { shareFile(context, Uri.parse(item.convertedUri)) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share image",
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.deleteHistoryById(item.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete",
                                tint = TextSecondaryDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Conversion Failed: ${item.errorMessage ?: "Unknown error"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD32F2F)
                )
            }
        }
    }

    if (showCompareDialog) {
        CompareImageDialog(
            originalUri = Uri.parse(item.originalUri),
            convertedUri = Uri.parse(item.convertedUri),
            onDismiss = { showCompareDialog = false }
        )
    }
}

// --- IMAGE COMPARATIVE DIALOG ---

@Composable
fun CompareImageDialog(
    originalUri: Uri,
    convertedUri: Uri,
    onDismiss: () -> Unit
) {
    var showConverted by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visual Comparison",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Interactive Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (!showConverted) CyanPrimary else Color.Transparent)
                            .clickable { showConverted = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Original Image",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!showConverted) AmoledBlack else Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (showConverted) CyanPrimary else Color.Transparent)
                            .clickable { showConverted = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Converted Image",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showConverted) AmoledBlack else Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = if (showConverted) convertedUri else originalUri,
                        contentDescription = "Comparative Previews",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                Text(
                    text = "Tap options above to compare quality. Compression uses state-of-the-art native platform codecs offline.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// --- TAB 3: MORE / SETTINGS & ABOUT ---

@Composable
fun MoreTabScreen(viewModel: ConversionViewModel) {
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var userRating by remember { mutableStateOf(0) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Preferences",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        // Preferences Group
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column {
                PreferenceRow(
                    icon = Icons.Default.Language,
                    title = "Language Support",
                    subtitle = language,
                    onClick = { showLanguageDialog = true }
                )
                Divider(color = DividerDark, thickness = 0.5.dp)
                PreferenceRow(
                    icon = Icons.Default.StarOutline,
                    title = "Rate ByteConverter",
                    subtitle = "Show support on Play Store",
                    onClick = { showRateDialog = true }
                )
            }
        }

        Text(
            text = "About",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        // About Group
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Transform,
                            contentDescription = "Logo",
                            tint = AmoledBlack,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ByteConverter Pro",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "v1.0.0 Stable Build",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark
                        )
                    }
                }

                Text(
                    text = "A modern offline-first utility that processes images locally with complete hardware acceleration. Your files never leave your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    lineHeight = 18.sp
                )

                Divider(color = DividerDark, thickness = 0.5.dp)

                Text(
                    text = "Privacy Compliant • No Internet Required • No Analytics • Pure Local Engine",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Modal Dialogs
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = language,
            onSelect = {
                viewModel.setLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showRateDialog) {
        RateAppDialog(
            onRate = { rating ->
                userRating = rating
                showRateDialog = false
            },
            onDismiss = { showRateDialog = false }
        )
    }
}

@Composable
fun PreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = CyanPrimary,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Go",
            tint = TextSecondaryDark
        )
    }
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf("English", "Español", "Deutsch", "Français", "Português")
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select Language",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(lang) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            if (lang == currentLanguage) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RateAppDialog(
    onRate: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var rating by remember { mutableStateOf(0) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey80),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Rate ByteConverter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "If you find our offline tool helpful, please leave us a 5-star rating!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )

                // Interactive Stars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        val active = i <= rating
                        IconButton(
                            onClick = { rating = i },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "$i Stars",
                                tint = if (active) CyanPrimary else TextSecondaryDark,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, DividerDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Later")
                    }
                    GradientButton(
                        text = "Submit",
                        onClick = { onRate(rating) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// --- CORE CUSTOM COMPONENTS ---

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(CyanPrimary, CyanSecondary)
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = AmoledBlack
        )
    }
}

// --- MEDIA LAUNCH UTIL FUNCTIONS ---

private fun openFile(context: Context, uri: Uri) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, context.contentResolver.getType(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun shareFile(context: Context, uri: Uri) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = context.contentResolver.getType(uri) ?: "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Image"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
    return String.format(Locale.US, "%.1f %s", bytes / 1024.0.pow(digitGroups.toDouble()), units[digitGroups])
}
