package uk.co.aaronburt.mapapp.map

import android.view.MotionEvent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.max
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.people.Household
import uk.co.aaronburt.mapapp.people.LocalPictures
import uk.co.aaronburt.mapapp.people.Location
import uk.co.aaronburt.mapapp.people.MarkerIcons
import uk.co.aaronburt.mapapp.people.Markers
import uk.co.aaronburt.mapapp.people.PeopleHeader
import uk.co.aaronburt.mapapp.people.PeopleList
import uk.co.aaronburt.mapapp.people.Person
import uk.co.aaronburt.mapapp.people.PersonCarousel
import uk.co.aaronburt.mapapp.people.PersonDetailsSheet
import uk.co.aaronburt.mapapp.people.openInMapApp
import uk.co.aaronburt.mapapp.ui.AppTheme
import uk.co.aaronburt.mapapp.ui.toComposeColor

private const val STREET_ZOOM = 14.0
private const val CLOSEST_FRAME = 16.0
private const val FRAME_PADDING = 72
private val PEEK = 66.dp
private val EDGE = 10.dp
private val CONTROLS_INSET = 6.dp
private val CREDIT_LIFT = 8.dp
private val LIST_HEIGHT = 360.dp
private const val COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    preferences: MapPreferences,
    household: Household?,
    offline: Boolean,
    onSettings: () -> Unit,
) {
    val mapView = rememberMapView()
    val activity = LocalActivity.current
    val theme = remember { preferences.theme }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var showCredit by rememberSaveable { mutableStateOf(true) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var position by remember { mutableStateOf(preferences.position) }
    var framed by rememberSaveable { mutableStateOf(preferences.hasPosition) }
    val selected = household?.visible?.firstOrNull { it.id == selectedId }
    var detailing by rememberSaveable { mutableStateOf(false) }
    val lastSeen = offline || household?.stale == true
    val sheet = rememberBottomSheetScaffoldState()
    val scope = rememberCoroutineScope()
    val icons = remember(activity) { activity?.let(::MarkerIcons) }

    val context = LocalContext.current
    val open: (Person) -> Unit = { openInMapApp(context, it) }
    val openMarker by rememberUpdatedState { id: String ->
        household?.visible?.firstOrNull { it.id == id }?.let(open)
    }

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
            ready.addOnCameraMoveListener { ready.position()?.let { position = it } }
            ready.addOnCameraIdleListener {
                ready.position()?.let {
                    position = it
                    if (framed) preferences.position = it
                }
            }
            ready.addOnMapClickListener { point ->
                val touch = ready.projection.toScreenLocation(point)
                selectedId = ready.queryRenderedFeatures(touch, MapStyle.PEOPLE).lastOrNull()?.getStringProperty("person")
                selectedId != null
            }
            ready.addOnMapLongClickListener { point ->
                val touch = ready.projection.toScreenLocation(point)
                val id = ready.queryRenderedFeatures(touch, MapStyle.PEOPLE).lastOrNull()?.getStringProperty("person")
                id?.let(openMarker)
                id != null
            }
            map = ready
        }
        onDispose { map = null }
    }

    LaunchedEffect(map, theme) {
        style = null
        map?.setStyle(Style.Builder().fromJson(MapStyle.json(theme, preferences.tileJson))) { style = it }
    }

    LaunchedEffect(map, household) {
        val ready = map ?: return@LaunchedEffect
        val places = household?.let { it.visible.mapNotNull(Person::location) + listOfNotNull(it.home) }.orEmpty().distinct()
        if (framed || places.isEmpty()) return@LaunchedEffect
        framed = true
        ready.moveCamera(
            if (places.size == 1) {
                CameraUpdateFactory.newLatLngZoom(places[0].toLatLng(), STREET_ZOOM)
            } else {
                val side = (FRAME_PADDING * mapView.resources.displayMetrics.density).toInt()
                val bounds = LatLngBounds.fromLatLngs(places.map { it.toLatLng() })
                val camera = ready.getCameraForLatLngBounds(bounds, intArrayOf(side, side * 2, side, side * 2))
                CameraUpdateFactory.newLatLngZoom(
                    camera?.target ?: bounds.center,
                    (camera?.zoom ?: STREET_ZOOM).coerceAtMost(CLOSEST_FRAME),
                )
            },
        )
    }

    fun show(location: Location) {
        map?.let { it.animateCamera(CameraUpdateFactory.newLatLngZoom(location.toLatLng(), max(it.cameraPosition.zoom, STREET_ZOOM))) }
    }

    BackHandler(selected != null) { selectedId = null }

    AppTheme(theme, mapChrome = true) {
        val ring = MaterialTheme.colorScheme.onSurface.toArgb()
        val homeColor = MaterialTheme.colorScheme.surface.toArgb()
        val pictures = LocalPictures.current
        LaunchedEffect(style, household, selectedId, lastSeen, ring, homeColor, pictures) {
            val ready = style ?: return@LaunchedEffect
            val drawn = icons ?: return@LaunchedEffect
            val colors = household?.let(Markers::colors).orEmpty()
            ready.addImage(Markers.HOME_ICON, drawn.home(ring, homeColor))
            household?.visible.orEmpty().forEach { person ->
                val on = person.id == selectedId
                val picture = person.picture?.let(pictures::get)
                ready.addImage(
                    Markers.icon(person, on, lastSeen, pictures.keys),
                    drawn.person(person.initial, colors.getValue(person.id), lastSeen, ring.takeIf { on }, picture),
                )
            }
            ready.getSourceAs<GeoJsonSource>(MapStyle.PEOPLE)
                ?.setGeoJson(Markers.geoJson(household, selectedId, lastSeen, pictures.keys).toString())
        }
        Box(Modifier.fillMaxSize().background(theme.map.land.toComposeColor())) {
            val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            BottomSheetScaffold(
                scaffoldState = sheet,
                sheetPeekHeight = if (selected == null) PEEK + navigation else 0.dp,
                sheetDragHandle = null,
                containerColor = Color.Transparent,
                sheetContainerColor = MaterialTheme.colorScheme.surface,
                sheetContent = {
                    val expanded = sheet.bottomSheetState.targetValue == SheetValue.Expanded
                    PeopleHandle()
                    PeopleHeader(household, expanded) {
                        scope.launch {
                            if (expanded) sheet.bottomSheetState.partialExpand() else sheet.bottomSheetState.expand()
                        }
                    }
                    PeopleList(household, lastSeen, Modifier.heightIn(max = LIST_HEIGHT), onOpen = open) { person ->
                        selectedId = person.id
                        person.location?.let(::show)
                        scope.launch { sheet.bottomSheetState.partialExpand() }
                    }
                    Spacer(Modifier.height(navigation))
                },
            ) { bars ->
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
                Box(Modifier.fillMaxSize().padding(bars).consumeWindowInsets(bars).safeDrawingPadding().padding(EDGE)) {
                    AnimatedVisibility(
                        visible = showCredit,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopStart).offset(y = -CREDIT_LIFT),
                    ) { Credit(preferences.tilesCredit.takeIf { preferences.customTiles && it.isNotBlank() }) }
                    FloatingActionButton(
                        onClick = onSettings,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.TopEnd).size(48.dp),
                    ) { Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings)) }
                    if (offline) OfflineChip(Modifier.align(Alignment.TopCenter).padding(top = 68.dp))
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(CONTROLS_INSET),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            ScaleBar(position)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ZoomButton("+", stringResource(R.string.zoom_in)) {
                                    map?.animateCamera(CameraUpdateFactory.zoomIn())
                                }
                                ZoomButton("−", stringResource(R.string.zoom_out)) {
                                    map?.animateCamera(CameraUpdateFactory.zoomOut())
                                }
                                household?.home?.let { home ->
                                    FloatingActionButton(
                                        onClick = { show(home) },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                    ) { Icon(painterResource(R.drawable.ic_center), stringResource(R.string.center_on_home)) }
                                }
                            }
                        }
                        if (selected != null && household != null) {
                            PersonCarousel(
                                selected = selected,
                                household = household,
                                offline = lastSeen,
                                overflow = EDGE + CONTROLS_INSET,
                                onSelect = {
                                    selectedId = it.id
                                    it.location?.let(::show)
                                },
                                onOpen = open,
                                onDetails = { detailing = true },
                                onClose = { selectedId = null },
                            )
                        }
                    }
                }
            }
            if (detailing && selected != null && household != null) {
                PersonDetailsSheet(selected, household, lastSeen) { detailing = false }
            }
            if (selected == null) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(navigation).background(MaterialTheme.colorScheme.surface))
            }
        }
    }
}

private fun MapLibreMap.position(): MapPosition? =
    cameraPosition.let { camera -> camera.target?.let { MapPosition(it.latitude, it.longitude, camera.zoom) } }

private fun Location.toLatLng() = LatLng(latitude, longitude)

@Composable
private fun PeopleHandle() {
    Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
    }
}

@Composable
private fun OfflineChip(modifier: Modifier) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.inverseSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(R.drawable.ic_offline), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.offline), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun Credit(custom: String?) {
    val uriHandler = LocalUriHandler.current
    Surface(
        onClick = { uriHandler.openUri(COPYRIGHT_URL) },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            custom ?: stringResource(R.string.osm_credit),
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
fun ThemeSheet(
    selected: MapTheme,
    onSelect: (MapTheme) -> Unit,
    onDismiss: () -> Unit,
) {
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
