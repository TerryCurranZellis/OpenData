# Getting ready and starting OpenData

**Document ID:** USER-END-002  
**Version:** 4.0.0 (documentation); applies to OpenData 4.5.0  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

## Before you begin

Obtain the following from your administrator or the person responsible for the installation. Do not ask anyone to send passwords or encryption keys in ordinary email.

| What you need | Why |
|---|---|
| Approved OpenData 4.5.0 Windows application | The application and all supplied plugin components must be installed together. |
| Windows desktop and a suitable writable working folder | OpenData saves its configuration and operational files relative to the working folder. |
| A running Microsoft SQL Server instance | This stores configuration and collected data. The wizard does not install SQL Server itself. |
| SQL Server hostname, TCP port and desired database name | OpenData needs to locate the server and database. |
| Temporary SQL administrator login and password | Required for first-run database and plugin setup. |
| Separate application SQL login and password | Used for everyday database operations. |
| Approved private folder for the encryption key | Needed to protect the stored application database password. |
| Internet access to the public data providers | Required for online plugins; access may be restricted by your network. |

If OpenData is supplied as a complete Windows application image, its Java runtime may be included. If it is supplied as JAR files or a source checkout, ask the administrator to prepare the launcher and compatible JDK/JavaFX runtime using the Technical User Guide. The source build uses JDK 27 or later and targets Java 24 bytecode. JavaFX 27 requires at least Java 25; acceptance of the complete application on Java 25 remains a release check. You do not need NetBeans or Maven for routine use of an already packaged application.

## Start the application

1. Open the approved OpenData application folder or find the OpenData shortcut supplied with your installation.
2. Start **OpenData** (the graphical launcher, not OpenData-CLI). For an unpacked Windows application image, open `OpenData.exe`.
3. Use the same approved writable working directory each time. If launching through a Windows shortcut, ask the administrator to confirm its **Start in** folder. A different folder can cause OpenData to look for a different configuration.
4. On an unconfigured installation, the initial configuration wizard opens before the normal main window. Follow the next chapter.
5. On a previously configured installation, the ordinary startup sequence displays a splash screen and then the main window. Allow the plugin table to finish loading.

![OpenData startup splash](../screenshots/gui-splash-screen.png)

**Expected result:** either the first-run wizard or the normal main window is displayed. If neither appears, do not repeatedly launch the application. Ask the administrator to check the installation and application log.

> **Existing installations:** if you expected to open an existing database but see the initial configuration wizard, stop. Do not reinitialise the existing installation. Confirm the working directory and saved configuration with the administrator.

The application uses `config/application.properties` within its working directory for initial configuration. The supplied first-run defaults start with initialisation enabled. The wizard saves the completed configuration automatically; ordinary users should not edit this file to bypass the wizard.
