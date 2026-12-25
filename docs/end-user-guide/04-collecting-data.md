# Collecting data

**Document ID:** USER-END-005  
**Version:** 4.6.0 candidate  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

## Choose the right type of run

| Action | Use it when | Effect |
|---|---|---|
| Dry-run | Testing a new plugin, changed settings or provider availability | Retrieves and prepares data but does not write provider data or generic run-audit rows. |
| Execute | Ready to update the database | May insert, update or replace provider data according to the plugin's rules and records the ordinary run outcome. |

A Dry-run may still require the database for configuration, an internet connection, temporary files and logging. It can take a similar amount of time to extraction and transformation in a normal run. It does not prove that the final database write will succeed.

## Your first Dry-run

For this worked example, use the public Ofgem Energy Price Cap plugin. It does not require personal statements or private source files.

Before starting, make sure you have completed initialisation, checked the stored Ofgem settings, enabled the plugin and confirmed that the network permits access to its source.

1. In the main window clear other selections, then tick `ofgem` in **Selected**.
2. Confirm that it is enabled.
3. Choose **Execute > Dry-run**, click the Dry-run toolbar button or press **Alt+Y**.
4. Check that the confirmation lists only `ofgem` and explains that provider data will not be written.
5. Select **OK** to begin, or **Cancel** to abandon the operation.

![Confirm a Dry-run](../screenshots/gui-dry-run-confirm.png)

OpenData opens the execution window and begins processing. The log shows what is happening as the plugin runs.

## Understand the stages

Every plugin has the same basic lifecycle, although the exact log messages and work vary.

| Stage | What OpenData is doing |
|---|---|
| Initialise | Checks settings and prepares the plugin for the task. This is not the first-run installation wizard. |
| Extract | Obtains the requested source data, such as a workbook, CSV file or weather response. |
| Transform | Reads, validates and converts the data into the required format. |
| Load | In Execute mode writes the prepared data; in Dry-run mode follows the plugin's non-writing path. |
| Finalise | Completes the operation, reports results and performs applicable cleanup. |

![Execution window while processing — Close unavailable](../screenshots/gui-execution-log-running.png)

The execution log scrolls as new messages arrive. It remains open when the work finishes so you can inspect it. While a run is active, **Close** is disabled and there is no ordinary cancellation button. Do not force the process to stop simply because a large source takes time.

## Check the outcome

![Execution window after processing — Close available](../screenshots/gui-execution-log-complete.png)

1. Wait for the completion message.
2. Read the summary. **Completed successfully** indicates that the selected operations succeeded; **Completed with failures** means one or more did not succeed. **Execution could not be completed** indicates that execution itself failed.
3. Review any warnings and errors. For a successful dry-run, look for the relevant source and processing information and non-writing metrics.
4. Select **Close** when enabled.

A successful Dry-run does not mean data has been saved. The main table's **Last Run Status** and **Date of Last Run** are not replaced by Dry-run results.

### Understanding record counts

Plugins may report the number of records read, inserted, updated and skipped. A record is a unit of data, such as one day of weather observations.

- **Read**: records processed or considered by the plugin.
- **Inserted**: new rows written during a normal run.
- **Updated**: existing rows changed during a normal run.
- **Skipped**: records not written, for example in a dry-run or because data is already present.

Counts may use UK grouping separators (for example 1,234); formatted display values do not change stored data. Exact meanings vary by provider. A skipped row is not automatically an error. Check the final result and the associated messages rather than judging a run solely by the counts.

## Your first normal Execute

Proceed only if the Dry-run succeeded, the settings are correct and you have permission to write to the target database.

1. Select only the same enabled Ofgem plugin.
2. Choose **Execute > Execute**, click the Execute (Process) toolbar button or press **Alt+P**.
3. Read the confirmation. It warns that persistent data may be inserted or updated.
4. Select **OK** if you intend to store the data.

![Confirm a normal Execute](../screenshots/gui-execute-confirm.png)

5. Observe the execution log until processing has completed.
6. Review the final result and select **Close**.
7. Check the refreshed plugin table. The normal run status and date should reflect the completed operation.

![Main window after a successful normal Execute — last run status and date updated](../screenshots/gui-main-window-after-execute.png)

A successful run stores data according to the plugin's load rules. Ofgem replaces the corresponding price-cap period in a transaction. The other public providers have their own insertion/update rules. Repeating a run can update previously loaded data, not simply append a new copy.

To view the data itself, use an approved database reporting or analysis tool. OpenData's plugin table displays operation status, not the collected dataset.

## Run more than one plugin

After successfully testing each intended plugin separately:

1. Review the settings and enabled state for every plugin you want to run.
2. Tick only those plugins.
3. Check the selection count.
4. Choose **Execute > Dry-run** or **Execute > Execute**.
5. Verify the complete list in the confirmation and select **OK**.
6. Review each plugin's outcome in the combined execution log.

OpenData may process several plugins concurrently, subject to the configured execution limit. Messages may be interleaved. A successful plugin can coexist with a failed plugin in the same run; do not assume that a failure reverses another plugin's successful transaction.

For the first session, keep the selection to one public-data plugin. Larger historical weather or electricity imports can use significant network, database and processing resources. Ask the administrator to approve the date ranges before a large collection.

## Everyday checklist

For each subsequent session, start the application, allow the table to load, check the intended plugins and their settings, dry-run if appropriate, execute only after approval, review the results and close normally.
