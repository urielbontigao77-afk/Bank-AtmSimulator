# JavaBank ATM Simulator

Educational Bank/ATM **simulation** (fictional data only) built for a Java OOP group project.

**Stack:** Java 25, Spring Boot 3.5, Spring MVC, JDBC, SQLite, Thymeleaf, Bootstrap 5, Maven, JUnit 5.

**GitHub:** [View the project repository](https://github.com/urielbontigao77-afk/Bank-AtmSimulator).

## Run
    mvn spring-boot:run
    # open http://localhost:8080

The SQLite file `data/javabank.db` and all tables are created automatically on first start.

## Status
- [x] Stage 1: project setup + database config
- [x] Stage 2: OOP models, interfaces, custom exceptions
- [x] Stage 3: account management + repositories
- [x] Stage 4: deposit / withdraw / transfer services
- [x] Stage 5: history + reports
- [x] Stage 6: controllers + frontend
- [x] Stage 7: unit tests
- [ ] Stage 8: UML + docs

## Tests
    mvn test

* `BankAccountTest` - pure OOP/domain tests (no database).
* `BankingServiceTest` - real services and repositories over a temporary SQLite file: account creation,
  deposit, withdrawal, insufficient funds, invalid amounts, transfers, same-account transfer, unknown account,
  transaction recording, rollback (forced failure mid-transfer), persistence across a simulated restart,
  history filters, dashboard/report totals.
