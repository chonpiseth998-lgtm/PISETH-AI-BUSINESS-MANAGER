# PISETH AI BUSINESS MANAGER — Android Demo

A Khmer-first Android demo built with Kotlin + Jetpack Compose.

## Demo features
- Dashboard with sample income, expenses, profit and customer debt totals
- Add income and expense records
- Add customer debt records
- Simple summary report

## Important limitations
- This is a prototype/demo, not a production accounting system.
- Data is held in app memory and is lost when the app process is closed.
- No login, cloud sync, backup, payment processing, AI integration, tax calculations, or security audit yet.
- Sample figures are fictional. Do not use for real financial decisions.

## Build APK using GitHub Actions
1. Upload this project folder to a new GitHub repository.
2. Open the repository's Actions tab.
3. Create `.github/workflows/android.yml` using the workflow supplied in this project.
4. Run the workflow and download the `app-debug` artifact.

## Local build
Requires JDK 17 and Gradle 8.9:
`gradle :app:assembleDebug`
