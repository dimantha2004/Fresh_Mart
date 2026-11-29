# FreshMart Grocery Delivery System

JavaFX desktop application for the CI6115 *Programming III* coursework (Kingston University, 2026/27).
Customers register, browse and search products, place delivery orders, view their order history,
cancel eligible orders and receive invoices. Administrators manage products, stock, customers and orders.

## Requirements

* JDK 21
* Maven 3.9+ (IntelliJ IDEA's bundled Maven is fine)
* MySQL 8.0 server running locally

## Database setup

1. Copy `db.properties.example` to `db.properties` and enter your MySQL password. Git ignores `db.properties`.
2. Run the application. It creates the `freshmart` database and its tables (`src/main/resources/db/schema.sql`).
3. For a new database only: close the application, run `src/main/resources/db/create-admin.sql` in MySQL once,
   then add products as the administrator. Customers register from the login screen.

Product pictures are saved in the `product-images/` folder. Their paths are stored in `products.image_path`.
To reset, drop the `freshmart` database and delete `product-images/`.

Run one copy of the application at a time. Each save rewrites the tables, so edits made in MySQL while the
application is open can be overwritten.

## Running

**IntelliJ IDEA:** open this folder, then run `src/main/java/com/freshmart/Launcher.java`.
Use `Launcher`, not `FreshMartApp`.

**Command line:**
```
mvn javafx:run
```

## First sign-in

After `create-admin.sql`: administrator `admin` / `Admin@123`.

## Design patterns

| Pattern | Where |
|---|---|
| Builder | `model/OrderBuilder` |
| Observer | `notification/` |
| Strategy | `pricing/` |
| State | `model/state/` |
| Decorator | `billing/` |

## Tests

```
mvn test
```
107 JUnit tests. The four in `MySqlStorageTest` use the database `freshmart_test`, which they **drop and recreate**.
They are skipped if MySQL cannot be reached. Test cases and results: `docs/TEST_CASES.md` (in the submission ZIP).

`ScreenshotTour` (under `src/test`) drives the real application and, when run, saves 46 screenshots to `docs/screenshots/`.
It drops and uses the database `freshmart_tour`, never `freshmart`. `CodeShots` renders the code images used in
the report. `docs/report/figures/make_flowchart.py` draws the flowchart (needs Python with Pillow).

## UML class diagrams

`docs/uml/*.template.puml` contain the diagrams with an `SID_` placeholder in front of every class name.
To render them with your student ID (uses the PlantUML jar from the local Maven repository):
```
powershell -ExecutionPolicy Bypass -File docs\uml\render.ps1 -StudentId K1234567
```

## Documentation

The `docs/` folder is in the submission ZIP, not in the Git repository.

* `docs/TEST_CASES.md` - test cases and results
* `docs/AI_USE_RECORD.md` - record of AI assistance
* `docs/uml/` - class diagrams (`powershell -ExecutionPolicy Bypass -File docs\uml\render.ps1 -StudentId 00358842`)

## Project layout

```
src/main/java/com/freshmart/   model, pricing, billing, notification, service, repository, algorithm, exception, util, ui
src/main/resources/            db/schema.sql, fxml/, css/, images/products/
src/test/java/com/freshmart/   JUnit tests, ScreenshotTour, CodeShots
docs/                          test cases, UML, AI-use record, flowchart script (the report is submitted separately)
```
