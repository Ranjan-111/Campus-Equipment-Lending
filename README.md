# Campus Equipment Lending - Lab 02

| Student | Details |
| --- | --- |
| Name | Priyansu Ranjan Kumar |
| SST roll number | 25 BCS 10705 |
| SST email | priyansu.25bcs10705@sst.scaler.com |
| Group | A |
| Repository | https://github.com/Ranjan-111/Campus-Equipment-Lending |

A Spring Boot REST API for campus lending desks and their physical equipment units, completed through Lab 02. Base package: `edu.sst.campusequipmentlending`. Entry point: `CampusEquipmentLendingApplication`.

## Today's one-controller requirement

The provided Lab 02 handout specifies two controller classes with exact Java method names. For today's instruction to create **only one controller**, this project uses `CampusEquipmentLendingController` at `/api` for all 13 required HTTP endpoints. Controller methods have resource-specific names, such as `createProfile` and `createItem`, to keep one class readable. Both modules have their own service, entity, repository, and four DTOs; services retain every method name and return type specified in the handout. This is the intentional deviation from the handout's two-controller class structure.

The final-project brief supplies the overall direction. Loan requests, date availability, roles/JWT, approvals, notifications, pickup/return, atomic reservation conflicts, and the final-project demo belong to later labs. They are not represented as completed in this submission. Lab 02 also excludes pagination and a global error handler.

## Run locally

Requires a JDK 17 or newer and an internet connection for the initial Maven dependency download. Tested locally with JDK 24. Maven is provided by the checked-in wrapper.

```sh
./mvnw verify
./mvnw spring-boot:run
```

Windows: use `mvnw.cmd verify` and `mvnw.cmd spring-boot:run`.

The API listens at `http://localhost:8080`. In another terminal, load the sample from the PDF:

```sh
python3 scripts/seed-demo.py
```

The seed script creates Media Lab Lending Desk and Camera CAM-014 through the API, reusing existing sample records when run again. The program does not insert unsolicited data on startup.

Run the packaged application instead:

```sh
java -jar target/campus-equipment-lending-0.0.1-SNAPSHOT.jar
```

## Relational database

The default is an embedded, disk-backed **H2 relational database** at `./data/campus-equipment-lending.mv.db`; no separate database server is required. JPA/Hibernate creates and updates the tables. Run commands from the same project directory so they use the same database file. Stop the application with Ctrl+C before restarting it. Do not run two instances against the same file database.

| Environment variable | Default |
| --- | --- |
| `PORT` | `8080` |
| `DB_URL` | `jdbc:h2:file:./data/campus-equipment-lending` |
| `DB_USERNAME` | `sa` |
| `DB_PASSWORD` | empty |

For an isolated temporary database: `DB_URL='jdbc:h2:mem:demo' ./mvnw spring-boot:run`. In-memory data disappears when that process stops. To reset the default demo data, stop the app and remove the `data` directory. Database files are excluded from Git.

## Data and DTO decisions

- `LendingDeskProfile`: generated `Long id`, `name`, unique contact `email`, equipment `summary`, and `Set<String> tags` for supported categories.
- `EquipmentItem`: generated `Long id`, `name`, `description`, `Set<String> tags`, and a required JPA `@ManyToOne` relationship named `owner`. Each row represents one physical unit. Responses expose `ownerId`, not a nested JPA entity.
- Categories are represented as complete tag strings for this lab. Tags are trimmed, converted to lowercase, and deduplicated. Search compares a whole tag without regard to case using bound JPQL parameters and `distinct`.
- All text fields are required and nonblank on POST and PUT. Name limit: 120 characters; email: 254 with email validation; summary: 1,000; description: 2,000. Supply 1-20 tags, each nonblank and at most 60 characters. Owner IDs must be positive and refer to an existing desk.
- Each module has separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` record DTOs. Write DTOs have no generated-ID field. Unknown fields, including attempted ID changes, are rejected with 400.
- **PUT replaces the full editable state**: all editable fields must be supplied. The generated ID stays the same.
- **PATCH changes non-null supplied fields only**: omitted fields and explicit JSON `null` both mean “leave unchanged.” `{}` is a valid no-op. Fields cannot be cleared to null; empty tags and blank strings are invalid. A supplied tag set replaces the whole tag set.
- Email is stored in lowercase; service checks and a database unique constraint enforce uniqueness, including mixed-case duplicates. An unchanged email on the same record is allowed. Duplicate updates roll back.
- Transactions keep mapping within the service layer. Controllers never return JPA entities. Spring's built-in exception handling supplies error statuses; no global error handler is included.

## Endpoints

| HTTP | Full path | Result |
| --- | --- | --- |
| POST | `/api/profiles` | Create desk, 201 + Location |
| GET | `/api/profiles` | List desk response DTOs |
| GET | `/api/profiles/{id}` | Retrieve desk |
| PUT | `/api/profiles/{id}` | Full replacement |
| PATCH | `/api/profiles/{id}` | Partial update |
| GET | `/api/profiles/search?tag=media` | Complete-tag search |
| POST | `/api/listings` | Create equipment, 201 + Location |
| GET | `/api/listings` | List equipment response DTOs |
| GET | `/api/listings/{id}` | Retrieve equipment |
| PUT | `/api/listings/{id}` | Full replacement |
| PATCH | `/api/listings/{id}` | Partial update |
| GET | `/api/listings/search?tag=camera` | Complete-tag search |
| GET | `/api/listings/by-owner/{ownerId}` | Equipment under an existing desk |

Reads and updates return 200. A list/search with no matches returns `[]`. Invalid input returns 400; missing records and owners return 404; conflicting contact emails return 409. An existing desk with no equipment returns `[]`, while an unknown desk returns 404.

## Example walkthrough

```sh
curl -i -X POST http://localhost:8080/api/profiles \
  -H 'Content-Type: application/json' \
  -d '{"name":"Media Lab Lending Desk","email":"media-desk@example.test","summary":"Camera and audio equipment","tags":["media"]}'
```

Copy the returned generated ID into `ownerId` below; on a fresh database it is usually 1.

```sh
curl -i -X POST http://localhost:8080/api/listings \
  -H 'Content-Type: application/json' \
  -d '{"name":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag","tags":["camera"],"ownerId":1}'
curl 'http://localhost:8080/api/profiles/search?tag=mEdIa'
curl 'http://localhost:8080/api/listings/search?tag=cAmErA'
curl http://localhost:8080/api/listings/by-owner/1
curl -X PATCH http://localhost:8080/api/listings/1 \
  -H 'Content-Type: application/json' -d '{"description":"Camera kit, battery, bag and charger"}'
curl http://localhost:8080/api/listings/1
```

The PATCH preserves the item's name, tags, ID and owner. A full PUT example:

```sh
curl -X PUT http://localhost:8080/api/listings/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Camera CAM-014","description":"Updated complete kit","tags":["camera","media"],"ownerId":1}'
```

## Verification and API demo

```sh
./mvnw verify
python3 scripts/verify-persistence.py
```

The first command passes **9 integration tests** against a separate in-memory database, covering both modules' create/list/get/replace/patch, DTO-only responses, generated IDs, exact mixed-case tag matching, no results, invalid data, missing records/owners, owner reassignment, case-insensitive duplicate emails on create/PUT/PATCH, rollback, Location headers, and null/omitted PATCH fields.

The second command launches the packaged application, creates both sample records over HTTP, checks tag/owner lookups, stops the JVM, starts a new JVM against the same temporary H2 file database, and verifies both records and their relationship survived. It leaves the normal application database untouched. Actual persistence evidence is in [docs/verification-results.json](docs/verification-results.json).

Import [docs/lab02.postman_collection.json](docs/lab02.postman_collection.json) into Postman and run it in order against a fresh database. It saves generated IDs automatically and includes positive and error cases. It deliberately uses the same sample email, so rerunning the creation request against existing data returns 409. The sample-data script can be rerun safely instead.

A GitHub Actions workflow runs the integration tests and restart check on push/PR. Local verification results are recorded in [docs/VERIFICATION.md](docs/VERIFICATION.md); CI status should be checked on GitHub after pushing.

## Docker

Build the JAR first, then:

```sh
docker build -t campus-equipment-lending .
docker run --rm -p 8080:8080 -v campus-equipment-data:/app/data campus-equipment-lending
```

The named volume preserves H2 data across container restarts. Local Docker validation status is recorded in `docs/VERIFICATION.md`.

## Repository and submission

Repository: https://github.com/Ranjan-111/Campus-Equipment-Lending

Use the exact values in [docs/SUBMISSION.md](docs/SUBMISSION.md). To obtain the full commit hash to grade:

```sh
git rev-parse HEAD
git ls-remote origin refs/heads/main
```

The local hash and remote `main` hash must agree. Confirm instructor access to the repository; no instructor account was supplied for a private-repository invitation. Submit the repository URL and full hash through the linked form. The assignment implementation and Git push do not by themselves submit the form.
