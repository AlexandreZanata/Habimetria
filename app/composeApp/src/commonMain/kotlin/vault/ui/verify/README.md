# Checking a Report

Behavior: [concluded_inspection.md](../../../../../../../../docs/02-product/concluded_inspection.md).

- [CheckResult.kt](CheckResult.kt): The answer, what failed, who issued it and
  what was declared.
- [CompareCodeSheet.kt](CompareCodeSheet.kt): The code on screen is the whole
  point: the user reads it to the other person before giving it a name.
- [DeclarationCard.kt](DeclarationCard.kt): One declaration of a Report.
- [DeclarationText.kt](DeclarationText.kt): Words for the declarations people
  attach to a finished Report.
- [DetailLines.kt](DetailLines.kt): Label above value, so a long digest wraps
  at any width and font size.
- [Disclosure.kt](Disclosure.kt): A row that opens what is below it.
- [ImportFailureText.kt](ImportFailureText.kt): Why a chosen file could not be
  opened, and what to ask for instead.
- [IssuerSection.kt](IssuerSection.kt): Integrity and identity are different
  answers, so this card never says that a file is good or bad.
- [IssuerStrings.kt](IssuerStrings.kt): Who issued a file is only ever known
  because the user compared a code.
- [KnownIssuers.kt](KnownIssuers.kt): Everyone the user marked as known, with
  a way to undo it.
- [LocalReportCheck.kt](LocalReportCheck.kt): Checks the Report of one
  Inspection of this phone.
- [ReceivedReportCheck.kt](ReceivedReportCheck.kt): Picks, imports and
  verifies one received ZIP.
- [ReportCheck.kt](ReportCheck.kt): Result of checking one Report.
- [VerdictText.kt](VerdictText.kt): The answer in plain words.
- [VerifyReportScreen.kt](VerifyReportScreen.kt): Checks files, not people: a
  ZIP somebody sent, or the Report of one Inspection of this phone.
- [VerifyStrings.kt](VerifyStrings.kt): Text of the verification: the answer
  first, then what it does not say.
