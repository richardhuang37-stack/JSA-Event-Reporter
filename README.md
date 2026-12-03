# JSA Event Reporter

JSA Event Reporter is a JavaFX desktop application for organizing Japanese Student Association (JSA) events, E-Board members, and task assignments.

## Features

- Create, edit, and remove events.
- Create and edit E-Board members.
- Add, edit, and remove assigned tasks, and toggle task completion.
- Filter tasks by member, identify overdue tasks, and track event completion progress.
- Automatically save and restore events, members, task assignments, attendance, deadlines, and completion states.

## Run locally

Requires JDK 21 or later and Maven. From the repository root, run:

```powershell
mvn -f jsa-event-reporter\pom.xml javafx:run
```

## Local data

The application automatically loads and saves JSON data in `.jsa-event-reporter/data.json` under its working directory. This location is outside Maven's `target` directory and is ignored by Git. Use the **Save** button to save manually.

If the data file is missing, the application starts with empty records. If it is invalid or unreadable, the application leaves the file untouched and blocks saves to protect the existing data.

## Build and reports

Run the unit tests and generate the JaCoCo and Javadoc reports with:

```powershell
mvn -B -ntp -f jsa-event-reporter\pom.xml clean verify site
```
