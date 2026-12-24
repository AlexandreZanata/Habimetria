package vault.ui.start

import vault.ui.Strings

// The address form of the first step.
object AddressStrings {
    const val body = "Rua, número e bairro são obrigatórios."
    const val incomplete = "Preencha rua, número e bairro."
    const val numberHelper = "Sem número? Escreva S/N."
    const val noNumber = "S/N"
    const val noNumberAction = "Imóvel sem número"
    const val cityHelper = "Aparece no relatório."

    fun label(field: AddressField): String = when (field) {
        AddressField.STREET -> "Rua ou avenida"
        AddressField.NUMBER -> "Número"
        AddressField.COMPLEMENT -> "Apto ou bloco (${Strings.optional})"
        AddressField.NEIGHBORHOOD -> "Bairro"
        AddressField.CITY -> "Cidade (${Strings.optional})"
        AddressField.STATE -> "Estado (${Strings.optional})"
    }

    fun problem(field: AddressField): String = when (field) {
        AddressField.STREET -> "Escreva o nome da rua."
        AddressField.NUMBER -> "Informe o número. Sem número? Escreva S/N."
        else -> "Escreva o nome do bairro."
    }

    const val knownTitle = "Este endereço já está cadastrado"
    const val knownBody = "Usar o mesmo imóvel mantém as vistorias dele juntas."
    const val useKnown = "Usar este imóvel"
    const val fixAddress = "Corrigir endereço"
    const val registerAnyway = "É outro imóvel. Cadastrar assim mesmo"
}
