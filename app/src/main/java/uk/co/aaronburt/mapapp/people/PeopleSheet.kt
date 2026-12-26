package uk.co.aaronburt.mapapp.people

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.co.aaronburt.mapapp.R
import uk.co.aaronburt.mapapp.ui.toComposeColor

private const val FACES = 5

@Composable
fun PeopleHeader(household: Household?, expanded: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .semantics { stateDescription = state }
            .height(50.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.people), style = MaterialTheme.typography.titleLarge)
        if (household != null) {
            val colors = Markers.colors(household)
            Row(
                horizontalArrangement = Arrangement.spacedBy((-8).dp),
                modifier = Modifier.alpha(if (expanded) 0f else 1f).clearAndSetSemantics {},
            ) {
                household.visible.take(FACES).forEach { person ->
                    Box(Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(2.dp)) {
                        Face(person, colors.getValue(person.id), 30.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleList(
    household: Household?,
    offline: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (Person) -> Unit,
    onSelect: (Person) -> Unit,
) {
    LazyColumn(modifier) {
        val people = household?.visible.orEmpty()
        if (household != null && household.people.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_people),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        items(people, key = Person::id) { person ->
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onLongClickLabel = stringResource(R.string.open_in_map_app),
                        onLongClick = { onOpen(person) },
                    ) { onSelect(person) }
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) { household?.let { PersonDetails(person, it, offline) } }
        }
        item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
    }
}

private val PEEK_WIDTH = 12.dp
private val PULL = 24.dp
private val CARD_GAP = 8.dp

@Composable
fun PersonCarousel(
    selected: Person,
    household: Household,
    offline: Boolean,
    overflow: Dp,
    onSelect: (Person) -> Unit,
    onOpen: (Person) -> Unit,
    onDetails: () -> Unit,
    onClose: () -> Unit,
) {
    val people = household.visible
    if (people.size < 2) {
        PersonCard(selected, household, offline, onOpen = onOpen, onDetails = onDetails, onClose = onClose)
        return
    }
    key(people.map(Person::id)) {
        val index = people.indexOfFirst { it.id == selected.id }
        val middle = Int.MAX_VALUE / 2
        val pager = rememberPagerState(middle - middle % people.size + index) { Int.MAX_VALUE }
        val current by rememberUpdatedState(selected.id)
        val latest by rememberUpdatedState(people)
        val select by rememberUpdatedState(onSelect)

        LaunchedEffect(index) {
            val shown = pager.currentPage % people.size
            if (shown != index) pager.scrollToPage(pager.currentPage - shown + index)
        }
        LaunchedEffect(pager) {
            snapshotFlow { pager.settledPage }.collect { page ->
                val person = latest[page % latest.size]
                if (person.id != current) select(person)
            }
        }
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = PEEK_WIDTH + CARD_GAP),
            pageSpacing = CARD_GAP,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.layout { measurable, constraints ->
                val extra = overflow.roundToPx()
                val width = constraints.maxWidth + extra * 2
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
            },
        ) { page ->
            PersonCard(latest[page % latest.size], household, offline, onOpen = onOpen, onDetails = onDetails, onClose = onClose)
        }
    }
}

@Composable
fun PersonCard(
    person: Person,
    household: Household,
    offline: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (Person) -> Unit,
    onDetails: () -> Unit,
    onClose: () -> Unit,
) {
    val pulled by rememberUpdatedState(onDetails)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .pointerInput(Unit) {
                    var travelled = 0f
                    detectVerticalDragGestures(
                        onDragStart = { travelled = 0f },
                        onDragEnd = { if (travelled < -PULL.toPx()) pulled() },
                    ) { change, amount ->
                        change.consume()
                        travelled += amount
                    }
                }
                .combinedClickable(
                    onClickLabel = stringResource(R.string.show_details),
                    onLongClickLabel = stringResource(R.string.open_in_map_app),
                    onLongClick = { onOpen(person) },
                    onClick = onDetails,
                )
                .padding(start = 16.dp, end = 4.dp, bottom = 12.dp),
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PersonDetails(person, household, offline)
                IconButton(onClose) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) }
            }
            Chips(person.extras)
        }
    }
}

@Composable
private fun Chips(extras: Extras) {
    if (extras.battery == null && extras.activity == null) return
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        extras.battery?.let {
            val icon = if (extras.charging) R.drawable.ic_bolt else R.drawable.ic_battery
            val label = if (extras.charging) R.string.charging else R.string.battery
            Chip(icon, label, stringResource(R.string.percent, it))
        }
        extras.activity?.let { Chip(R.drawable.ic_walk, R.string.activity, it) }
    }
}

@Composable
private fun Chip(@DrawableRes icon: Int, @StringRes label: Int, text: String) {
    Row(
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RowScope.PersonDetails(person: Person, household: Household, offline: Boolean) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Face(person, Markers.colors(household).getValue(person.id), 42.dp)
    Column(Modifier.weight(1f)) {
        Text(person.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(placeText(person), style = MaterialTheme.typography.bodyMedium, color = quiet)
        if (offline) Text(lastUpdatedText(person.updated), style = MaterialTheme.typography.bodySmall, color = quiet)
    }
    Column(horizontalAlignment = Alignment.End) {
        homeDistanceText(person, household.home)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        if (!offline) Text(agoText(person.updated), style = MaterialTheme.typography.bodySmall, color = quiet)
    }
}

@Composable
internal fun Face(person: Person, color: String, size: Dp) {
    val picture = person.picture?.let(LocalPictures.current::get)
    if (picture != null) {
        Image(
            bitmap = picture.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape),
        )
        return
    }
    Box(
        modifier = Modifier.size(size).background(color.toComposeColor(), CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(person.initial, color = Color.White, fontSize = if (size > 40.dp) 18.sp else 14.sp)
    }
}
