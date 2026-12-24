package vault.ui

import androidx.compose.runtime.Composable
import vault.nav.Route
import vault.ui.account.AccountScreen
import vault.ui.account.AccountStrings
import vault.ui.compare.CompareScreen
import vault.ui.concluded.ConcludedPhotosScreen
import vault.ui.concluded.ConcludedScreen
import vault.ui.data.MyDataScreen
import vault.ui.data.ReportDataScreen
import vault.ui.drive.DriveStrings
import vault.ui.drive.GoogleDriveScreen
import vault.ui.home.HomeScreen
import vault.ui.photos.RoomScreen
import vault.ui.photos.RoomsScreen
import vault.ui.property.OccurrencesScreen
import vault.ui.property.PropertyDetailScreen
import vault.ui.property.PropertyListScreen
import vault.ui.review.ReviewScreen
import vault.ui.settings.AboutScreen
import vault.ui.settings.FindingProblemsScreen
import vault.ui.settings.HelpScreen
import vault.ui.settings.LicensesScreen
import vault.ui.settings.PrivacyScreen
import vault.ui.settings.RoomPresetsScreen
import vault.ui.settings.SettingsScreen
import vault.ui.start.NewInspectionScreen
import vault.ui.verify.VerifyReportScreen

// The only place that maps a route to its screen.
@Composable
internal fun RouteContent(container: AppContainer, route: Route) = when (route) {
    Route.Home -> HomeScreen(container)
    Route.Properties -> PropertyListScreen(container)
    Route.Settings -> SettingsScreen(container)
    is Route.NewInspection -> NewInspectionScreen(container, route.propertyId)
    is Route.Rooms -> RoomsScreen(container, route.inspectionId)
    is Route.Room -> RoomScreen(container, route.inspectionId, route.roomId, route.label)
    is Route.Review -> ReviewScreen(container, route.inspectionId)
    is Route.ReportData -> ReportDataScreen(container, route.inspectionId, route.field)
    is Route.Concluded -> ConcludedScreen(container, route.inspectionId)
    is Route.ConcludedPhotos -> ConcludedPhotosScreen(container, route.inspectionId)
    is Route.Compare -> CompareScreen(container, route.exitInspectionId)
    is Route.VerifyReport -> VerifyReportScreen(container, route.inspectionId)
    is Route.PropertyDetail -> PropertyDetailScreen(container, route.propertyId)
    is Route.Occurrences -> OccurrencesScreen(container, route.propertyId, route.inspectionId)
    Route.MyData -> MyDataScreen(container)
    Route.RoomPresets -> RoomPresetsScreen(container)
    Route.FindingProblems -> FindingProblemsScreen(container)
    Route.GoogleDrive -> GoogleDriveScreen(container)
    Route.Help -> HelpScreen(container)
    Route.Privacy -> PrivacyScreen(container)
    Route.About -> AboutScreen(container)
    Route.Licenses -> LicensesScreen()
    Route.Account -> AccountScreen(container)
}

internal fun routeTitle(route: Route): String = when (route) {
    Route.Home -> Strings.appName.lowercase()
    Route.Properties -> Strings.properties
    Route.Settings -> Strings.settings
    is Route.NewInspection -> Strings.newInspection
    is Route.Concluded -> "Vistoria"
    is Route.ConcludedPhotos -> "Fotos e problemas"
    is Route.Compare -> "Entrada e saída"
    is Route.VerifyReport -> "Conferir relatório"
    is Route.PropertyDetail -> "Imóvel"
    is Route.Occurrences -> "Problemas depois da vistoria"
    Route.MyData -> "Meus dados"
    Route.RoomPresets -> "Cômodos sugeridos"
    Route.FindingProblems -> "Tipos de problema"
    Route.GoogleDrive -> DriveStrings.name
    Route.Help -> "Ajuda"
    Route.Privacy -> "Privacidade"
    Route.About -> "Sobre"
    Route.Licenses -> "Licenças"
    Route.Account -> AccountStrings.name
    is Route.Rooms, is Route.Room, is Route.Review, is Route.ReportData -> ""
}
