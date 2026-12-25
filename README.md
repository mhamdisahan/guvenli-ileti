# Güvenli İleti

A Computer Security course project for exchanging encrypted text messages and PDF files. The JavaFX client encrypts the content with AES-256-GCM. A Spring Boot service checks who can retrieve each message and uses PostgreSQL for storage.

## Project map

| Directory | Contents |
| --- | --- |
| [kripto_frontend](kripto_frontend) | JavaFX desktop client, sign-in, messaging and administration |
| [kripto_backend](kripto_backend) | Spring Boot API, accounts, sessions, authorization and delivery |
| [deploy/init](deploy/init) | PostgreSQL schema and database permissions |
| [packaging/windows](packaging/windows) | Launcher and database setup source files from the Windows demo |

## Run the classroom demo

Use the **Windows ZIP submitted separately on Drive**. Extract it to a new folder on Windows with JDK 17 or later and open `Yerel-Baslat.cmd`. Read `ILK-ACILIS.txt` in that package for first sign-in instructions. The launcher creates the accounts and local database on the first run. The source archive downloaded from GitHub does not contain the packaged JavaFX client, PostgreSQL runtime or server binary required by the launcher.

The local demo delivers verification codes and message keys to files on the same PC. It sends no real SMS. The server participates in key delivery, so this design does not provide end-to-end secrecy against the server. Use fictional data for demonstrations.

## Build from source

Install a JDK (17 or later), set JAVA_HOME and allow Maven to download dependencies. From the repository root in Windows PowerShell, run each build separately.

~~~powershell
cd kripto_backend
.\mvnw.cmd -DskipTests package
cd ..\kripto_frontend
.\mvnw.cmd package
cd ..
~~~

To run the client against the demo server, start the separately supplied Windows demo and keep it open. In PowerShell, use the port shown by the launcher if it differs from 16060.

~~~powershell
$env:KRIPTO_BACKEND_URL = "http://127.0.0.1:16060"
cd kripto_frontend
.\mvnw.cmd javafx:run
~~~

See [administration](YONETIM.md) for role permissions. The [optional server guide](VPS-KURULUM.md) covers a separate Docker deployment with an external SMS provider. The classroom demo needs no provider account.

This source copy excludes local credentials, database contents, test fixtures, generated codes and build outputs. Keep runtime data outside version control.
