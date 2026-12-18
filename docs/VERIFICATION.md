# Lab 02 verification

Student: Priyansu Ranjan Kumar | 25 BCS 10705 | Group A  
Email: priyansu.25bcs10705@sst.scaler.com  
Verified on: 18 December 2026 (Asia/Kolkata)

## Automated API tests

Command: `./mvnw -B -ntp verify`

Result: **PASS - 9 tests, 0 failures, 0 errors, 0 skipped**. The executable JAR was built successfully using JDK 24 and Maven Wrapper 3.9.11; source targets Java 17.

| Test | Verified behavior |
| --- | --- |
| `emptyListsAndNoMatchesAreArrays` | Empty list and search responses for both modules |
| `profileCrudUsesDtosAndPreservesIds` | Profile create, list, get, full replace, single-field patch, preserved ID and untouched fields |
| `equipmentCrudUsesDtosAndCanReassignOwner` | Item CRUD, flat ownerId DTO, preservation and owner reassignment |
| `searchesMatchCompleteTagsIgnoringCaseAndDeduplicate` | Whole-tag matching, mixed case, normalization, owner lookup |
| `duplicateEmailIsCaseInsensitiveOnCreatePutAndPatch` | 409 on all duplicate write paths; unchanged email allowed; rejected writes roll back |
| `missingRecordsAndOwnersReturn404` | Missing get/PUT/PATCH, unknown owner create/update/lookup, existing owner with no items |
| `nullPatchAndEmptyPatchPreserveState` | Explicit nulls and omitted fields leave all editable fields unchanged |
| `invalidFieldsAndPartialPutsReturn400` | Missing required fields, partial PUT, blank text/tags, null tag elements, empty tag sets, bad email/IDs, missing search input, unknown fields and attempted ID writes |
| `creationProvidesLocationHeaders` | 201 responses and Location headers for both resources |

## Real-process persistence

Command: `python3 scripts/verify-persistence.py`

See `verification-results.json` for the actual result and sample response DTOs. This check performs HTTP calls to the executable JAR and uses a disk-backed H2 database across two distinct JVM runs.

## Packaging and CI

- Executable Spring Boot JAR: built by `./mvnw verify`.
- Maven wrapper: exercised locally.
- Postman collection: checked-in request bodies and status assertions; integration tests exercise the corresponding endpoints. The Postman GUI runner was not used locally.
- GitHub Actions: workflow configured to build, test and verify restart persistence. Local success is not a claim that remote CI has passed.
- Docker: see final local status below.

Docker validation was not run: the CLI is installed, but `docker info` reports that the local Docker daemon socket is unavailable. The Dockerfile and documented persistent-volume command are supplied for use when Docker Desktop is running.
