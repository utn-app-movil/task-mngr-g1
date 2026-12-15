# Task Management Application

An Android application developed using Kotlin, Jetpack Compose (Material 3), and Room Database following Clean Architecture and MVVM design patterns.

---

## Features and Completed Functionalities

### Complete CRUD Functionality
- **Create**: Add new tasks with title and description using the Floating Action Button and modal dialog.
- **Read**: Display reactive list of active and completed tasks.
- **Update**: Edit existing task details (title, description, and completion status) through edit mode.
- **Delete**: Remove tasks permanently from the database.

### Confirmation Dialogs
- **Update Confirmation**: Displays a confirmation dialog before saving modifications to an existing task.
- **Delete Confirmation**: Displays a confirmation dialog before deleting a task.

### Search Functionality
- Real-time search bar to filter tasks by title or description.
- Select any filtered task to view or edit its details.

### Architecture and Data Management
- **Room Database Persistence**: Fully integrated local database (`AppDatabase`, `TaskEntity`, `ITaskDao`).
- **Dependency Injection & ViewModel Factory**: Clean architecture context-level injection (`AppDatabase.getDatabase(context)` and `TaskViewModelFactory`).
- **Localization**: All source code, state names, dialog strings, and content descriptions are written in English.

---

## Pending and Future Functionalities

- Task category tags and priority assignment.
- Due date reminders and system notifications.
- Cloud synchronization and data backup.

---

## Video Recording Demo

Access the video demonstration explaining the application functionalities:
- [Task Management App Demo Video](https://your-video-link-here)

---

## Branch and Pull Request Information

- **Temporal Branch**: `task6-TaskManagement`
- **PR Title Format**: `task6-<YourName>-TaskManagement`
- **Reviewer**: `ebarahonautn`
