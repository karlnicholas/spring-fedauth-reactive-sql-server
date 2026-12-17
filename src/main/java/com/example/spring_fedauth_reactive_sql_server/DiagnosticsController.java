package com.example.spring_fedauth_reactive_sql_server;

import java.util.LinkedHashMap;
import java.util.Map;

import io.r2dbc.pool.ConnectionPool;
import io.r2dbc.pool.PoolMetrics;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.Wrapped;
import org.springframework.core.env.Environment;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Runtime probes for verifying Entra service principal login, active SQL session SPID,
 * and R2DBC connection pool state. Never returns secrets or tokens.
 */
@RestController
@RequestMapping("/diagnostics")
public class DiagnosticsController {

	private final DatabaseClient databaseClient;
	private final ConnectionFactory connectionFactory;
	private final Environment environment;
	private final R2dbcPerformanceMonitor performanceMonitor;

	public DiagnosticsController(
			DatabaseClient databaseClient,
			ConnectionFactory connectionFactory,
			Environment environment,
			R2dbcPerformanceMonitor performanceMonitor) {
		this.databaseClient = databaseClient;
		this.connectionFactory = connectionFactory;
		this.environment = environment;
		this.performanceMonitor = performanceMonitor;
	}

	@GetMapping("/db")
	public Mono<Map<String, Object>> db() {
		return databaseClient.sql("""
				SELECT SUSER_SNAME() AS principal,
				       DB_NAME() AS databaseName,
				       CAST(@@SPID AS INT) AS spid,
				       @@VERSION AS serverVersion
				""")
			.map(row -> {
				Map<String, Object> body = new LinkedHashMap<>();
				body.put("authMode", "ActiveDirectoryServicePrincipal");
				body.put("principal", row.get("principal", String.class));
				body.put("databaseName", row.get("databaseName", String.class));
				body.put("spid", row.get("spid", Integer.class));
				body.put("serverVersion", firstLine(row.get("serverVersion", String.class)));
				body.put("clientIdConfigured", hasText(environment.getProperty("AZURE_CLIENT_ID")));
				body.put("clientSecretConfigured", hasText(environment.getProperty("AZURE_CLIENT_SECRET")));
				return body;
			})
			.one();
	}

	@GetMapping("/pool")
	public Mono<Map<String, Object>> pool() {
		ConnectionPool pool = unwrapPool(connectionFactory);
		Map<String, Object> body = new LinkedHashMap<>();
		if (pool == null) {
			body.put("pooled", false);
			return Mono.just(body);
		}
		body.put("pooled", true);
		pool.getMetrics().ifPresent(metrics -> addMetrics(body, metrics));
		return Mono.just(body);
	}

	@GetMapping("/performance")
	public Mono<Map<String, Object>> performance() {
		return Mono.just(performanceMonitor.snapshot());
	}

	private static void addMetrics(Map<String, Object> body, PoolMetrics metrics) {
		body.put("allocatedSize", metrics.allocatedSize());
		body.put("acquiredSize", metrics.acquiredSize());
		body.put("idleSize", metrics.idleSize());
		body.put("pendingAcquireSize", metrics.pendingAcquireSize());
		body.put("maxAllocatedSize", metrics.getMaxAllocatedSize());
		body.put("maxPendingAcquireSize", metrics.getMaxPendingAcquireSize());
	}

	private static ConnectionPool unwrapPool(ConnectionFactory factory) {
		Object current = factory;
		while (current != null) {
			if (current instanceof ConnectionPool pool) {
				return pool;
			}
			if (current instanceof Wrapped<?> wrapped) {
				current = wrapped.unwrap();
			}
			else {
				return null;
			}
		}
		return null;
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	private static String firstLine(String text) {
		if (text == null) {
			return "";
		}
		int newline = text.indexOf('\n');
		return (newline >= 0 ? text.substring(0, newline) : text).trim();
	}

}
