# Optional hosted account

Behavior: [service_monetization.md](../../../../../../../../docs/02-product/service_monetization.md).

Shown only when the build carries an HTTPS hosted origin (`HostedService`).
The user never types a server address. Secrets live in transient state and are
not saved in navigation. Local work stays independent of the account.

- [AccountDevices.kt](AccountDevices.kt): Who is signed in and which devices
  can use the account.
- [AccountForms.kt](AccountForms.kt): Sign in, sign up and recovery, one
  question at a time.
- [AccountScreen.kt](AccountScreen.kt): The optional hosted account.
- [AccountState.kt](AccountState.kt): The signed-out and signed-in screens
  over one hosted service.
- [AccountStrings.kt](AccountStrings.kt): Text of the hosted account.
