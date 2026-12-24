package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
import vault.local.DeclarationCheck
import vault.local.LocalSession
import vault.local.ReportDeclarations
import vault.local.db.LocalReport
import vault.ui.AppContainer
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader
import vault.ui.verify.DeclarationCard
import vault.ui.verify.SignerKnown

// Null items: this version has none that can be read.
private class Declarations(val items: List<DeclarationCheck>?, val known: Set<String>)

// Read only when the user opens the advanced options, because every
// signature is checked again. Without `onDeclare` they are only shown: new
// ones go to the current version.
@Composable
internal fun DeclarationsSection(container: AppContainer, report: LocalReport, onDeclare: (() -> Unit)?) {
    val data = rememberLoader(report.id) { declarations(container.session, report) }
    SectionTitle(DeclarationStrings.section)
    SupportingText(DeclarationStrings.sectionHelp)
    LoadedContent(data, skeleton = { LoadingSkeleton { SkeletonCard { SkeletonLine(0.6f); SkeletonLine(0.4f) } } }) { value ->
        val items = value.items
        if (items == null) {
            SupportingText(DeclarationStrings.notSupported)
        } else {
            if (items.isEmpty()) SupportingText(DeclarationStrings.none)
            items.forEach { item ->
                DeclarationCard(
                    item,
                    known = when (item.keyId) {
                        report.signerKeyId -> SignerKnown.THIS_PHONE
                        in value.known -> SignerKnown.COMPARED
                        else -> SignerKnown.UNKNOWN
                    },
                )
            }
            if (onDeclare != null) SecondaryButton(DeclarationStrings.register, onDeclare, icon = Icons.Outlined.EditNote)
        }
    }
}

private suspend fun declarations(session: LocalSession, report: LocalReport): Declarations {
    val items = try {
        ReportDeclarations(session.db, session.filesDir, session.signer).check(report)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    return Declarations(items, session.trust.list().map { it.keyId }.toSet())
}
