package vault.ui.verify

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.TrustStore
import vault.local.db.TrustedIssuer
import vault.ui.components.BodyText
import vault.ui.components.Notice
import vault.ui.components.PanelCard
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// The answer, what failed, who issued it and what was declared. Numbers
// and codes stay behind "Detalhes técnicos".
@Composable
internal fun CheckResult(check: ReportCheck, local: Boolean, trust: TrustStore, issuers: List<TrustedIssuer>, onTrustChanged: () -> Unit) {
    val verdict = verdictText(check, local)
    var comparing by rememberSaveable { mutableStateOf<String?>(null) }
    Notice(verdict.body, verdict.kind, title = verdict.title)
    if (verdict.problems.isNotEmpty()) {
        SectionTitle(VerifyStrings.foundTitle)
        PanelCard { verdict.problems.forEach { BodyText(it) } }
    }
    val signer = check.signerKeyId
    if (!local && signer != null) {
        IssuerSection(
            issuers.firstOrNull { it.keyId == signer },
            onCompare = if (check.signatureValid) ({ comparing = signer }) else null,
        )
    }
    if (check.declarations.isNotEmpty()) SectionTitle(VerifyStrings.declarations)
    check.declarations.forEach { item ->
        // The issuer's own key is compared above, once.
        val sameDevice = item.keyId == signer
        DeclarationCard(
            item,
            known = when {
                local && sameDevice -> SignerKnown.THIS_PHONE
                issuers.any { it.keyId == item.keyId } -> SignerKnown.COMPARED
                else -> SignerKnown.UNKNOWN
            },
            onCompare = if (sameDevice) null else ({ comparing = item.keyId }),
        )
    }
    CheckDetails(check)
    comparing?.let { keyId ->
        val declared = check.declarations.firstOrNull { it.keyId == keyId }?.takeIf { keyId != signer }
        CompareCodeSheet(
            trust, keyId,
            // Brazilian certificates append the holder's CPF to the name.
            suggestedName = declared?.certificate?.let { certificateHolder(it.subject).substringBefore(':') }
                ?: declared?.actorName.orEmpty(),
            ofDevice = declared?.certificate == null,
            onDismiss = { comparing = null },
            onSaved = onTrustChanged,
        )
    }
}

@Composable
private fun CheckDetails(check: ReportCheck) {
    if (!check.readable) return
    var open by rememberSaveable { mutableStateOf(false) }
    RowsCard {
        DisclosureRow(VerifyStrings.technicalDetails, open, { open = !open })
        if (open) DetailLines(detailLines(check), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
    }
}

internal fun detailLines(check: ReportCheck): List<DetailLine> = listOfNotNull(
    DetailLine(VerifyStrings.detailPdf, VerifyStrings.status(check.pdf)),
    DetailLine(VerifyStrings.detailReceipt, VerifyStrings.status(check.receipt)),
    DetailLine(VerifyStrings.detailData, VerifyStrings.status(check.data)),
    DetailLine(VerifyStrings.detailPhotos, VerifyStrings.photoCounts(check.photos)),
    DetailLine(VerifyStrings.detailSignature, if (check.signatureValid) VerifyStrings.matches else VerifyStrings.doesNotMatch),
    DetailLine(
        VerifyStrings.detailDeclarations,
        when {
            !check.declarationsIntact -> VerifyStrings.doesNotMatch
            check.declarations.isEmpty() -> VerifyStrings.none
            else -> VerifyStrings.declarationCount(check.declarations.size)
        },
    ),
    check.signerKeyId?.let { DetailLine(VerifyStrings.deviceCode, deviceCode(it)) },
)

@Composable
internal fun CheckLimits() {
    SectionTitle(VerifyStrings.showsTitle)
    SupportingText(VerifyStrings.shows)
    SectionTitle(VerifyStrings.limitsTitle)
    SupportingText(VerifyStrings.limits)
}
