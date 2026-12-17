package com.example.spring_fedauth_reactive_sql_server;

import org.mssqllib.r2dbc.mssql.TdsLibOptions;
import org.springframework.boot.r2dbc.autoconfigure.ConnectionFactoryOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Wires Entra service principal credentials into the mssqllib R2DBC driver.
 *
 * <p>The driver does not read {@code AZURE_CLIENT_ID} or {@code AZURE_CLIENT_SECRET} itself.
 * The authority and scope come from the server {@code FEDAUTHINFO} token, so no tenant id
 * connection option is needed.
 */
@Configuration
public class FedAuthR2dbcConfiguration {

	@Bean
	ConnectionFactoryOptionsBuilderCustomizer fedAuthOptions(
			Environment environment,
			R2dbcPerformanceMonitor performanceMonitor) {
		String clientId = required(environment, "AZURE_CLIENT_ID");
		String clientSecret = required(environment, "AZURE_CLIENT_SECRET");
		return builder -> {
			builder.option(TdsLibOptions.AUTHENTICATION, "ActiveDirectoryServicePrincipal");
			builder.option(TdsLibOptions.ENTRA_CLIENT_ID, clientId);
			builder.option(TdsLibOptions.ENTRA_CLIENT_SECRET, clientSecret);
			builder.option(TdsLibOptions.PERFORMANCE_LOG_CALLBACK, performanceMonitor);
		};
	}

	private static String required(Environment environment, String name) {
		String value = environment.getProperty(name);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException(
				name + " is required for ActiveDirectoryServicePrincipal authentication.");
		}
		return value.trim();
	}

}
