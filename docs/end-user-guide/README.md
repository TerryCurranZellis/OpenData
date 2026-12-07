# Welcome to OpenData

**Document ID:** USER-END-001  
**Version:** 4.0.0 (documentation); applies to OpenData 4.5.0  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

OpenData helps you collect information from different sources and keep it together in a Microsoft SQL Server database. You choose what to collect, check that it is available and run the collection when you need it. You do not need to write Java or SQL to carry out routine collection using the graphical interface.

This guide is for a new Windows user working with an administrator who can provide a SQL Server connection and approve the required plugins. It takes you from an unconfigured installation to your first successful data collection. It also explains routine operations and what to do when a task fails.

**Illustrations:** the referenced PNGs are labelled placeholders until approved captures from the running 4.5.0 application replace them. The instructions are based on the current interface and source, not fabricated screens.

## What OpenData does

A plugin is a ready-made data collection component. For example, the Ofgem plugin collects published energy price-cap data, while OpenMeteo collects daily weather data. A plugin has its own source, settings and database destination. The supplied public-data plugins are described in Appendix A.

OpenData retrieves and prepares the data, then stores it in SQL Server. It is not a reporting or charting application; use a suitable database reporting or analysis tool, with an authorised account, to view the stored records.

## Your first session

1. Obtain the approved OpenData installation and the database details from your administrator.
2. Start OpenData and complete the three-step initial configuration wizard.
3. Check that the supplied plugins are registered and disabled.
4. Review the settings of one public-data plugin, then enable it.
5. Perform a Dry-run to check that collection works without writing provider data.
6. If the test succeeds, Execute the plugin to store its data.
7. Review the results and close OpenData.

A new installation needs an administrator only for provisioning and approved configuration work. Do not use a personal or production dataset as a first-run demonstration.

## How to use this guide

Menu commands appear in bold, for example **Details > Plugin Detail**. Select the first menu and then the command. Buttons are also shown in bold. Text such as `OpenData` or `ofgem` is a name or identifier, not an instruction to type a password.

Follow these chapters in order on your first visit; return to an individual task as needed afterwards.

- [Getting ready and starting OpenData](01-getting-started.md)
- [Initialising OpenData for the first time](02-first-run.md)
- [Working with plugins](03-managing-plugins.md)
- [Collecting data](04-collecting-data.md)
- [Logs, help and troubleshooting](05-help-and-troubleshooting.md)
- [Appendix A — Supplied plugins and data sources](appendix-a-plugins.md)
- [Appendix B — Everyday terms and further help](appendix-b-glossary.md)
