package vault.ui.start

import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.ui.Strings

// Questions of the first step: kind, Property and Rooms.
object StartStrings {
    const val kindTitle = "Que vistoria é esta?"

    fun kindName(kind: String) = when (kind) {
        KIND_ENTRY -> "Entrada no imóvel"
        KIND_EXIT -> "Saída do imóvel"
        else -> "Vistoria técnica"
    }

    fun kindConsequence(kind: String) = when (kind) {
        KIND_ENTRY -> "Registre como ele está antes da mudança."
        KIND_EXIT -> "Fotografe de novo e compare com a entrada."
        else -> "Para arquitetos e engenheiros. Para finalizar, é preciso anexar o PDF da ART ou RRT. Não tem saída nem comparação."
    }

    const val exitOfProperty = "Qual foi a vistoria de entrada?"
    const val exitBody = "Escolha a vistoria de entrada. Vamos usar os mesmos cômodos e mostrar as fotos antigas."
    const val exitStartedTitle = "Você já começou uma vistoria de saída"
    const val exitStartedBody = "Continue de onde parou ou registre outra saída."

    fun exitStarted(progress: String) = "Continuar a saída que já começou. $progress"

    const val exitElsewhere = "Minha vistoria de entrada não está neste celular"
    const val exitElsewhereBody = "Registre a saída mesmo assim, sem fotos antigas para comparar."
    const val noEntryHere = "Não há vistoria de entrada concluída neste celular"
    const val noEntryOfProperty = "Não há vistoria de entrada concluída deste imóvel neste celular"
    const val noEntryBody = "Você pode registrar a saída mesmo assim, mas sem fotos antigas para comparar."
    const val withoutComparison = "Continuar sem comparar"

    fun entryConcluded(date: String?) = if (date == null) "Entrada concluída" else "Entrada concluída em $date"

    const val propertyTitle = "Qual é o imóvel?"
    const val otherAddress = "Outro endereço"
    const val propertySearch = "Buscar por endereço"
    const val clearSearch = "Limpar busca"
    const val noPropertyFound = "Nenhum imóvel com esse endereço."

    const val earlierTitle = "Este imóvel já tem uma entrada"

    fun earlierBody(date: String?) =
        if (date == null) "Quer registrar a saída?" else "Ela foi concluída em $date. Quer registrar a saída?"

    const val earlierSeveral = "Quer registrar a saída de uma delas?"

    fun registerExit(date: String?) = if (date == null) "Registrar a saída" else "Registrar a saída da entrada de $date"

    const val registerExitBody = "Usa os mesmos cômodos e mostra as fotos da entrada."
    const val newEntry = "Fazer nova entrada"
    const val newEntryBody = "Para outro aluguel deste imóvel."
    const val withoutComparisonBody = "Registra a saída sem ligar a essa entrada."

    const val roomsTitle = "Quais cômodos o imóvel tem?"
    const val roomsBody = "Toque para adicionar. Você pode mudar depois."
    const val otherRoom = "Outro cômodo"
    const val roomsReason = "Adicione pelo menos um cômodo."

    fun roomsAdded(count: Int) = if (count == 1) "1 cômodo adicionado" else "$count cômodos adicionados"

    fun startPhotos(count: Int) = if (count == 0) "Começar fotos" else "Começar fotos (${Strings.rooms(count)})"

    fun notCreated(reason: String) = "A vistoria não foi criada, mas suas respostas continuam aqui. $reason"

    const val leaveTitle = "Sair sem criar a vistoria?"
    const val leaveBody = "O endereço e os cômodos que você preencheu aqui serão perdidos. Nenhuma foto foi tirada ainda."
    const val leaveConfirm = "Sair sem criar"
    const val leaveStay = "Continuar preenchendo"
}
