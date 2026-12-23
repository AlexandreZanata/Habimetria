# Report data and `Meus dados`

Behavior: [report_data.md](../../../../../../../../docs/02-product/report_data.md).

- [AutoSave.kt](AutoSave.kt): Stores a form while it is being typed: one write
  per pause at most and always of the newest value.
- [DigitMask.kt](DigitMask.kt): Shows digits inside a pattern while only the
  digits are edited.
- [DocumentAttachment.kt](DocumentAttachment.kt): Chooses the ART/RRT PDF and
  copies it into the Inspection.
- [FieldProblem.kt](FieldProblem.kt): Why a typed value was refused.
- [FormDraft.kt](FormDraft.kt): Typed values of a record and what is still
  refused in it.
- [FormField.kt](FormField.kt): One field of either form.
- [FormFocus.kt](FormFocus.kt): Takes the user to one place of the form, once.
- [FormKeeper.kt](FormKeeper.kt): Keeps an open form safe: stores it when the
  app goes to the background and when its screen goes away, and lets it go
  once it is closed.
- [FormSection.kt](FormSection.kt): A card that opens and closes.
- [FormStrings.kt](FormStrings.kt): Words shared by the report form and by
  `Meus dados`.
- [InputStyle.kt](InputStyle.kt): How a value is typed: keyboard, capital
  letters and room for lines.
- [LeaveForm.kt](LeaveForm.kt): Leaving with a value that could not be stored:
  names the fields, says why, and makes going back to them the easy answer.
- [MyDataCards.kt](MyDataCards.kt): The groups of `Meus dados`.
- [MyDataScreen.kt](MyDataScreen.kt): What the user does not want to type
  again.
- [MyDataStrings.kt](MyDataStrings.kt): Text of `Meus dados`.
- [OpenForms.kt](OpenForms.kt): Forms being filled, kept by the process and
  not by the screen: rotating the phone, choosing a PDF in another app or a
  failed write finds the same text again.
- [PersonalNumbers.kt](PersonalNumbers.kt): While typing, a CPF is only its
  digits.
- [ProfileForm.kt](ProfileForm.kt): The open form of `Meus dados`.
- [ProfileInput.kt](ProfileInput.kt): Every typed value of `Meus dados`.
- [ProfileOffers.kt](ProfileOffers.kt): Shown only while it would fill
  something, and only blank fields change.
- [RentalFormContent.kt](RentalFormContent.kt): Who rents answers a few
  optional questions; the rest waits, closed, under `Mais campos`.
- [ReportChoices.kt](ReportChoices.kt): Council and document type are one
  choice: CAU issues RRT, CREA issues ART.
- [ReportDataScreen.kt](ReportDataScreen.kt): Report data of a DRAFT, stored
  as it is typed.
- [ReportDataStrings.kt](ReportDataStrings.kt): Text of the report form.
- [ReportDeclaration.kt](ReportDeclaration.kt): What the author states with a
  tick.
- [ReportDocumentField.kt](ReportDocumentField.kt): The attached ART/RRT:
  name, size and the way to choose another.
- [ReportDraft.kt](ReportDraft.kt): Report data of one DRAFT while it is
  edited, with the rules that go beyond a single field.
- [ReportFields.kt](ReportFields.kt): What every part of the report form
  needs, and its groups of fields.
- [ReportForm.kt](ReportForm.kt): One open report form with its automatic
  saving.
- [ReportFormScreen.kt](ReportFormScreen.kt): Keyed by the kind and not by the
  form object, whose identity changes with the process and would lose the
  saved state of this screen.
- [ReportInput.kt](ReportInput.kt): Every typed value of the report.
- [ReportIssueText.kt](ReportIssueText.kt): What to do about one missing or
  refused field, in one sentence.
- [ReportLabels.kt](ReportLabels.kt): Name of each report field.
- [ReportSection.kt](ReportSection.kt): The technical form, in the order it is
  read.
- [ReportSuggestions.kt](ReportSuggestions.kt): Texts inserted only when the
  user taps them.
- [TechnicalFormContent.kt](TechnicalFormContent.kt): The technical report,
  one card per section, in the order it is printed.
