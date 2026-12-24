package vault.local

// Undoes withProfile when a technical draft turns out to be a rental. Only
// values still equal to the author default leave, and only the ones a new
// rental would not have received; what the user wrote or changed stays.
internal fun ReportDetails.withoutTechnicalDefaults(profile: AuthorProfile): ReportDetails {
    // The council group came as a whole and leaves as a whole.
    val ownCouncil = council.isNotBlank() && council == profile.council &&
        councilState == profile.councilState && registration == profile.registration
    // The type stays while it describes a number or a file the user added.
    val ownType = ownCouncil && responsibilityReference.isBlank() && responsibilityDocument == null
    val rental = copy(
        authorTitle = authorTitle.without(profile.title),
        council = if (ownCouncil) "" else council,
        councilState = if (ownCouncil) "" else councilState,
        registration = if (ownCouncil) "" else registration,
        responsibilityType = if (ownType) "" else responsibilityType,
        methods = methods.without(profile.methods),
        limitations = limitations.without(profile.limitations),
        standards = standards.without(profile.standards),
        context = context.copy(references = context.references.without(profile.references)),
        identification = identification?.copy(cpf = identification.cpf.without(profile.cpf))?.orNull(),
    )
    if (profile.useInRental) return rental
    return rental.copy(
        authorName = rental.authorName.without(profile.name),
        context = rental.context.copy(organization = rental.context.organization.without(profile.company)),
        identification = rental.identification?.let {
            it.copy(email = it.email.without(profile.email), phone = it.phone.without(profile.phone))
        }?.orNull(),
    )
}

private fun String.without(value: String): String = if (this == value.trim()) "" else this

private fun PersonalIdentification.orNull(): PersonalIdentification? = takeIf { it != PersonalIdentification() }
