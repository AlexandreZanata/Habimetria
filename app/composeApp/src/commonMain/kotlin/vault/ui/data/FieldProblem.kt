package vault.ui.data

internal enum class ProblemTiming {
    NOW,

    // Half an e-mail is not a mistake while it is still being typed.
    AFTER_TYPING,

    // An empty field is pointed out only after the user passed by it or
    // asked what is missing, never when the form opens.
    WHEN_ASKED,
}

internal data class FieldProblem(val text: String, val timing: ProblemTiming)

internal fun visibleProblem(problem: FieldProblem?, focused: Boolean, asked: Boolean): String? = when (problem?.timing) {
    null -> null
    ProblemTiming.NOW -> problem.text
    ProblemTiming.AFTER_TYPING -> problem.text.takeIf { !focused }
    ProblemTiming.WHEN_ASKED -> problem.text.takeIf { asked && !focused }
}
