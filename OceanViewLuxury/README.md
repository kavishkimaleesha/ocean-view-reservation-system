# Ocean View Resort - Luxury UI + Java/MySQL Backend

This ZIP includes:
- MySQL schema + seed
- Java backend web service (no frameworks)
- Luxury-style UI (HTML/CSS/JS) inspired by premium hotel websites (original design, not copied)

## Database
Run:
- database/schema.sql
- database/seed.sql

## Add MySQL JDBC driver
Download MySQL Connector/J and place it in:
backend/lib/
(e.g., mysql-connector-j-8.x.x.jar)

## Configure DB
Edit:
backend/resources/config.properties

## Run backend (from backend/)
Windows PowerShell:
```powershell
mkdir out
javac -cp "lib/*" -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName)
java -cp "out;lib/*" com.oceanview.app.Main
```

macOS/Linux:
```bash
mkdir -p out
javac -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*" com.oceanview.app.Main
```

## Open UI
Open ui/index.html in your browser.

Images are in ui/assets/images (placeholders). Replace anytime.
