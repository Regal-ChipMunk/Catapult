<div align="center">
  <img src="app/src/main/res/drawable/catapult_app_icon_1796306516880.jpg" width="110" height="110" alt="Catapult App Icon" style="border-radius: 22px;" />

  <h1>Catapult v1.0.1</h1>
  <p><strong>Your offline-first, custom NEET-PG Question Bank &amp; timed quiz companion for Android.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" height="16" alt="Android 7.0+" />
    <img src="https://img.shields.io/badge/Built%20With-Kotlin%20%26%20Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" height="16" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Storage-100%25%20Offline%20(Room)-0F766E?style=flat-square" height="16" alt="Offline Storage" />
  </p>
</div>

---

## ✨ What is Catapult?

**Catapult** lets medical students and educators build, organize, and practice their own custom **NEET-PG** question bank—completely offline, with zero clutter.

- 📝 **Author Custom Q&As** — Write 4-option clinical vignettes with rich text formatting and attached images.
- ⏱️ **Timed Practice Blocks** — Filter by specialty, difficulty, and question type to simulate real exam pressure.
- 📖 **Study & Revise Modes** — Read explanations for unsolved questions or review past mistakes in one place.
- 📦 **Portable Backups** — Export and share your entire question bank (including images) as `.json` or `.zip`.
- 🌗 **Light & Dark Mode** — Clean editorial design built for comfortable late-night study sessions.

---

## 📱 How to Use the App

### 1. Create Your Question Bank
Tap **Add Custom Question** on the Home screen to author a question:
1. Pick a **Subject** (from 19 NEET-PG specialties), **Difficulty** (`Foundational`, `NEET-PG Level`, `Challenge`), and **Question Type** (`Clinical`, `Theoretical`, `Mixed`).
2. Enter your **Question Stem** using the formatting toolbar (**Bold**, *Italic*, bulleted/numbered lists) and optionally attach a `.webp`, `.jpg` or `.png` image.
3. Fill in all **4 Answer Options** (`A`–`D`) and select the correct answer.
4. Add an **Answer Explanation** (with an optional explanation image) so you can review why the right option works and the others don't.
5. Tap **Add Next Question** to keep authoring, or **Save & Return Home**.

> 💡 *Your last selected Subject, Difficulty, and Question Type are remembered automatically to speed up batch entry.*

---

### 2. Take a Timed Quiz Block
Tap **Start** on the Home screen to configure your practice session:
- **Subjects:** Select specific specialties, or use **Select all / Clear all**.
- **Filters:** Narrow down by **Difficulty** and **Question Type**.
- **Question Count:** Slide to choose between **1 – 100** questions.
- **Repeat Answered Questions:** Toggle off to focus only on fresh questions, or toggle on to re-practice your entire pool.

During the quiz, answer before the countdown timer ends, read the instant **Answer Result** rationale after each question, and view your **Block Summary** (`Correct`, `Incorrect`, `Unattempted`) at the end.

---

### 3. Study & Revise
From the Home screen, switch between two focused review modes anytime:
- **Study** *(Unsolved Questions)* — Browse questions you haven't attempted yet alongside their explanations, filtered by subject.
- **Revise** *(Solved Questions)* — Review previously answered questions, filter by `All`, `Correct`, or `Incorrect`, filter by subject, and sort by attempt order.

---

### 4. Customize & Back Up (`Settings` ⚙️)
Tap the **Settings** icon in the top-right corner of the Home screen to:
- **Toggle Dark Mode**.
- **Set Daily Question Goal** to track your Home progress bar and accuracy.
- **Adjust Timer Mode**.
- **Import / Export Data:**
  - **Export / Import `.json`** — Lightweight backup of questions, options, explanations, and progress.
  - **Export / Import `.zip`** — Full portable archive including all attached question and explanation images.
- **Clear All Data:** Permanently reset your question bank, numbering, and quiz progress when starting fresh.

---

## 📥 Installation

### Option 1: Install the APK (Recommended for Users)
1. Go to the [**Releases**](../../releases) page of this repository.
2. Download the latest `Catapult-v1.0.1.apk` file on your Android device (Android 7.0 / API 24 or higher).
3. Open the downloaded `.apk` and allow installation from your browser/file manager if prompted.

### Option 2: Build from Source (Developers)
1. Clone this repository and open it in **Android Studio**.
2. Wait for Gradle sync to complete.
3. Run the `app` configuration on an emulator/device, or generate a signed APK via **Build → Generate Signed App Bundle / APK…**.
