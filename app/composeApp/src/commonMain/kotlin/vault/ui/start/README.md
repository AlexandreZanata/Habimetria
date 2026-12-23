# Step 1, `Imóvel`

Behavior: [capture-flow.md](../../../../../../../../docs/02-product/capture-flow.md).

- [AddedRoomRow.kt](AddedRoomRow.kt): A Room that exists only in the answers:
  nothing is lost by removing it, so no question is asked.
- [AddressForm.kt](AddressForm.kt): The typed address and what is missing in
  it.
- [AddressQuestion.kt](AddressQuestion.kt): A new address.
- [AddressStrings.kt](AddressStrings.kt): The address form of the first step.
- [ChoiceCard.kt](ChoiceCard.kt): One answer of a question.
- [EarlierEntryQuestion.kt](EarlierEntryQuestion.kt): Offers the exit when the
  Property has a concluded entry.
- [ExitQuestion.kt](ExitQuestion.kt): Which entry this exit belongs to, one
  row per rental.
- [InspectionEdits.kt](InspectionEdits.kt): Tells open screens that the setup
  sheet stored something.
- [InspectionSetupSheet.kt](InspectionSetupSheet.kt): Step 1 of an Inspection
  already started: which Property, which kind and which Rooms, with what can
  still be corrected while it is a DRAFT.
- [JourneyCreation.kt](JourneyCreation.kt): The single write that ends the
  wizard.
- [KindChangeDialog.kt](KindChangeDialog.kt): Stores one change and has every
  open screen read the DRAFT again.
- [KindQuestion.kt](KindQuestion.kt): First question: which kind.
- [KnownAddressDialog.kt](KnownAddressDialog.kt): The typed address is already
  registered.
- [NewInspectionScreen.kt](NewInspectionScreen.kt): Step 1: kind, Property and
  Rooms, one question at a time.
- [PropertyCards.kt](PropertyCards.kt): Which Property the question is about,
  once that is already decided.
- [PropertyQuestion.kt](PropertyQuestion.kt): Properties already on this
  phone, newest first.
- [PropertySearch.kt](PropertySearch.kt): Every typed word must appear in the
  name or in the address, whatever the case, accents or punctuation: "flores
  42" finds "Rua das Flores, 42".
- [RoomNameSheet.kt](RoomNameSheet.kt): Names a new Room or renames one.
- [RoomNames.kt](RoomNames.kt): Checks a Room name before it is stored.
- [RoomOffers.kt](RoomOffers.kt): One button per suggestion, always with the
  next name still free: after "Quarto 1" is added, its button offers "Quarto
  2".
- [RoomStrings.kt](RoomStrings.kt): Naming Rooms, in the wizard and in a
  DRAFT.
- [RoomsQuestion.kt](RoomsQuestion.kt): Last question: which Rooms.
- [SetupData.kt](SetupData.kt): What the setup sheet shows about one DRAFT.
- [SetupRooms.kt](SetupRooms.kt): Rooms of a DRAFT in report order, each with
  its own menu.
- [SetupStrings.kt](SetupStrings.kt): The sheet behind step 1 of an Inspection
  already started.
- [StartAnswers.kt](StartAnswers.kt): The questions of the first step, in the
  only order they can be asked.
- [StartAnswersSaver.kt](StartAnswersSaver.kt): Survives rotation and process
  death as plain text: ten fixed positions followed by the Rooms.
- [StartData.kt](StartData.kt): What the wizard reads once, before its first
  question, so that every answer leads to the next one without waiting.
- [StartQuestions.kt](StartQuestions.kt): Shows the question the answers are
  at.
- [StartStrings.kt](StartStrings.kt): Questions of the first step: kind,
  Property and Rooms.
