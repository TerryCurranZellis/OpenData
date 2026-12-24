# Initialising OpenData for the first time

**Document ID:** USER-END-003  
**Version:** 4.6.0 candidate  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

Initialisation is a one-time preparation process. It creates or completes the OpenData database, creates the objects needed by the supplied plugins, and saves the credentials for everyday operation. It does not automatically collect data.

Use a new, approved database. If you are not authorised to create databases and SQL logins, complete this section with your administrator.

## Step 1 of 3 — Database server

![Initial configuration — database server](../screenshots/gui-init-database-server.png)

Complete the fields using the details supplied by your administrator:

| Field | What to enter |
|---|---|
| SQL Server host | Server hostname or IP address. Leave the example `localhost` only if SQL Server is installed on this same computer. |
| TCP port | The actual SQL Server TCP port; `1433` is the initial value, not a guarantee. |
| Database name | The approved new database name; the initial value is `OpenData`. |
| Administrator login | A temporary SQL-authenticated account authorised to create databases, logins, tables and grant permissions. |
| Administrator password | The password for that temporary SQL login. It is not stored by OpenData. |
| Trust a self-signed SQL Server certificate (local installations only) | Normally leave unchecked. Only use this on an explicitly approved local test installation. |

The database name must start with a letter and contain only letters, digits and underscores. Do not enter an entire connection string or instance name in the host field; ask for the actual host and port.

1. Enter the required values and check them carefully.
2. Select **Next**.
3. If an entry is rejected, correct the indicated field and select **Next** again.

**Expected result:** the application account and encryption page opens. Moving to the next page does not by itself prove the database connection is working.

## Step 2 of 3 — Application account and encryption

![Initial configuration — application account and encryption](../screenshots/gui-init-application-account.png)

This page defines the account OpenData will use after setup. It is separate from the temporary administrator account.

| Field | What to enter |
|---|---|
| Application SQL login | The approved application login; `OpenData` is the initial value. |
| Application password | A strong password meeting your SQL Server policy. |
| Confirm password | Enter the same password again. |
| External AES key file | A private, writable filename for the key used to encrypt the saved database password. |

1. Enter the application login and password, then confirm the password.
2. Accept the default key location only if its access permissions and backup arrangements are suitable. Alternatively select **Browse...**.

![Selecting the external AES key filename](../screenshots/gui-init-aes-key-file-chooser.png)

3. Choose an approved private folder and filename. If a new key is needed, OpenData creates it during initialisation. If an existing valid key is selected, OpenData reuses it.
4. Check the path and select **Next**.

**Important:** if the application login already exists, use its current password; the wizard does not reset it. Never use the temporary administrator as the everyday application login. Keep the key outside the application source repository and shared folders. The key file is not itself encrypted. Losing it can prevent OpenData from decrypting its saved credentials. Arrange a protected backup with your administrator.

**Expected result:** the confirmation page opens without displaying the passwords.

## Step 3 of 3 — Confirm installation

![Initial configuration — confirm installation](../screenshots/gui-init-review.png)

1. Review the server, port, database name, application login, encryption key path and certificate option.
2. Check that this is the intended database. If any detail is incorrect, select **Back** and correct it.
3. Read the notice explaining that new registrations will be disabled and existing registrations retained.
4. Select **Initialise** only when you are satisfied.

OpenData uses the temporary administrator account to create or reuse the database and login, prepare its configuration and audit tables, install available plugin database objects, register new plugins and seed missing release defaults without overwriting existing settings. Setup verifies an encrypted initial backup before saving the bootstrap. Fresh database creation retains the existing OpenData comparison policy (`Latin1_General_CI_AS`). Database objects and existing settings are retained on retry; DDL and the bootstrap are outside the configuration transaction.

## Follow the installation progress

![Initial configuration — installation in progress](../screenshots/gui-init-progress.png)

The **Configuring OpenData** page displays an installation log. Read the messages as they appear. Do not close the application or interrupt SQL Server while setup is active; the wizard disables the relevant controls.

When setup succeeds, the log reports the processed definitions and verified initial backup directory. With a fresh database and the supplied plugin JAR, expect six new disabled registrations. Keep the backup and original AES key separately.

![Initial configuration — successful installation](../screenshots/gui-init-success.png)

1. Confirm successful registration, a verified initial configuration backup and no setup failure.
2. Select **Finish — Open OpenData**.
3. Allow the ordinary main window to load.
4. Check that the six supplied plugins appear and that each is disabled. Do not enable every plugin automatically.

![Main window immediately after initialisation — supplied plugins disabled](../screenshots/gui-main-window-first-run.png)

OpenData now uses its normal application account and the saved encrypted configuration. The next start should open the ordinary interface rather than repeating initialisation.

## If installation fails

![Initial configuration — representative failure](../screenshots/gui-init-failure.png)

The wizard reports the error and does not finish initialisation. The normal application window does not open. Some database objects may already have been created.

1. Read the last error and note the failed operation.
2. Select **Close** after the operation finishes.
3. Ask the administrator to correct the problem: for example, the server may be unavailable, the SQL password incorrect, permissions insufficient, a certificate untrusted or a configuration/key folder unwritable.
4. Restart the application and repeat the wizard using the same approved installation details and original AES key once the cause has been corrected.

Do not delete database objects, replace an existing key or manually mark setup complete to get past an error. The administrator should inspect any partially created database before retrying. Refer to the [technical first-run guide](../guides/first-run-initialisation.md) for recovery details.
