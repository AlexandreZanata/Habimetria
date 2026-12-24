package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import vault.local.KIND_TECHNICAL
import vault.local.ResponsibilityDocument
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.ReportHandOff

// What a professional still does with a finished Inspection. Other kinds
// see the signing step only when a signed copy is already kept here.
@Composable
internal fun TechnicalExtras(container: AppContainer, data: ConcludedData, status: ReportStatus, onSign: () -> Unit) {
    val technical = data.card.inspection.kind == KIND_TECHNICAL
    val document = data.details?.responsibilityDocument.takeIf { technical }
    val signing = technical || data.reports?.hasSignedCopy == true
    if (document == null && !signing) return
    SectionTitle(ConcludedStrings.technicalDocuments)
    RowsCard {
        if (document != null) ResponsibilityRow(container, data, document)
        if (document != null && signing) RowDivider()
        if (signing) {
            val ready = status is ReportStatus.Ready
            ActionRow(
                ConcludedStrings.sign, onSign,
                icon = Icons.Outlined.Draw, enabled = ready,
                supporting = if (ready) ConcludedStrings.signHelp else ConcludedStrings.signNeedsPdf,
            )
        }
    }
}

@Composable
private fun ResponsibilityRow(container: AppContainer, data: ConcludedData, document: ResponsibilityDocument) {
    val action = rememberActionRunner()
    var problem by remember { mutableStateOf<String?>(null) }
    val type = data.details?.responsibilityType.orEmpty()
    val handOff = remember(container) { ReportHandOff(container.session, container.documents) }
    ActionRow(
        ConcludedStrings.shareResponsibility(type),
        {
            action.run {
                problem = null
                val latest = data.reports?.latest
                val name = responsibilityFileName(type, handOff.fileName(data.card.inspection.id, 1, "pdf"))
                try {
                    shareResponsibility(container, document, latest?.id, name)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    problem = fileFailureText(e, ConcludedStrings.responsibilityAltered)
                }
            }
        },
        icon = Icons.Outlined.Description, enabled = !action.busy,
    )
    ErrorNotice(problem ?: action.error)
}
