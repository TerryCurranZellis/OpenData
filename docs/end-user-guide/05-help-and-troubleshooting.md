# Logs, help and troubleshooting

**Document ID:** USER-END-006  
**Version:** 4.0.0 (documentation); applies to OpenData 4.5.1  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

## Review the application log

The live execution window shows the current task. The separate application log viewer shows the current application log file.

1. Choose **Details > Logs** (or the Logfile toolbar button).
2. Check the log location shown in the viewer.
3. Scroll to the relevant operation and read its messages in order.
4. Note the plugin ID, time, final outcome and the first meaningful error.
5. Close the viewer when finished.

![Application log viewer](../screenshots/gui-log-viewer.png)

Logs can contain local paths, configuration information or provider details. Share only the relevant, sanitised extract with authorised support personnel; never publish an entire operational log without checking it.

## Troubleshoot common problems

| What you see | What to do |
|---|---|
| Initial configuration opens unexpectedly | Stop; check the working directory and saved configuration with your administrator. Do not initialise an existing database again. |
| Setup cannot connect to SQL Server | Confirm the server is running, the host and TCP port are correct, the SQL login is valid, and certificate trust is configured. |
| Setup cannot create objects or save configuration | Ask the administrator to check SQL permissions, disk permissions and the key/configuration folders before retrying. |
| No plugins registered or unable to load plugin details | Check that initialisation succeeded and SQL Server is accessible. Ask support to verify the runtime plugin JAR and registry. |
| No new plugins found | If the supplied plugins are already registered, no action is needed. Otherwise confirm the approved definition is in the scanned folder. |
| No plugin selected | Tick the checkbox in the Selected column, not merely the row. |
| Plugin Detail requires one selection | Clear the other checkboxes and select one plugin. |
| Plugin cannot run because it is disabled | Inspect its configuration, enable the intended plugin and retry. |
| Source download or timeout error | Check network access and provider availability; ask support to review the source URL and timeout settings. |
| Invalid source data or date | Do not edit the source merely to hide the error. Report the provider, date range and message; check for changed formats. |
| Dry-run succeeds but Execute fails | A dry-run does not test all database writes. Ask support to check permissions, SQL errors and transaction outcome before retrying. |
| Dry-run leaves last-run columns unchanged | Expected behaviour. Read the Dry-run outcome in the log. |
| Close is unavailable in the execution window | Work is still active. Allow it to complete; contact support if the log stops progressing for an unusually long period. |
| One plugin fails in a multi-plugin run | Identify the unsuccessful plugin in the summary and logs. Review other outcomes separately; retry only after correcting the failure. |

![Representative unsuccessful public-data execution — completion status and error log](../screenshots/gui-execution-log-failure.png)

## Ask for assistance

Provide your support contact with:

- OpenData version from **Help > About**;
- the plugin ID and whether the task was Dry-run or Execute;
- the time of the problem and a short description of what you did;
- the sanitised error message or screenshot;
- whether any other plugins succeeded.

Do not send passwords, encryption key files, unredacted connection strings, private statements or personal location data.

## Open Help and check the version

Press **F1** in the main window, choose **Help > Help**, or click the blue circle with a white question mark on the toolbar. OpenData opens the installed compiled Windows Help when available; otherwise it displays its built-in JavaFX Help viewer. The compiled Help contains this User Guide. When running from a source checkout, generate the User Guide CHM before opening Help. The installed Windows package includes the CHM when built with Help enabled.

![OpenData Help window](../screenshots/gui-help.png)

Choose **Help > About** to view the application version, Java runtime and other product information. For this guide, the application version should be 4.5.1. Select **OK** to close the About dialog.

![OpenData About dialog](../screenshots/gui-about-dialog.png)

## Close OpenData

After any active operation has finished, select **Close** in its execution window, then choose **File > Exit**, the Exit toolbar button, **Alt+X** in the main window or the ordinary window close control.

Your registered plugins, saved settings and collected database data remain available for the next session. You do not need to repeat initialisation.

Keep the protected configuration and encryption key backed up according to the administrator's arrangements. Do not delete operational files simply to reset the application. If OpenData must be moved to another computer, ask the administrator to plan the migration.
