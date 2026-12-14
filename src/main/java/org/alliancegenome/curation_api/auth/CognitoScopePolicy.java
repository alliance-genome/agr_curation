package org.alliancegenome.curation_api.auth;

import java.util.Arrays;
import java.util.Set;

import org.eclipse.microprofile.jwt.JsonWebToken;

import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.vertx.http.runtime.security.HttpSecurityPolicy;
import io.smallrye.mutiny.Uni;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CognitoScopePolicy implements HttpSecurityPolicy {

	static final String SEARCH_READ = "curation-api/search.read";
	static final String ADMIN = "curation-api/admin";

	private static final Set<String> SEARCH_PATHS = Set.of(
		"/api/doterm/search", "/api/goterm/search", "/api/mmoterm/search", "/api/ecoterm/search",
		"/api/chebiterm/search", "/api/zfaterm/search", "/api/zfsterm/search", "/api/emapaterm/search",
		"/api/mmusdvterm/search", "/api/wbbtterm/search", "/api/wblsterm/search", "/api/daoterm/search",
		"/api/fbdvterm/search", "/api/mpterm/search", "/api/wbphenotypeterm/search", "/api/zecoterm/search",
		"/api/xcoterm/search", "/api/anatomicalterm/search", "/api/experimentalconditionontologyterm/search",
		"/api/chemicalterm/search", "/api/phenotypeterm/search", "/api/ncbitaxonterm/search",
		"/api/gene/search", "/api/allele/search", "/api/agm/search"
	);

	// An unnamed HTTP policy also covers GraphQL and other routes outside the REST filter.
	@Override
	public Uni<CheckResult> checkPermission(RoutingContext context, Uni<SecurityIdentity> identity, AuthorizationRequestContext requestContext) {
		return identity.map(user -> {
			if (user.getPrincipal() instanceof JsonWebToken token && hasScope(token, SEARCH_READ)) {
				return allowsSearch(context.request().method().name(), context.request().path()) ? CheckResult.PERMIT : CheckResult.DENY;
			}
			return CheckResult.PERMIT;
		});
	}

	static boolean hasScope(JsonWebToken token, String scope) {
		return token.getClaim("scope") instanceof String scopes && Arrays.asList(scopes.split(" ")).contains(scope);
	}

	static boolean allowsSearch(String method, String path) {
		return "POST".equals(method) && SEARCH_PATHS.contains(path);
	}
}
