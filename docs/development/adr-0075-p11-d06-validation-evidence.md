# ADR-0075 P11-D06 owner validation evidence

**Recorded:** 24 December 2026  
**Candidate:** OpenData 4.6.0  
**Repository baseline:** `2713eee9117171f9ed69ff54ad1b2a431165333c` (branch head when evidence was recorded; the console excerpt does not independently identify the tested SHA).

The owner supplied Windows PowerShell results confirming the all-format build
completed for five manifests. Strict source/relative-link/diagram-file validation
reported zero errors and zero warnings. All twenty output checks passed.
The DOCX presentation check verified five documents, 220 table grids and five
code styles.

## Reported output inventory

| Document | Format | Bytes | Result |
|---|---|---:|---|
| AdministratorGuide | Html | 2773686 | PASS |
| AdministratorGuide | Docx | 1868597 | PASS |
| AdministratorGuide | Pdf | 2109024 | PASS |
| AdministratorGuide | Chm | 1885685 | PASS |
| APIReference | Html | 2635037 | PASS |
| APIReference | Docx | 1879175 | PASS |
| APIReference | Pdf | 2122472 | PASS |
| APIReference | Chm | 1894785 | PASS |
| DeveloperGuide | Html | 3651401 | PASS |
| DeveloperGuide | Docx | 2181296 | PASS |
| DeveloperGuide | Pdf | 3528272 | PASS |
| DeveloperGuide | Chm | 2298607 | PASS |
| TechnicalUserGuide | Html | 3270643 | PASS |
| TechnicalUserGuide | Docx | 2170809 | PASS |
| TechnicalUserGuide | Pdf | 2171313 | PASS |
| TechnicalUserGuide | Chm | 2185756 | PASS |
| UserGuide | Html | 3244039 | PASS |
| UserGuide | Docx | 2048366 | PASS |
| UserGuide | Pdf | 1980724 | PASS |
| UserGuide | Chm | 2130318 | PASS |

## Reported SHA-256 values

The following values are transcribed from the owner's console output.
They are historical evidence, not independently recomputed checksums of
the binary files. Regenerated manuals may have different hashes.

```text
24D02A27A65341CB1BAFAB8C3F6E2121D3794C76F71EE27FD88409F8C2302C73  AdministratorGuide.html
1941F562CCD422D569920E9D2A213D6D9429A983E40CD5D5AE446508DD538462  AdministratorGuide.docx
53C6DEC899291894794DAF4B22AF1C7D3A1B6CB57D393D92A9E4F26BD61A8759  AdministratorGuide.pdf
CE67F76319FF7E7B85B3F5FC8154AA7860E0A022B6D1998532A4B158BEBC565F  AdministratorGuide.chm
AF7398DAF4B60A60BC371DEFFB45D2AE0DD08EF3174776F6CF2B8D3256F81D74  APIReference.html
08821C87A4B07DA6F02397F76ACE18C97C5E988CC5E42814B49EB250D3FFFC2A  APIReference.docx
828977241566023D431507929B61543579E3C6BDC6105E2BDA77622488BDB1BC  APIReference.pdf
8F34D6B33FCA8277E0B72E4E8D740A025A0FB49C53946AC5D5F79E602C0BC0C9  APIReference.chm
82438BD2E6A69DE3E8BFD82C764CAD910B248A8BA87AD4FAB22D46EA5BE82A3B  DeveloperGuide.html
C526081AFD0D6600BDC818C791C7191DC9B4E7F18F262DD4FA98724BA0B70A8E  DeveloperGuide.docx
D9B4287DEC1BCFF849293FFEDD4D40D75C083A304440E55DF49E91667FC63756  DeveloperGuide.pdf
DA43D026D95BCA0E75BECBDB97522A445DF758B066BC285DF793852FF2954FF3  DeveloperGuide.chm
C5F7D9290B573C4C9371A1FB53009FBF29BCBDAE7B2ED84C4504B57F9509AAF8  TechnicalUserGuide.html
8778A61C9FECE98D84A5199D41ABF25BF6D6CA91651ABAC67590B6D166973AD8  TechnicalUserGuide.docx
91B2AD5BBF3D4AF9DAD5D57F4479DB11E29500745689E661CDF1B29455C24642  TechnicalUserGuide.pdf
F157717693585D36F19AC77D63C38B064F7A7935499A4A6DDA6BA049D85176A8  TechnicalUserGuide.chm
29CD65A7E99FB06E76223ADDC7E15145C19A431EFC57C635232ABDC88AFA86BD  UserGuide.html
E2BC84D914157B17711F682F7583F7EBAD89D3156B8E3E73796D898225422B98  UserGuide.docx
8B043A9FAA8D1C84D55ACDEB258C769DB90D534B2381E1BF7CAE1A5AFE4DDDB2  UserGuide.pdf
90ACDD9A7120907F2BDF1851C57F5B6677023D33923402515FABAAE3F4BFDE44  UserGuide.chm
```

## Remaining acceptance

The automated D06 build and validation gate passed. Visual review of manuals,
CHM contents/search, actual GUI captures and packaged runtime remain release
requirements. The supplied excerpt does not establish that every intermediate
compiler warning was absent or that a fresh diagram render was performed;
retain the full build logs for release evidence. No binary manuals were
inspected here. Final source audit and fresh aggregate Javadoc, strict Maven
verification, API-only example compilation and Windows packaging remain D07
checks. Do not reuse these checksums as final publication checksums after a
subsequent documentation build.
