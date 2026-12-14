package org.alliancegenome.curation_api.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.URI;
import java.util.Set;

import org.alliancegenome.curation_api.dao.PersonDAO;
import org.alliancegenome.curation_api.model.entities.Person;
import org.alliancegenome.curation_api.services.PersonService;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.security.identity.SecurityIdentity;
import io.smallrye.mutiny.Uni;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.UriInfo;

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class AuthenticationFilterTest {

	private final AuthenticationFilter filter = new AuthenticationFilter();
	private final JsonWebToken token = mock(JsonWebToken.class);
	private final ContainerRequestContext request = mock(ContainerRequestContext.class);

	@BeforeEach
	void setUp() {
		filter.jsonWebToken = token;
		filter.personService = mock(PersonService.class);
		filter.personDAO = mock(PersonDAO.class);
		filter.userAuthenticatedEvent = mock(Event.class);
		filter.curationAuthenticationEnabled = mock(Instance.class);
		when(filter.curationAuthenticationEnabled.get()).thenReturn(true);
		filter.info = mock(UriInfo.class);
		when(filter.info.getRequestUri()).thenReturn(URI.create("/api/gene/search?page=0&limit=15"));
		when(request.getMethod()).thenReturn("POST");
		when(token.getClaimNames()).thenReturn(Set.of("scope", "client_id", "token_use"));
		when(token.getClaim("scope")).thenReturn("curation-api/search.read");
		when(token.getClaim("client_id")).thenReturn("client");
		when(token.getClaim("token_use")).thenReturn("access");
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"doterm", "goterm", "mmoterm", "ecoterm", "chebiterm", "zfaterm", "zfsterm", "emapaterm",
		"mmusdvterm", "wbbtterm", "wblsterm", "daoterm", "fbdvterm", "mpterm", "wbphenotypeterm",
		"zecoterm", "xcoterm", "anatomicalterm", "experimentalconditionontologyterm", "chemicalterm",
		"phenotypeterm", "ncbitaxonterm", "gene", "allele", "agm"
	})
	void permitsAutocompleteWithoutPerson(String object) throws IOException {
		String path = "/api/" + object + "/search";
		assertTrue(httpPermitted("POST", path));
		when(filter.info.getRequestUri()).thenReturn(URI.create(path + "?page=0&limit=15"));
		filter.filter(request);
		verify(request, never()).abortWith(any());
		verifyNoInteractions(filter.personService, filter.personDAO, filter.userAuthenticatedEvent);
	}

	@ParameterizedTest
	@CsvSource({
		"POST,/api/bulkloadfilehistory/search", "POST,/api/curationreport/search", "POST,/api/gene-disease-annotation/search",
		"POST,/api/reference/search", "POST,/api/literature-reference/document/search", "POST,/api/gene/find",
		"GET,/api/reference/sync", "GET,/api/reference/sync/1", "GET,/api/gene/GENE:1", "GET,/api/gene/search",
		"POST,/api/gene", "PUT,/api/gene", "PATCH,/api/gene", "DELETE,/api/gene/1", "PUT,/api/gene/search",
		"POST,/api/gene/search/extra", "POST,/api/gene%2Fsearch", "POST,/api/gene/search;foo=bar",
		"POST,/graphql", "GET,/graphql/schema.graphql", "GET,/index_processing_events", "GET,/api/metrics.json"
	})
	void deniesOtherOperationsEvenWithAdditionalScopes(String method, String path) throws IOException {
		when(token.getClaim("scope")).thenReturn("other  curation-api/search.read curation-api/admin");
		assertFalse(httpPermitted(method, path));
		if (path.startsWith("/api/")) {
			when(request.getMethod()).thenReturn(method);
			when(filter.info.getRequestUri()).thenReturn(URI.create(path));
			filter.filter(request);
			verify(request).abortWith(argThat(response -> response.getStatus() == 403));
			verifyNoInteractions(filter.personService, filter.personDAO, filter.userAuthenticatedEvent);
		}
	}

	@ParameterizedTest
	@CsvSource({"token_use,id", "token_use,", "client_id,", "client_id,' '", "username,curator"})
	void rejectsSearchTokenWithoutMachineAccessClaims(String claim, String value) throws IOException {
		when(token.getClaim(claim)).thenReturn(value);
		assertUnauthorized();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", "curation-api/search.reader", "curation-api/administrator", "other"})
	void rejectsMissingOrUnrelatedScopes(String scope) throws IOException {
		when(token.getClaim("scope")).thenReturn(scope);
		assertUnauthorized();
	}

	@Test
	void rejectsMissingCredentials() throws IOException {
		when(token.getClaimNames()).thenReturn(null);
		assertUnauthorized();
	}

	@ParameterizedTest
	@ValueSource(strings = {"curation-api/admin", "other curation-api/admin"})
	void adminStillAuthenticatesAsPerson(String scope) throws IOException {
		when(token.getClaim("scope")).thenReturn(scope);
		Person admin = new Person();
		when(filter.personService.findPersonByAuthenticationId("client")).thenReturn(admin);
		assertTrue(httpPermitted("POST", "/graphql"));
		filter.filter(request);
		verify(filter.userAuthenticatedEvent).fire(admin);
	}

	@Test
	void unresolvedCuratorCannotFallBackToAdmin() throws IOException {
		when(token.getClaim("scope")).thenReturn("openid curation-api/admin");
		when(token.getClaim("username")).thenReturn("unknown");
		filter.filter(request);
		verify(request).abortWith(argThat(response -> response.getStatus() == 401));
		verify(filter.personService, never()).findPersonByAuthenticationId("client");
		verifyNoInteractions(filter.personDAO, filter.userAuthenticatedEvent);
	}

	@Test
	void curatorStillAuthenticatesByUsername() throws IOException {
		when(token.getClaim("scope")).thenReturn("openid profile");
		when(token.getClaim("username")).thenReturn("curator");
		Person curator = new Person();
		when(filter.personService.findPersonByAuthenticationId("curator")).thenReturn(curator);
		assertTrue(httpPermitted("PUT", "/api/gene"));
		filter.filter(request);
		verify(filter.userAuthenticatedEvent).fire(curator);
	}

	@Test
	void apiTokenStillAuthenticatesAsPerson() throws IOException {
		when(token.getClaimNames()).thenReturn(null);
		when(request.getHeaderString("Authorization")).thenReturn("APIToken example");
		Person curator = new Person();
		when(filter.personService.findPersonByApiToken("example")).thenReturn(curator);
		filter.filter(request);
		verify(filter.userAuthenticatedEvent).fire(curator);
	}

	private boolean httpPermitted(String method, String path) {
		RoutingContext context = mock(RoutingContext.class);
		HttpServerRequest http = mock(HttpServerRequest.class);
		when(context.request()).thenReturn(http);
		when(http.method()).thenReturn(HttpMethod.valueOf(method));
		when(http.path()).thenReturn(path);
		SecurityIdentity identity = mock(SecurityIdentity.class);
		when(identity.getPrincipal()).thenReturn(token);
		return new CognitoScopePolicy().checkPermission(context, Uni.createFrom().item(identity), null).await().indefinitely().isPermitted();
	}

	private void assertUnauthorized() throws IOException {
		filter.filter(request);
		verify(request).abortWith(argThat(response -> response.getStatus() == 401));
		verifyNoInteractions(filter.personService, filter.personDAO, filter.userAuthenticatedEvent);
	}
}
