# DueFollow Data safety update (AdMob 25.5.0 and UMP 4.0.0)

Fill this in on Play Console → DueFollow → Policy → App content → Data safety, and update the privacy-policy URL to the hosted `privacy-policy.html`.

This follows Google’s disclosure for **Google Mobile Ads SDK (Legacy) 25.5.0**, the version in this build:

https://developers.google.com/admob/android/privacy/play-data-disclosure

Google says the developer is responsible for the final form. The answers below match that page plus how DueFollow actually uses the SDK. No mediation, no advanced reporting add-ons, and no location permission.

## What DueFollow itself does not collect

Aqua Lotus Partners does not run a backend for this app. The following stay on the device and are **not** transmitted to Aqua Lotus, so do **not** declare them as collected or shared:

- Client name, email address, and phone number
- Invoice number, amounts, currency, due date, payment link, and PDF URI
- Follow-up templates and reminder schedule
- The local Pro entitlement flag

Email and WhatsApp drafts open in those apps only when the user chooses to. That is not collection by DueFollow.

Google Play processes the `duefollow_pro` subscription. The app stores a local entitlement boolean and acknowledges the purchase with Play. Do not declare payment card data, purchase history, or other financial info as collected by the app.

Notifications are local. There is no push token and no account.

Do **not** declare precise location. The app does not request `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`.

## What to declare because AdMob is in the app

The Ads SDK collects and **shares** the following automatically for **advertising or marketing**, **analytics**, and **fraud prevention, security, and compliance**. Google states that this data is encrypted in transit with TLS.

| Play data type | Declare | Why, in Google’s words | Collected | Shared | Ephemeral |
| --- | --- | --- | --- | --- | --- |
| Location → Approximate location | Yes | Collects the device IP address, which may be used to estimate general location. Play requires IP-inferred location to be declared as approximate location. | Yes | Yes | No |
| Location → Precise location | No | Not collected. No fine-location permission. | No | No | — |
| App activity → App interactions | Yes | User product interactions, including app launch, taps, and video views. | Yes | Yes | No |
| App info and performance → Crash logs | Yes | Diagnostic information includes crash logs. | Yes | Yes | No |
| App info and performance → Diagnostics | Yes | Also includes app launch time, hang rate, and energy usage. | Yes | Yes | No |
| Device or other IDs | Yes | Android advertising ID, app set ID, and, if applicable, other identifiers related to signed-in accounts on the device. The SDK merges `com.google.android.gms.permission.AD_ID`. | Yes | Yes | No |

For each Yes row, select all three purposes:

- Advertising or marketing
- Analytics
- Fraud prevention, security, and compliance

Do not select App functionality, Developer communications, Personalization, or Account management for these rows unless you later add a feature that uses the data that way. Ad personalization is done by Google under the consent the user gives, and Google’s disclosure lists the three purposes above.

### Is collection optional?

- **Device or other IDs, app interactions, crash logs, and diagnostics** are collected when Mobile Ads is initialized. DueFollow initializes it only for free users after `canRequestAds()` is true. Pro subscribers do not initialize Mobile Ads. In regions where the consent form is required, refusing consent also skips initialization. You can mark these as optional: a user can subscribe to Pro, or decline consent where the form is shown, and still use the app without those ad requests.
- **Approximate location** is broader. Every launch, including Pro, calls the User Messaging Platform `requestConsentInfoUpdate` so Google can decide whether a privacy message is required. That request uses the IP address. Declare approximate location as collected. Treat it as optional only if you are comfortable describing the regional consent check as something the user cannot turn off while keeping the app. The safer Play answer is: collected and shared, and **not** optional, because the consent check runs for every user. Device IDs from the Ads SDK can still be marked optional, as above. Advertising ID collection itself can also be reset or deleted in Android settings (Google → Ads).

If the form asks whether data is **sold**: Google’s disclosure says this data is **shared**, not that you sell it. Answer that you do not sell data yourself. The in-app US-state privacy message (already published on the AdMob account) is how users opt out of sale or sharing as those laws define it. Do not add a separate “data sold” practice beyond what that message covers.

## User Messaging Platform

`com.google.android.ump:user-messaging-platform:4.0.0` runs on every launch, before any ad request. Google’s Ads data-disclosure page does not list extra Play data types for UMP beyond the IP address already covered as approximate location. Consent choices are stored on the device. There is no separate UMP data type to add if approximate location is already declared.

Privacy options appear in the app under Settings only when `getPrivacyOptionsRequirementStatus()` is `REQUIRED`.

## Security questions

| Question | Answer |
| --- | --- |
| Does the app collect or share any of the required user data types? | Yes |
| Is all of the user data collected by your app encrypted in transit? | Yes. Google states that Ads SDK data uses TLS. DueFollow does not transmit its own invoice data. |
| Do you provide a way for users to request that their data is deleted? | Yes, with the limit below. |
| Account creation | No |

Deletion you can actually honor:

- Invoice and client data: the user deletes it in the app, clears app storage, or uninstalls. It is not on an Aqua Lotus server.
- Advertising ID: the user can delete or reset it in Android settings.
- Consent: Settings → Privacy options, when that entry is shown.
- Email `aqualotuspartners@gmail.com` for anything Aqua Lotus holds. Do not promise to delete ad logs that only Google holds. The privacy policy states that.

## Advertising ID declaration

On the App content → Advertising ID page (separate from Data safety), declare that the app uses the advertising ID. The SDK adds the permission. DueFollow uses it to show ads to free users through AdMob. Pro does not request ads.

## What not to add

- Precise location
- Name, email, phone, files, messages, contacts, or financial info as collected data
- A photo or microphone permission
- `ACCESS_COARSE_LOCATION` or `ACCESS_FINE_LOCATION` (do not add these permissions to “match” the approximate-location answer; IP inference does not use them)
