package com.example.spring_fedauth_reactive_sql_server;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

/**
 * Offline WebFlux slice test for {@link DemoReactiveController}.
 */
@WebFluxTest(DemoReactiveController.class)
class DemoReactiveControllerTests {

	@Autowired
	private WebTestClient client;

	@MockitoBean
	private DemoReactiveRepository repository;

	@Test
	void createsReadsUpdatesAndDeletesThroughController() {
		when(repository.insert("hello")).thenReturn(Mono.just(new DemoReactiveRow(1, "hello")));
		when(repository.findById(1)).thenReturn(Mono.just(new DemoReactiveRow(1, "hello")));
		when(repository.findAll()).thenReturn(Flux.just(new DemoReactiveRow(1, "hello")));
		when(repository.update(1, "updated")).thenReturn(Mono.just(new DemoReactiveRow(1, "updated")));
		when(repository.deleteById(1)).thenReturn(Mono.just(true));

		client.post()
			.uri("/demoreactive")
			.bodyValue(new DemoReactiveRow(null, "hello"))
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().valueEquals("Location", "/demoreactive/1")
			.expectBody()
			.jsonPath("$.id").isEqualTo(1)
			.jsonPath("$.note").isEqualTo("hello");

		client.get()
			.uri("/demoreactive/1")
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.note").isEqualTo("hello");

		client.put()
			.uri("/demoreactive/1")
			.bodyValue(new DemoReactiveRow(null, "updated"))
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.note").isEqualTo("updated");

		client.delete()
			.uri("/demoreactive/1")
			.exchange()
			.expectStatus().isNoContent();
	}

	@Test
	void rejectsMissingNote() {
		client.post()
			.uri("/demoreactive")
			.bodyValue(new DemoReactiveRow(null, null))
			.exchange()
			.expectStatus().isBadRequest();
	}

	@Test
	void missingRowIsNotFound() {
		when(repository.findById(-1)).thenReturn(Mono.empty());
		when(repository.deleteById(-1)).thenReturn(Mono.just(false));

		client.get().uri("/demoreactive/-1").exchange().expectStatus().isNotFound();
		client.delete().uri("/demoreactive/-1").exchange().expectStatus().isNotFound();
	}

}
