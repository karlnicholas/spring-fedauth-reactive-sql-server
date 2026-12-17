package com.example.spring_fedauth_reactive_sql_server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Live Azure SQL FedAuth integration test. Runs when {@code AZURE_CLIENT_SECRET}
 * (along with {@code AZURE_SQL_HOST}, {@code AZURE_SQL_DATABASE}, and
 * {@code AZURE_CLIENT_ID}) is set in the environment.
 */
@EnabledIfEnvironmentVariable(named = "AZURE_CLIENT_SECRET", matches = ".+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class SpringFedauthReactiveSqlServerApplicationTests {

	@Autowired
	private WebTestClient client;

	@Test
	void createsReadsUpdatesAndDeletesARow() {
		DemoReactiveRow created = client.post()
			.uri("/demoreactive")
			.bodyValue(new DemoReactiveRow(null, "fedauth-hello"))
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().valueMatches("Location", ".*/demoreactive/\\d+")
			.expectBody(DemoReactiveRow.class)
			.returnResult()
			.getResponseBody();

		try {
			client.get()
				.uri("/demoreactive/{id}", created.id())
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.id").isEqualTo(created.id())
				.jsonPath("$.note").isEqualTo("fedauth-hello");

			client.put()
				.uri("/demoreactive/{id}", created.id())
				.bodyValue(new DemoReactiveRow(null, "fedauth-updated"))
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.note").isEqualTo("fedauth-updated");

			client.delete()
				.uri("/demoreactive/{id}", created.id())
				.exchange()
				.expectStatus().isNoContent();

			client.get()
				.uri("/demoreactive/{id}", created.id())
				.exchange()
				.expectStatus().isNotFound();
		}
		catch (AssertionError | RuntimeException failure) {
			client.delete().uri("/demoreactive/{id}", created.id()).exchange();
			throw failure;
		}
	}

	@Test
	void exposesActuatorHealthAndDiagnostics() {
		client.get()
			.uri("/actuator/health")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.status").isEqualTo("UP");

		client.get()
			.uri("/diagnostics/db")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.authMode").isEqualTo("ActiveDirectoryServicePrincipal")
			.jsonPath("$.principal").isNotEmpty()
			.jsonPath("$.databaseName").isNotEmpty()
			.jsonPath("$.spid").isNumber()
			.jsonPath("$.clientIdConfigured").isEqualTo(true)
			.jsonPath("$.clientSecretConfigured").isEqualTo(true);

		client.get()
			.uri("/diagnostics/pool")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.pooled").isEqualTo(true)
			.jsonPath("$.maxAllocatedSize").isEqualTo(4);

		client.get()
			.uri("/diagnostics/performance")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.enabled").isEqualTo(true)
			.jsonPath("$.activities.TOKEN_ACQUISITION.count").isNumber()
			.jsonPath("$.activities.STATEMENT_EXECUTE.count").isNumber();

		client.get()
			.uri("/actuator/metrics/r2dbc.mssql.statement.execute")
			.exchange()
			.expectStatus().isOk();
	}

}
