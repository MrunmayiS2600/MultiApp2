# Tamasha App: CleverTap Parent/Child test

A native Android (Kotlin) app that sends the same user to **two CleverTap projects at once** (a *parent* and a *child*) using two SDK instances. Built to test multi-project identity, user properties, events and push.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/1-login.png" width="250"><br><sub>Login form</sub></td>
    <td align="center"><img src="docs/screenshots/2-profile.png" width="250"><br><sub>Logged in: profile + event</sub></td>
    <td align="center"><img src="docs/screenshots/3-event-and-log.png" width="250"><br><sub>Trigger event, log out, activity log</sub></td>
  </tr>
</table>

The values in the screenshots are demo data.

## How it works

1. **Login:** the user enters a *Composite ID*, phone, email and a Tamasha ID. Submit calls `onUserLogin` on **both** projects.
2. **Session:** the login is remembered until the user taps **Log out**, which removes the saved details and returns to the login form.
3. **Event:** the event name and property keys are fixed, and the user enters only the values. **Trigger event** sends it to **both** projects.

| | Parent project (default instance) | Child project (additional instance) |
|---|---|---|
| `onUserLogin` | `Identity` = Composite ID, `Phone`, `Email`, `customer_tamasha_id` = Tamasha ID | `Identity` = Composite ID, `Phone`, `Email`, `customerId` = Tamasha ID |
| Event | `tamasha_video_watched` | `video_watched` |
| Event properties | plan, title, genre | plan, title, genre |

The Composite ID is the CleverTap **Identity**. The Tamasha ID is a plain **user property** with a different key in each project.

## Setup

1. Put your credentials in a `local.properties` file in the project root. It is gitignored, so they are never committed:
   ```
   PARENT_ACCOUNT_ID=...
   PARENT_TOKEN=...
   PARENT_REGION=...      # optional, e.g. eu1 / sg1 / in1 / us1
   CHILD_ACCOUNT_ID=...
   CHILD_TOKEN=...
   CHILD_REGION=...       # optional
   ```
   (`gradle.properties` only holds `REPLACE_...` placeholders. Do not put real values there.)
2. For push, add your own `app/google-services.json` (gitignored). Without it the app still builds with push switched off.
3. In both CleverTap projects, check that Identity is configured (Settings > Project > Identity).
4. Build and install: `./gradlew installDebug`

The parent is the default instance, configured through manifest meta-data. The child is created in `App.kt` with `CleverTapAPI.instanceWithConfig(...)`. Both are created in `Application.onCreate()`, so a push can be handled before any screen opens.

## Push notifications

`PushService.kt` is the app's FCM service. It is needed because the SDK renders a push through the instance whose account ID **exactly** matches the ID stamped on the push. If a parent account ID carries a suffix that the dashboard does not stamp on its pushes, the SDK would drop them (`FCM not renderning since cleverTapAPI is null`). The service maps the incoming base ID to the app's configured parent ID before handing the push to the SDK. It also registers the same FCM token with both projects. If your IDs have no such suffix, the SDK's standard `FcmMessageListenerService` is enough.

Both CleverTap projects need the credentials of the Firebase project that `google-services.json` belongs to.

## Notes

- Phone numbers should include the country code, for example `+91...`.
- Android 13+ asks for the notification permission once.
