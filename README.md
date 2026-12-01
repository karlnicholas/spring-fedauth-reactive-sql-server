# spring-fedauth-reactive-sql-server

A Spring Boot demonstration of a reactive REST API on Azure SQL Database using Microsoft Entra service principal authentication (FedAuth) with the [mssqllib](http://www.mssqllib.org) R2DBC driver.

[mssqllib](http://www.mssqllib.org) is a public-domain R2DBC driver for SQL Server. It speaks TDS over JDK NIO sockets and Reactor. This project depends on [`org.mssqllib.r2dbc.mssql:r2dbc-mssql:1.0.5-SNAPSHOT`](http://www.mssqllib.org). Token acquisition is built into the driver using `java.net.http.HttpClient`—there is no MSAL, Azure Identity, or JDBC dependency.

## What the demo does

The HTTP stack is WebFlux. Queries go through `DatabaseClient` from `spring-boot-starter-r2dbc` and the mssqllib driver. The API is create, read, update, and delete on `dbo.demoreactive`, plus diagnostic and Spring Boot Actuator endpoints for verifying the authenticated Entra principal, SQL Server SPID, health, and R2DBC pool state.

`SchemaInitializer` creates `dbo.demoreactive` over R2DBC on startup if it does not exist (`app.schema.init=true`), avoiding Flyway/JDBC so no `mssql-jdbc` or `msal4j` dependency is needed.

## Prerequisites

- Java 21
- An Azure SQL Database with a Microsoft Entra Administrator configured
- A Microsoft Entra application registration (service principal) with a client secret
- Firewall rule allowing your workstation or container to reach `<server>.database.windows.net:1433`

## One-time Azure SQL setup

Connect to your Azure SQL database as the **Microsoft Entra Administrator** and run `sql/setup-azure.sql` (replacing `<app-display-name>` with your Entra application display name):

```sql
CREATE USER [<app-display-name>] FROM EXTERNAL PROVIDER;
ALTER ROLE db_owner ADD MEMBER [<app-display-name>];
```

## Configure and run

Set these four environment variables (the driver reads the token authority from SQL Server's `FEDAUTHINFO` token, so `AZURE_TENANT_ID` is not required):

```text
AZURE_SQL_HOST=<your-server>.database.windows.net
AZURE_SQL_DATABASE=<your-database>
AZURE_CLIENT_ID=<application-client-id>
AZURE_CLIENT_SECRET=<client-secret>
```

Run locally:

```text
mvnw spring-boot:run
```

On Windows:

```text
mvnw.cmd spring-boot:run
```

Try the endpoints (on PowerShell, use `curl.exe`):

```text
curl http://localhost:8080/diagnostics/db

curl http://localhost:8080/diagnostics/pool

curl http://localhost:8080/actuator/health

curl -i -X POST http://localhost:8080/demoreactive -H "Content-Type: application/json" -d "{\"note\":\"hello\"}"

curl http://localhost:8080/demoreactive

curl -X PUT http://localhost:8080/demoreactive/1 -H "Content-Type: application/json" -d "{\"note\":\"updated\"}"

curl -i -X DELETE http://localhost:8080/demoreactive/1
```

## Tests

- `mvnw test` always runs the offline WebFlux controller slice test (`DemoReactiveControllerTests`).
- When `AZURE_CLIENT_SECRET` (plus `AZURE_SQL_HOST`, `AZURE_SQL_DATABASE`, and `AZURE_CLIENT_ID`) is set in the environment, `mvnw test` also runs `SpringFedauthReactiveSqlServerApplicationTests` end-to-end against Azure SQL.

## The driver in this project

`application.properties` sets the authentication mode in the URL:

```text
spring.r2dbc.url=r2dbc:mssql://${AZURE_SQL_HOST:localhost}:1433/${AZURE_SQL_DATABASE:demoreactive}?authentication=ActiveDirectoryServicePrincipal&trustServerCertificate=true
```

`FedAuthR2dbcConfiguration` supplies `TdsLibOptions.ENTRA_CLIENT_ID` and `TdsLibOptions.ENTRA_CLIENT_SECRET` via a Spring Boot `ConnectionFactoryOptionsBuilderCustomizer`.

Keep `io.r2dbc:r2dbc-mssql` off this classpath. `reactor-core` is excluded from `r2dbc-mssql` so Spring Boot's Reactor BOM wins.

More Spring Boot wiring and authentication details are on [mssqllib.org](http://www.mssqllib.org/spring.html).
