# Booky

A personal library app for your digital books and documents. Point it at a folder, and Booky shows your books as a cover grid and lets you read them. It runs on Android and desktop.

> This is my first Kotlin project and multiplatform project. There is bound to be bugs.

![Library](screenshots/library.png)

## Features

- Library grid with book covers, titles, authors and reading progress
- Reads EPUB and PDF files (Possible to add support for more later)
- Page view with a slider to jump through long books and a scroll view, both selectable in settings or during reading
- Reading position is saved automatically in short time lapses. (Can still lose progress on crash or forceful close)
- Edit a book's title, author and cover (Doesn't touch files!)
- Refresh button to rescan the library folder
- Group your files in collections inside the app
- Sync reading progress between devices for documents/books present in both devices (needs two devices to be on the sync screen)
- Your library data lives inside the folder you choose. If you change it, you can always come back to an earlier folder by preserving the *json* file inside the folder. *It updates on startup, if it doesn't find a book named inside the json file. It will drop the entry*

![Reader](screenshots/reader.png)

## Project structure

The project uses Gradle and has three modules:

| Module       | What it holds                                                                 |
|--------------|-------------------------------------------------------------------------------|
| `shared`     | The app code. Common code lives in `commonMain`, with `jvmMain` and `androidMain` for platform-specific parts |
| `desktopApp` | The desktop window and packaging settings                                     |
| `androidApp` | The Android app entry point                                                   |

## Usage

1. Open Booky and choose the folder where your books are.
2. Tap a book to read it. Tap the middle of the screen to show or hide the bars.
3. Tap the sides of the page, or use the arrow keys on desktop, to turn pages.
4. Use the slider in the bottom bar to jump to another part of the book.
