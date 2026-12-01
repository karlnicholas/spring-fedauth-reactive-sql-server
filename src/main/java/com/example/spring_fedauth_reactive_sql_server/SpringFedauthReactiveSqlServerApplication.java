package com.example.spring_fedauth_reactive_sql_server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Reactive REST demo against one Azure SQL table using Entra service principal FedAuth.
 *
 * <p>All SQL traffic uses the R2DBC driver {@code org.mssqllib.r2dbc.mssql} with built-in
 * client-credentials token acquisition (no MSAL or JDBC dependency).
 */
@SpringBootApplication
public class SpringFedauthReactiveSqlServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpringFedauthReactiveSqlServerApplication.class, args);
	}

}
