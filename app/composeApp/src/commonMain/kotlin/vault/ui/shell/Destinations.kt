package vault.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import vault.nav.Route
import vault.ui.Strings
import vault.ui.brand.brand

private data class DestinationItem(val root: Route, val label: String, val icon: ImageVector)

private val destinations = listOf(
    DestinationItem(Route.Home, Strings.inspections, Icons.AutoMirrored.Outlined.Assignment),
    DestinationItem(Route.Properties, Strings.properties, Icons.Outlined.Apartment),
    DestinationItem(Route.Settings, Strings.settings, Icons.Outlined.Settings),
)

// Bottom bar for compact windows. Selection uses shape and semantics as
// well as color.
@Composable
internal fun DestinationsBar(selected: Route, onSelect: (Route) -> Unit) {
    val brand = MaterialTheme.brand
    Row(
        Modifier.fillMaxWidth().background(brand.chrome)
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(horizontal = 12.dp, vertical = 6.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        destinations.forEach { item ->
            val active = selected == item.root
            val ink = if (active) brand.onChromeTile else brand.onChrome
            Column(
                Modifier.weight(1f).heightIn(min = 52.dp).clip(MaterialTheme.shapes.medium)
                    .background(if (active) brand.chromeTile else Color.Transparent)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(item.root) })
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(item.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                BarLabel(item.label, ink)
            }
        }
    }
}

// Three words share the width of the phone: past this scale "Vistorias"
// would break in two on a narrow screen. The rest of the app has no limit.
private const val MAX_LABEL_SCALE = 1.5f

@Composable
private fun BarLabel(text: String, color: Color) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_SCALE))) {
        Text(text, color = color, textAlign = TextAlign.Center, maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun DestinationsRail(selected: Route, onSelect: (Route) -> Unit) {
    val brand = MaterialTheme.brand
    NavigationRail(containerColor = brand.chrome, contentColor = brand.onChrome) {
        destinations.forEach { item ->
            NavigationRailItem(
                selected = selected == item.root,
                onClick = { onSelect(item.root) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = brand.onChromeTile,
                    selectedTextColor = brand.onChrome,
                    indicatorColor = brand.chromeTile,
                    unselectedIconColor = brand.onChrome,
                    unselectedTextColor = brand.onChrome,
                ),
            )
        }
    }
}
