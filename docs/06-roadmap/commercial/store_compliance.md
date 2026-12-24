# Store Compliance — Official Sources and Recheck Gates

Checked 2026-11-11; first release checked 2026-12-23. Target market:
Brazil initially. This checklist and implementation do not guarantee store
approval. Recheck on every submission. Policy exceptions and external-billing
programs vary by storefront; baseline uses native store purchases for monthly
digital services.

## First release: local Android app, optional account, Google Drive saving

The app without purchases can be published before any commercial slice. The
commerce and verification sections below then do not apply. It uses the network
for two optional functions: the [account](../../02-product/optional_account.md)
with Google, which only identifies the person at a Habimetria server, and saving
a Report in the user's own [Google Drive](../../02-product/google_drive.md),
without that server. Texts, forms and the image list are in
[store/](../../../store/README.md); build and signing are in
[toolchain](../../05-mobile/toolchain.md).

Ready in the repository, code-verified only:

- Bundle with R8, signed from outside values; versions from properties.
- Permissions: approximate and precise location, asked when photographing;
  `INTERNET`, `ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED`, granted at
  install, for the account and Google Drive. Check the merged manifest of the
  final build.
- Proposed Data safety answers that declare the account data, the uploaded files
  and what the PDF carries as collected, optional and not shared; English reviewer
  instructions; listing within the limits, drafts of the privacy policy, terms and
  [deletion page](../../../store/pt-BR/account_deletion.md), license inventory.

Open, and owned by the owner:

| Item | Why it blocks or matters |
|---|---|
| Last check of the application id `br.app.comerc.habimetria`, and free or paid | Permanent, or not reversible, after the first release |
| App created in the existing account of the [publisher](../../../store/README.md#who-publishes) | Required to publish. Checked on 2026-12-23: organization account, without the tester period |
| Upload key created and stored | Required to upload |
| Legal review of policy and terms | The [public pages](../../../store/site/README.md) are on the air since 2026-12-23 without it; it comes before the app is open to the public. Google requires the policy in the listing **and** inside the app |
| Store images from the final interface | Ready in [images](../../../store/pt-BR/images/README.md); redo a capture when its screen changes |
| Full journey of the signed build on real phones | No capture-to-PDF journey of the shrunk build is recorded yet |
| Google's rule against backups to the Drive | The API terms ask for written consent and Google has not said whether this function counts; the owner publishes with it, see the [decision](../../../store/google_drive_setup.md#decision-googles-rule-on-backups) |
| Google Cloud projects, clients and brand check | Entering and connecting fail without the clients; the brand check is required before launch. See [setup](../../../store/google_drive_setup.md) |
| Account deletion | Google asks for a way in the app and a public page, which it opens during the review, and refuses a version with a problem in these answers. The page must be on the air first; who reads the privacy mailbox answers in up to 15 days |
| Operation of the account server | The periods in the policy hold only while the operator keeps the backups for up to 30 days, keeps the list of deleted Users apart from them, replays it after a restore and schedules `account-delete inactive`: [account deletion](../../03-architecture/account_deletion.md) |
| Google account of the review | Without it the reviewer cannot see the two functions; it is typed only in Play Console |
| Answers of the Data safety form | Only the owner may answer; the proposal lists what is left to decide |
| Enter, leave, delete and enter again; connect, save, disconnect and reconnect on real phones | No run against Google is recorded yet |

If a later build gives the account another use, or adds an SDK that sends data or
another use of the network or of Google data, the Data safety form, the policy and
the listing change before that upload.

### Legal questions of the account

Open for the lawyer. The texts follow the cautious answer until each one is
settled; nothing here is legal advice.

| Question | What the texts say meanwhile | If the answer changes it |
|---|---|---|
| Does [Marco Civil](https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2014/lei/l12965.htm), art. 15, apply to a free app of this publisher? It makes a company that offers internet applications professionally and with economic ends keep access records for 6 months; art. 7, X excepts them from deletion | The records are kept for 6 months, also after the deletion of the account, and used for nothing else | Stop keeping them, also in the proxy, and correct the policy, the deletion page, the forms and the question in the app |
| Legal bases under the [LGPD](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm). Proposal: the contract the person asks for by creating the account (art. 7, V), legitimate interest for security and abuse (IX) and legal duty for the access records (II); not consent | `[PREENCHER: bases legais da conta, após revisão jurídica]` in the policy; `make site-publish` stops while `legal_bases` is empty in `site/owner.json` | Write there the text the lawyer gives, in plain words |
| Cloudflare decrypts the traffic of the account and may do it outside Brazil. Is it an international transfer (LGPD, arts. 9, V and 33; ANPD Resolution 19/2024), and does its contract carry the ANPD clauses? | The policy names Cloudflare and says that it may handle the data outside Brazil, without the countries or the mechanism | Complete the notice, or serve the account server without the Cloudflare proxy and take the sentence out |
| Size of the publisher. LGPD, art. 41 asks for a named data protection officer; ANPD Resolution 2/2022 excepts small companies, which keep a contact channel | The policy gives only the privacy e-mail | Add the name and the contact of the `encarregado` to the policy and the site |
| Adults only: LGPD, art. 14 and Lei 15.211/2025. The app does not check the age | For people over 18; an account known to be of a minor is deleted | Correct the policy, the terms and the target audience in Play Console |

Sources read on 2026-12-23: Google
[data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en),
[account deletion](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en),
[user data policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en),
[Sign in with Google](https://developer.android.com/identity/sign-in/credential-manager-siwg),
[brand rules of the button](https://developers.google.com/identity/branding-guidelines),
[app content](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en),
[sign-in details](https://support.google.com/googleplay/android-developer/answer/15748846?hl=en),
[API user data policy](https://developers.google.com/terms/api-services-user-data-policy),
[Workspace user data policy](https://developers.google.com/workspace/workspace-api-user-data-developer-policy),
[Drive API terms](https://developers.google.com/workspace/drive/api/terms),
[Drive brand rules](https://developers.google.com/workspace/drive/api/guides/branding),
[listing limits](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en) and
[preview assets](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en).

## Commerce and price

- Apple [review guidelines](https://developer.apple.com/app-store/review/guidelines/):
  IAP, subscriptions, account-dependent functionality and review access.
  Local use remains free. Connected paid value is hosted service.
- Google [payments policy](https://support.google.com/googleplay/android-developer/answer/10281818?hl=en):
  Play Billing baseline for in-app digital-service sales.
- Apple [subscription pricing](https://developer.apple.com/help/app-store-connect/manage-subscriptions/manage-pricing-for-auto-renewable-subscriptions/)
  and Google [price changes](https://developer.android.com/google/play/billing/price-changes):
  catalog publication, existing subscribers, notices and conditional consent.
  Admin cost models never override these processes.
- Apple [subscriptions](https://developer.apple.com/app-store/subscriptions/):
  sustained value, offers and subscription-group planning.
- Apple [purchase UI](https://developer.apple.com/design/human-interface-guidelines/apple-in-app-purchase):
  clear billing/renewal price and native purchase/refund affordances.

## Verification and lifecycle

- Google [security](https://developer.android.com/google/play/billing/security):
  backend verification, unique tokens, account binding and replay prevention.
- Google [integration](https://developer.android.com/google/play/billing/integrate):
  pending transactions and acknowledgment clock after PURCHASED.
- Google [subscription lifecycle](https://developer.android.com/google/play/billing/lifecycle/subscriptions):
  authoritative state, grace/hold/pause/expiry and linked purchase chains.
- Google [RTDN](https://developer.android.com/google/play/billing/rtdn-reference):
  authenticated delivery, deduplication and authoritative state lookup.
- Google [server integration](https://developer.android.com/google/play/billing/backend):
  catalog, lifecycle and financial report integration.
- Apple [Server API](https://developer.apple.com/documentation/appstoreserverapi),
  [notifications V2](https://developer.apple.com/documentation/appstoreservernotifications/receiving-app-store-server-notifications),
  [appAccountToken](https://developer.apple.com/documentation/storekit/product/purchaseoption/appaccounttoken(_:)):
  verified signed data, notification recovery and opaque account association.
- Apple [current entitlements](https://developer.apple.com/documentation/storekit/transaction/currententitlements)
  and [AppStore.sync](https://developer.apple.com/documentation/storekit/appstore/sync()):
  restoration and explicit-user-action authentication prompts.

## Privacy, identity and deletion

- Apple [account deletion](https://developer.apple.com/help/app-review/guideline-reference/5-1-1-account-deletion)
  and Google [account deletion](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en):
  clear in-app deletion plus required external Google web path, associated
  data and disclosed justified retention. Subscription management is separate.
- Google [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en),
  Apple [App Privacy](https://developer.apple.com/app-store/app-privacy-details/)
  and [SDK requirements](https://developer.apple.com/support/third-party-SDK-requirements/):
  accurate app/SDK disclosures, manifests and required API reasons as applicable.
- Apple guideline 4.8 must be reassessed if third-party primary login is added.
  Email/password alone does not make social login a requirement.
- LGPD/consumer/professional requirements remain separate; use
  [Brazil applicability](../../03-architecture/brazil_report_legal_requirements.md)
  and [privacy contract](../../03-architecture/commercial_privacy.md).

## Publisher and release prerequisites

- Apple [enrollment](https://developer.apple.com/help/account/membership/program-enrollment/)
  and Google [registration](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en):
  legal holder, identity verification, organization/D-U-N-S where applicable,
  paid agreements, banking/tax and team access. Owner completes external gates.
- Apple [Small Business](https://developer.apple.com/app-store/small-business-program/)
  and Google [fees](https://support.google.com/paymentscenter/answer/112622?hl=en):
  effective contract/region/program inputs to costing, never universal rates.
- Google [target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)
  and [Billing support](https://developer.android.com/google/play/billing/deprecation-faq?hl=en):
  current target 36; Billing 7 submission/extension deadlines have passed.
  Adopt a current supported release (at least 8 at this check).
- Apple [SDK requirement](https://developer.apple.com/news/upcoming-requirements/?id=04282026a)
  currently requires Xcode 26/iOS SDK 26 minimum for uploads; check
  [submission](https://developer.apple.com/app-store/submitting/) for the
  announced April 2027 transition. A macOS archive and real iPhone pass are required.
- Google [personal-account testing](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
  can require 12 continuously opted-in testers for 14 days and production-access
  application. Account-specific applicability must be recorded.
- Google [billing tests](https://developer.android.com/google/play/billing/test)
  and Apple [sandbox](https://developer.apple.com/documentation/storekit/testing-in-app-purchases-with-sandbox):
  test purchases/renewal/refund/restoration with eligible sandbox/license users.
  Test-track purchases are not automatically free for every tester.

## Release record

Record source review date, storefront, developer account type, product IDs,
current SDK/library versions, price/consent policy, privacy forms, metadata,
reviewer access, test evidence and authorized publisher. Screenshots show
actual UI; no fictional purchases, privacy certifications or store approvals.
Native iOS/device/PDF/user-session approval remains user-owned under AGENTS.md.
