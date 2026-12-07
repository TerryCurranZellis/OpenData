# Appendix B — Everyday terms and further help

**Document ID:** USER-END-008  
**Version:** 4.0.0 (documentation); applies to OpenData 4.5.0  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

| Term | Meaning |
|---|---|
| Application account | SQL login used by OpenData during everyday operation. |
| Database | The SQL Server store containing configuration and collected records. |
| Dataset | A collection of related source information. |
| Dry-run | A test of the non-writing processing path. |
| Enable | Permit a registered plugin to be run; does not start it. |
| Encryption key (AES key) | Private file needed to protect and recover the saved database password. |
| Execute | Start the normal collection and persistence operation. |
| Initialisation | One-time installation preparation, or the first lifecycle stage of an individual plugin run, depending on context. |
| Log | Chronological messages about what the application did. |
| Plugin | A component that collects and prepares a particular kind of data. |
| Plugin ID | Unique short name identifying the plugin. |
| Register | Make a plugin known to OpenData and store its definition. |
| Record | One logical item of collected information. |
| SQL Server | The database system used by OpenData. |
| Unregister | Remove a plugin's registration and stored configuration. |

## Further reading

The [Technical User Guide](../user-guide/README.md) provides command-line and detailed provider operating information. The [documentation index](../DOCUMENTATION-INDEX.md) lists the technical, administrator, developer and API manuals. The [first-run technical guide](../guides/first-run-initialisation.md) covers installation recovery and security in greater depth.

For users who need automation, the installed Windows console launcher is OpenData-CLI. Use the [command-line reference](../reference/command-line-reference.md) after initialisation has completed. The graphical interface is recommended for the first collection.
