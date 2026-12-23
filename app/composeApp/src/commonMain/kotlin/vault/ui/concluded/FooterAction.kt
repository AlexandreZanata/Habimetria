package vault.ui.concluded

// The one pinned button of the page.
internal enum class FooterAction { SHARE, GENERATE, GENERATE_AGAIN, NONE }

internal fun footerAction(status: ReportStatus): FooterAction = when (status) {
    ReportStatus.Unavailable, is ReportStatus.Generating -> FooterAction.NONE
    ReportStatus.NotGenerated -> FooterAction.GENERATE
    is ReportStatus.Ready -> FooterAction.SHARE
    is ReportStatus.Failed -> when (failureAdvice(status.reason).next) {
        NextTry.SAME -> FooterAction.GENERATE
        NextTry.NEW_VERSION -> FooterAction.GENERATE_AGAIN
        NextTry.NONE -> FooterAction.NONE
    }
}
