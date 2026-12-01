# Tamasha App (CleverTap Parent/Child test)

Native Android (Kotlin) app that sends to **two CleverTap projects** using two SDK instances.

| | Parent project (default instance) | Child project (additional instance) |
|---|---|---|
| `onUserLogin` | `Identity` = Composite ID, Phone, Email, `customer_tamasha_id` = Tamasha ID | `Identity` = Composite ID, Phone, Email, `customerId` = Tamasha ID |
| Event | `tamasha_<event>` + properties | `<event>` + properties |

## Setup
1. Put the real `PARENT_ACCOUNT_ID`, `PARENT_TOKEN`, `CHILD_ACCOUNT_ID`, `CHILD_TOKEN` in `local.properties` (gitignored; same keys as the placeholders in `gradle.properties`).
2. In both CleverTap projects check Identity is configured (Settings > Project > Identity).
3. `./gradlew installDebug`

Parent = default instance from manifest meta-data. Child = `CleverTapAPI.instanceWithConfig(...)` in `App.kt`. Both are created in `Application.onCreate()`.
Phone should include the country code. Push/FCM is not set up (login and events only).
