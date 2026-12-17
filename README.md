# Pet Care Routine and Reminder Log 🐾

**Pet Care Routine and Reminder Log** is a native Android application built with **Kotlin** and **Jetpack Compose**. It provides pet owners with a modern, elegant, and easy-to-use platform to create pet profiles, manage smart recurring care tasks (such as feeding, grooming, medication, and vet visits), track weight over time with visual trend charts, record vaccinations and health entries, perform live breed lookups via **The Dog API** and **The Cat API**, maintain a history of completed tasks, and receive scheduled local notifications for upcoming routines.

---

## 📋 Project Overview

Pet owners often struggle to keep track of daily and recurring routines for multiple pets, such as medication schedules, flea and tick treatments, grooming routines, weight changes, vaccinations, and vet appointments. Missing a medication dose or delaying a treatment can affect a pet's health and well-being.

**Pet Care Routine and Reminder Log** solves this problem by offering:
- Centralized pet profile management for dogs, cats, birds, rabbits, fish, reptiles, and other companions.
- Pet details screen with profile photo, breed insights, and profile editing.
- Live dog and cat breed lookup with searchable catalogs, breed previews, offline persistence, and manual breed override.
- Smart Scheduling with automated next-occurrence calculation for recurring tasks (*Daily*, *Weekly*, *Monthly*), customizable notification lead times, and overdue badges.
- Comprehensive Pet Health Tracking (Vaccinations with overdue status tracking, Health Records, and Weight History with Compose line trend chart).
- Automated local notification reminders using Android WorkManager.
- Atomic pet deletion with clean database transaction cascade and WorkManager notification cancellation.

---

## 👥 Team Members and Contributions

| Team member | Contribution |
| --- | --- |
| Rita Karam | Pet profile creation, editing, and deletion, photo selection, and dog and cat breed lookup with offline storage for selected breed details. |
| Zahra Ayoub | Care task management, recurring schedules, reminder notifications, and completion history. |


---

## ✨ Main Features

- 🐶 **Pet Registration & Editing**: Create and edit profiles with details including name, animal type (Dog, Cat, Bird, Rabbit, Fish, Reptile, etc.), breed, sex, birth date, notes, and profile photo.
- 📸 **Android Photo Picker**: Select profile photos using the system photo picker. Photos are copied into app-private storage (`context.filesDir/pet_photos/`) to guarantee persistent access across app restarts.
- 🐕 **Dog & Cat Breed API Lookup**: Searchable breed catalog powered by **The Dog API** and **The Cat API** via Retrofit. Previews temperament, typical lifespan, and typical weight range. Selected breed data is cached in Room for offline access. Supports manual breed entry for all animal types or when offline.
- 🗓️ **Smart Scheduling**:
  - Supports *One-time*, *Daily*, *Weekly*, and *Monthly* recurring frequencies with safe month-end date handling.
  - When a recurring task is completed, its completion is logged in history and its next due date is automatically calculated and scheduled. One-time tasks stay completed.
  - Custom reminder timing: Choose notifications *At due time*, *15 minutes before*, *1 hour before*, or *1 day before*, or turn reminders off.
  - Overdue badges clearly highlight pending tasks past their due time.
- 💉 **Vaccination Tracking**: Record vaccine name, date given, optional next due date, and notes. Highlights upcoming and overdue vaccinations.
- 🏥 **Health Records**: Log, edit, and delete dated entries such as vet visits, surgeries, dental cleanings, or treatments.
- ⚖️ **Weight Tracking & Trend Chart**: Log numeric weight values with custom measurement dates and unit selection (`kg` or `lb`). Includes a custom Compose line trend chart that converts entries to a common unit (`kg`) so mixed entries plot accurately.
- 📋 **Care Task Management**: Create, view, edit, and delete care tasks tailored to each pet (*Feeding*, *Grooming*, *Bathing*, *Flea & Tick Treatment*, *Medication*, *Exercise*, *Vet Appointment*, or custom categories).
- 🔍 **Dynamic Task Filtering**: Instantly filter tasks by **All Tasks**, **Pending**, or **Completed**.
- ✅ **Interactive Task Completion**: Mark tasks as done with animated visual feedback. Completed tasks automatically move to completion history.
- 📜 **Completion History Timeline**: View a chronological history log of all completed care tasks for each pet.
- 🔔 **Scheduled Local Notifications**: Automated reminders powered by Android **WorkManager**.
- 🧹 **Atomic Cleanup on Pet Deletion**: Deletes pet, care tasks, care history, weight records, vaccinations, and health records in a single Room transaction, while cancelling all scheduled WorkManager notifications.

---

## 🛠️ Technologies Used

| Category | Technology / Library | Description |
| :--- | :--- | :--- |
| **Language** | [Kotlin](https://kotlinlang.org/) (v2.2.10) | Primary programming language |
| **UI Toolkit** | [Jetpack Compose](https://developer.android.com/jetpack/compose) (M3 BOM 2026.02.01) | Declarative UI framework using Material 3 |
| **Architecture** | MVVM + Repository Pattern | Clean separation of concerns |
| **Local Database** | [Room Database](https://developer.android.com/training/data-storage/room) (v2.8.5) | SQLite object mapping with KSP |
| **Networking** | [Retrofit](https://square.github.io/retrofit/) (v2.11.0) & Gson | REST client for Dog API and Cat API |
| **Background Work** | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) (v2.9.0) | Background job scheduling for reminders |
| **Navigation** | [Navigation Compose](https://developer.android.com/jetpack/compose/navigation) (v2.7.7) | Declarative screen routing |
| **Image Loading** | [Coil Compose](https://coil-kt.github.io/coil/) (v2.7.0) | Asynchronous image loading for pet photos and breed previews |
| **Annotation Compiler** | [KSP](https://developer.android.com/build/migrate-to-ksp) (v2.2.10-2.0.2) | Kotlin Symbol Processing for Room DAOs |

---

## 🔑 Local API Configuration

The app integrates with **The Dog API** (`https://api.thedogapi.com/`) and **The Cat API** (`https://api.thecatapi.com/`). Both providers support `x-api-key` header authentication and a free-tier limit of 10 requests per minute.

To set up API keys locally:
1. Create or edit `local.properties` in the root directory:
   ```properties
   DOG_API_KEY=your_dog_api_key_here
   CAT_API_KEY=your_cat_api_key_here
   ```
2. If no keys are provided, the app continues to function normally (falling back to unauthenticated public requests or manual breed entry).
3. `local.properties` is untracked by Git to keep credentials out of version control.

---

## 🏛️ Project Architecture

```
com.example.petcare/
├── MainActivity.kt                      # Main Activity hosting Navigation NavHost
├── data/                                # Data Layer (Entities, DAOs, Room DB, Repositories)
│   ├── AppDatabase.kt                   # Room Database definition & schema migrations (v7)
│   ├── Pet.kt                           # Pet Room Entity (with cached breed info fields)
│   ├── CareTask.kt                      # Care Task Room Entity (with reminder lead time)
│   ├── CareHistory.kt                   # Care Task History Room Entity
│   ├── WeightRecord.kt                  # Weight Measurement Room Entity
│   ├── Vaccination.kt                   # Vaccination Record Room Entity
│   ├── HealthRecord.kt                  # Health Record Room Entity
│   ├── PetDao.kt                        # Data Access Object for Pet operations & atomic transactions
│   ├── CareTaskDao.kt                   # Data Access Object for Care Tasks & History
│   ├── WeightDao.kt                     # Data Access Object for Weight Records
│   ├── VaccinationDao.kt                # Data Access Object for Vaccinations
│   ├── HealthRecordDao.kt               # Data Access Object for Health Records
│   ├── PetRepository.kt                 # Repository layer for Pet operations
│   ├── CareTaskRepository.kt            # Repository layer for Care Task operations
│   ├── WeightRepository.kt              # Repository layer for Weight Record operations
│   ├── HealthRepository.kt              # Repository layer for Vaccination & Health operations
│   └── BreedRepository.kt               # Repository layer for Dog & Cat API breed fetching
├── network/                             # Network Layer (Retrofit DTOs & API Services)
│   ├── BreedDto.kt                      # DTO models for Breed API response
│   ├── BreedApiService.kt               # Retrofit interfaces for Dog & Cat APIs
│   └── NetworkClient.kt                 # Retrofit client instances
├── ui/                                  # Presentation Layer (Compose Screens & ViewModels)
│   ├── PetListScreen.kt                 # Pet Dashboard & Profile List
│   ├── PetDetailsScreen.kt               # Pet Details & Breed Insights Screen
│   ├── AddPetScreen.kt                  # Add & Edit Pet Form Screen (with Photo Picker & Breed Lookup)
│   ├── CareTaskScreen.kt                # Care Tasks & Activity History Screen
│   ├── AddCareTaskScreen.kt             # Add & Edit Care Task Form Screen (with lead time & recurring options)
│   ├── PetHealthScreen.kt               # Health Hub Screen (Vaccinations, Health Records, Weight Log)
│   ├── WeightTrackerScreen.kt           # Weight Tracker & Compose Line Trend Chart
│   ├── PetViewModel.kt                  # ViewModel for Pet, Breed API, Weight, and Health State
│   ├── CareTaskViewModel.kt             # ViewModel for Care Task & Reminder State Management
│   └── theme/                           # Color, Theme, and Typography definitions
├── utils/                               # Utilities
│   └── ImageUtils.kt                    # Private storage image copying helper
└── worker/                              # Background Scheduling Layer
    └── ReminderWorker.kt                # WorkManager CoroutineWorker for local notifications
```

---

## ⚙️ Prerequisites

- **Android Studio**: Android Studio Ladybug (2024.2.1) or higher.
- **JDK Version**: Java Development Kit (JDK) 11.
- **Android SDK**: Compile SDK `37`, Target SDK `37`, Minimum SDK `24` (Android 7.0+).
- **Gradle**: Gradle 8.x (managed via included Gradle Wrapper).

---

## ▶️ Setup and Run

1. Clone or download the repository and open its root folder in Android Studio.
2. Install the Android SDK platform specified in the prerequisites and sync the project using the included Gradle wrapper. Use a Gradle JDK compatible with the Android Gradle Plugin configured in the project.
3. For authenticated breed lookup, follow the **Local API Configuration** section above.
4. Select an emulator or connect an Android device running API 24 or later, then click **Run**.
5. Grant notification permission when prompted to receive care reminders.

---

## 💾 Database Architecture & Migrations

The app uses **Room Database** over SQLite (`pet_care_database`).

- **Database Version**: `7`
- **Tables**: `pets`, `care_tasks`, `care_history`, `weight_records`, `vaccinations`, `health_records`.
- **Migrations**:
  - `MIGRATION_4_5`: Adds care task detail columns and category column to care history.
  - `MIGRATION_5_6`: Adds breed detail columns to `pets` table and creates `weight_records` table.
  - `MIGRATION_6_7`: Adds `reminderLeadTime` column to `care_tasks` table and creates `vaccinations` and `health_records` tables.
- All migrations are non-destructive and preserve existing user data.

---

## 🛠️ Verification & Checks Executed

- **Compilation & Assembly**: Executed `./gradlew assembleDebug` — **BUILD SUCCESSFUL**.
- **Unit Tests**: Executed `./gradlew testDebugUnitTest` — **PASSED** (1 passed, 0 failed).
- **Schema Migration**: Verified `MIGRATION_6_7` upgrades Room database without data loss.

---

## Known Limitations and Future Improvements

| Known limitation | Possible improvement |
| --- | --- |
| Profiles, history, and health records are stored on the device. | Add backup and restore or optional cross-device sync. |
| Live breed search requires internet access and covers dogs and cats. | Expand species coverage and cache more breed results for offline search. |
| Reminder delivery depends on notification permissions and Android background scheduling. | Show notification status in the app and help users locate the relevant settings. |

