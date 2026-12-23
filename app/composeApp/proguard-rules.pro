# Room, kotlinx.serialization, Ktor and the bundled SQLite ship their own keep
# rules, and the app never looks a class up by name. Add a rule here only for
# a failure seen in a release build, with the reason.

# Ktor's JVM-only debug detector references desktop management APIs.
-dontwarn java.lang.management.**
