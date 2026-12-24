package vault.ui.data

import vault.local.AuthorProfile
import vault.local.PersonalIdentification

// Every typed value of `Meus dados`.
internal enum class ProfileInput(
    override val style: InputStyle,
    val label: String,
    override val read: (AuthorProfile) -> String,
    override val write: (AuthorProfile, String) -> AuthorProfile,
) : FormInput<AuthorProfile> {
    NAME(InputStyle.NAME, "Nome completo", { it.name }, { p, t -> p.copy(name = t) }),
    TITLE(InputStyle.TITLE, "Profissão ou título", { it.title }, { p, t -> p.copy(title = t) }),
    COMPANY(InputStyle.NAME, "Empresa", { it.company }, { p, t -> p.copy(company = t) }),
    COUNCIL_STATE(InputStyle.STATE, "UF do conselho", { it.councilState }, { p, t -> p.copy(councilState = t) }),
    REGISTRATION(InputStyle.CODE, "Número do registro", { it.registration }, { p, t -> p.copy(registration = t) }),
    EMAIL(InputStyle.EMAIL, "E-mail", { it.email }, { p, t -> p.copy(email = t) }),
    PHONE(InputStyle.PHONE, "Telefone", { it.phone }, { p, t -> p.copy(phone = phoneToStore(t)) }),
    CPF(InputStyle.CPF, "CPF", { it.cpf }, { p, t -> p.copy(cpf = cpfToStore(t)) }),
    METHODS(InputStyle.LONG, "Métodos", { it.methods }, { p, t -> p.copy(methods = t) }),
    LIMITATIONS(InputStyle.LONG, "Limitações", { it.limitations }, { p, t -> p.copy(limitations = t) }),
    REFERENCES(InputStyle.LONG, "Referências usadas", { it.references }, { p, t -> p.copy(references = t) }),
    STANDARDS(InputStyle.LONG, "Normas citadas", { it.standards }, { p, t -> p.copy(standards = t) }),
}

// The same limits a report applies, so nothing kept here is refused later.
internal fun profileAccepts(profile: AuthorProfile): Boolean =
    try {
        PersonalIdentification(profile.cpf, profile.email, profile.phone).validate()
        true
    } catch (_: IllegalArgumentException) {
        false
    }
