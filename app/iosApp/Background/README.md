# Google Drive background delivery

[DriveJobs.swift](DriveJobs.swift) lends execution time to the shared queue
through [IosDriveJobs.kt](../../composeApp/src/iosMain/kotlin/vault/drive/IosDriveJobs.kt).
It checks the path on every change. A Wi-Fi request also disables cellular
and expensive paths on each [URLSession request](../../shared/src/iosMain/kotlin/vault/drive/IosDriveExport.kt).

[DriveWakeups.swift](DriveWakeups.swift) registers a single
[processing task](https://developer.apple.com/documentation/backgroundtasks/bgtaskscheduler)
before launch finishes. It requests network connectivity. iOS may delay or
refuse background time. Foreground use checks the stored queue again.
The worker can stop at expiration, on a network change, on disconnect or
after cancellation. Only the shared queue records confirmed files.

## Device checks

- Queue an export offline. Relaunch with cellular service and Wi-Fi only
  selected. It must wait. Connect to Wi-Fi and verify the copy in Drive.
- Background the app during an upload, expire the task, then reopen.
  Confirm one file per stored ID and the expected digest for each.
- Disable Background App Refresh and verify foreground retries still work.
- Cancel the last pending Report or erase local data. Restore connectivity
  and verify that the app sends nothing and keeps existing remote files.
