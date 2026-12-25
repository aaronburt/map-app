package uk.co.aaronburt.mapapp.map

import android.view.MotionEvent
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.ui.toComposeColor

private const val COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

@Composable
fun MapScreen(preferences: MapPreferences) {
    var theme by remember { mutableStateOf(preferences.theme) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var showCredit by rememberSaveable { mutableStateOf(true) }
    val mapView = rememberMapView()
    val activity = LocalActivity.current

    DisposableEffect(mapView, activity) {
        val listener = MapView.OnDidBecomeIdleListener {
            if (map?.style?.isFullyLoaded == true) activity?.reportFullyDrawn()
        }
        mapView.addOnDidBecomeIdleListener(listener)
        onDispose { mapView.removeOnDidBecomeIdleListener(listener) }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { ready ->
            val start = preferences.position
            ready.cameraPosition = CameraPosition.Builder()
                .target(LatLng(start.latitude, start.longitude))
                .zoom(start.zoom)
                .build()
            ready.uiSettings.isLogoEnabled = false
            ready.uiSettings.isAttributionEnabled = false
            ready.uiSettings.isRotateGesturesEnabled = false
            ready.uiSettings.isTiltGesturesEnabled = false
            ready.addOnCameraIdleListener {
                val camera = ready.cameraPosition
                camera.target?.let {
                    preferences.position = MapPosition(it.latitude, it.longitude, camera.zoom)
                }
            }
            map = ready
        }
        onDispose { map = null }
    }

    LaunchedEffect(map, theme) {
        map?.setStyle(Style.Builder().fromJson(MapStyle.json(theme)))
    }

    AppTheme(theme) {
        Box(Modifier.fillMaxSize().background(theme.map.land.toComposeColor())) {
            AndroidView(
                factory = {
                    mapView.apply {
                        setOnTouchListener { _, event ->
                            if (event.actionMasked == MotionEvent.ACTION_DOWN) showCredit = false
                            false
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                AnimatedVisibility(
                    visible = showCredit,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopStart),
                ) { Credit() }
                ExtendedFloatingActionButton(
                    onClick = {
                        picking = true
                        showCredit = false
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) { Text(stringResource(theme.label)) }
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ZoomButton("+", stringResource(R.string.zoom_in)) {
                        map?.animateCamera(CameraUpdateFactory.zoomIn())
                    }
                    ZoomButton("−", stringResource(R.string.zoom_out)) {
                        map?.animateCamera(CameraUpdateFactory.zoomOut())
                    }
                }
            }
        }
        if (picking) {
            ThemeSheet(
                selected = theme,
                onSelect = {
                    theme = it
                    preferences.theme = it
                },
                onDismiss = { picking = false },
            )
        }
    }
}

@Composable
private fun Credit() {
    val uriHandler = LocalUriHandler.current
    Surface(
        onClick = { uriHandler.openUri(COPYRIGHT_URL) },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            stringResource(R.string.osm_credit),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ZoomButton(symbol: String, description: String, onClick: () -> Unit) {
    SmallFloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(symbol, fontSize = 24.sp, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSheet(selected: MapTheme, onSelect: (MapTheme) -> Unit, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.selectableGroup().padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.map_theme),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            MapTheme.entries.forEach { theme ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(theme == selected, role = Role.RadioButton) { onSelect(theme) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(theme.map.land.toComposeColor(), CircleShape)
                            .border(6.dp, theme.map.water.toComposeColor(), CircleShape),
                    )
                    Text(stringResource(theme.label), Modifier.weight(1f))
                    RadioButton(selected = theme == selected, onClick = null)
                }
            }
            TextButton(
                onClick = { uriHandler.openUri(COPYRIGHT_URL) },
                modifier = Modifier.padding(horizontal = 12.dp),
            ) { Text(stringResource(R.string.map_credits)) }
        }
    }
}
