package com.example.spring_fedauth_reactive_sql_server;

import java.time.Duration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

/**
 * Creates {@code dbo.demoreactive} on startup over R2DBC when it does not already exist.
 *
 * <p>This replaces Flyway + JDBC so the application has no JDBC or MSAL dependency.
 */
@Component
@ConditionalOnProperty(name = "app.schema.init", havingValue = "true", matchIfMissing = true)
public class SchemaInitializer implements ApplicationRunner {

	private static final Duration INIT_TIMEOUT = Duration.ofSeconds(90);

	private final DatabaseClient databaseClient;

	public SchemaInitializer(DatabaseClient databaseClient) {
		this.databaseClient = databaseClient;
	}

	@Override
	public void run(ApplicationArguments args) {
		databaseClient.sql("""
				IF OBJECT_ID(N'dbo.demoreactive', N'U') IS NULL
				BEGIN
				    CREATE TABLE dbo.demoreactive (
				        id INT IDENTITY(1, 1) NOT NULL CONSTRAINT pk_demoreactive PRIMARY KEY,
				        note VARCHAR(255) NOT NULL
				    );
				END
				""")
			.fetch()
			.rowsUpdated()
			.block(INIT_TIMEOUT);
	}

}
