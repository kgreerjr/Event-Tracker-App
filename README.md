# Event-Tracker-App

An Android app in Java where a user signs in, keeps a grid of upcoming events in a SQLite database, and can get a text reminder on the day of an event.

Version 2.0 is my CS 499 Enhancement One (Software Design and Engineering). Version 1.0, the code as I submitted it for CS 360, is tagged [`v1.0-original`](../../tree/v1.0-original), and the full set of changes is in [pull request #1](../../pull/1).

## About

- Restructured the app into Model-View-ViewModel with one ViewModel per screen, an EventRepository and UserRepository as the only path to SQLite, and all database work on a single background executor.
- Replaced unsalted SHA-256 with PBKDF2-HMAC-SHA256 (600,000 rounds, 16-byte salt, constant-time compare), added a 5 try / 5 minute lockout, and checked the owner on every event query.
- Added a real version 1 to 2 database migration that keeps every user and event and upgrades old SHA-256 passwords to PBKDF2 the next time each user signs in.
- Went from the 2 example tests Android Studio creates to 69 JUnit tests and 4 instrumented tests.

## What Changed

| Version 1.0 | Version 2.0 | Why |
|---|---|---|
| Sign in, event, and database logic inside the Activities | MVVM with ViewModels, LiveData, and two repositories | Each piece can be tested on its own, and the screens only show results |
| Database calls on the main thread | One background executor for all database work | The screen never freezes waiting on SQLite |
| Unsalted SHA-256, and the plain password was saved if hashing failed | PBKDF2-HMAC-SHA256, 600,000 rounds, random 16-byte salt, `MessageDigest.isEqual` | Salted, slow hashing that never falls back to plain text |
| No limit on wrong passwords | Account locks for 5 minutes after 5 misses in a row | Stops password guessing |
| Update, delete, and get event checked the event id only | Every event query checks the id and the owner | One user can't read or change another user's events |
| Username passed between screens as an Intent extra | `SessionManager` filled in only after a successful sign in | The owner can't be faked from outside the app |
| 4 character password minimum, passwords trimmed | 15 to 64 characters, no trimming (NIST SP 800-63B-4) | Password is the only sign in factor |
| No input checks | `InputValidator` on every field, including the phone number | Bad data never reaches the database |
| `onUpgrade` dropped every table | Version 1 to 2 migration with an `owner_id` foreign key | Upgrading keeps everyone's data |
| `allowBackup="true"` | Backups off, database excluded from data extraction | Password hashes don't leave the phone |
| 2 example tests | 69 JUnit tests + 4 instrumented tests | Hashing, lockout, validation, repositories, owner checks, and the migration are all tested |

## Build and Test

Open the project in Android Studio (minSdk 34, targetSdk 36), let Gradle sync, and run the `app` configuration on an emulator or phone.

```
./gradlew test                    # 69 JUnit tests, no emulator needed
./gradlew connectedAndroidTest    # 4 instrumented tests, needs a running emulator
```

## Project Layout

- **data/** - `DatabaseHelper` (schema and migration), `EventRepository`, `UserRepository`, and the `EventStore` / `UserStore` interfaces the tests swap out
- **security/** - `PasswordHasher`, `AuthManager` (sign in, lockout, legacy upgrade), `InputValidator`, `SessionManager`
- **ui/** - one Activity and ViewModel per screen (login, events, add event, SMS)
- **util/** - event date formatting and the SMS reminder sender

## Built With

Android Studio | Java | SQLite | Gradle | AndroidX Lifecycle (ViewModel, LiveData) | JUnit

## Course

CS 360 - Mobile Architecture and Programming | Southern New Hampshire University
