package vault.ui.verify

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import vault.local.TRUST_CERTIFIED
import vault.local.db.TrustedIssuer
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// Integrity and identity are different answers, so this card never says
// that a file is good or bad.
@Composable
internal fun IssuerSection(issuer: TrustedIssuer?, onCompare: (() -> Unit)?) {
    SectionTitle(IssuerStrings.title)
    PanelCard {
        Text(
            if (issuer == null) IssuerStrings.unknown else IssuerStrings.known(issuer.label),
            style = MaterialTheme.typography.titleSmall,
        )
        SupportingText(
            when (issuer?.source) {
                null -> IssuerStrings.unknownBody
                TRUST_CERTIFIED -> IssuerStrings.certified
                else -> IssuerStrings.knownBody
            },
        )
        if (issuer == null && onCompare != null) SecondaryButton(IssuerStrings.compareAction, onCompare)
    }
}
