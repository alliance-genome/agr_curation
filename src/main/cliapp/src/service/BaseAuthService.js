import { Amplify } from 'aws-amplify';
import { fetchAuthSession } from 'aws-amplify/auth';
import { Hub } from 'aws-amplify/utils';
import { createApiClient } from './ApiClient';

const TOKEN_STORAGE_KEY = 'cognito-token-storage';

let inflightSessionPromise = null;
let inflightForceRefreshPromise = null;

function isAmplifyAuthConfigured() {
	try {
		return Boolean(Amplify.getConfig()?.Auth?.Cognito);
	} catch {
		return false;
	}
}

function extractBearerToken(authorizationHeader) {
	if (typeof authorizationHeader !== 'string') {
		return null;
	}
	const parts = authorizationHeader.trim().split(/\s+/);
	return parts.length === 2 && parts[0].toLowerCase() === 'bearer' ? parts[1] : null;
}

function decodeJwtSub(jwtToken) {
	if (typeof jwtToken !== 'string') {
		return null;
	}
	const parts = jwtToken.split('.');
	if (parts.length < 2) {
		return null;
	}
	try {
		const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
		const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=');
		const payload = JSON.parse(atob(padded));
		return typeof payload?.sub === 'string' && payload.sub ? payload.sub : null;
	} catch {
		return null;
	}
}

export function isConfirmedSessionInvalidError(error) {
	const name = String(error?.name || '');
	const message = String(error?.message || '').toLowerCase();
	return (
		name === 'NotAuthorizedException' ||
		name === 'UserUnAuthenticatedException' ||
		name === 'TokenRevokedException' ||
		name === 'RefreshTokenReuseException' ||
		name === 'UserNotFoundException' ||
		name === 'PasswordResetRequiredException' ||
		name === 'UserNotConfirmedException' ||
		message.includes('invalid_grant') ||
		message.includes('refresh token has expired') ||
		message.includes('refresh token has been revoked')
	);
}

function clearExpiredSession() {
	try {
		localStorage.removeItem(TOKEN_STORAGE_KEY);
	} catch (e) {
		console.warn(e);
	}
	try {
		Hub.dispatch('auth', { event: 'signedOut' });
	} catch (e) {
		console.warn(e);
	}
}

function readStoredTokens() {
	try {
		const stored = JSON.parse(localStorage.getItem(TOKEN_STORAGE_KEY));
		if (stored?.accessToken?.accessToken && stored?.idToken?.idToken) {
			const accessToken = stored.accessToken.accessToken;
			const idToken = stored.idToken.idToken;
			const sub =
				stored.accessToken.payload?.sub ||
				stored.idToken.payload?.sub ||
				decodeJwtSub(accessToken) ||
				decodeJwtSub(idToken);
			return {
				accessToken,
				idToken,
				sub,
				headers: {
					Authorization: `${stored.accessToken.tokenType || 'Bearer'} ${accessToken}`,
					SiteIdentity: `${idToken}`,
				},
			};
		}
	} catch (e) {
		console.warn(e);
	}
	return null;
}

function readStoredHeaders() {
	return readStoredTokens()?.headers || {};
}

function syncStoredTokens(accessToken, idToken) {
	try {
		const next = {
			accessToken: {
				accessToken: accessToken.toString(),
				tokenType: 'Bearer',
				payload: accessToken.payload,
			},
			idToken: idToken
				? {
						idToken: idToken.toString(),
						payload: idToken.payload,
					}
				: null,
		};
		localStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(next));
	} catch (e) {
		console.warn(e);
	}
}

function filterHeadersForSubject(result, expectedSub) {
	if (!result || !result.headers || Object.keys(result.headers).length === 0) {
		return {};
	}
	if (!expectedSub || !result.sub || result.sub !== expectedSub) {
		return {};
	}
	return result.headers;
}

async function resolveFreshAuthHeaders({ forceRefresh = false, failedAccessToken = null, expectedSub = null } = {}) {
	if (forceRefresh && !expectedSub) {
		return {};
	}

	if (inflightForceRefreshPromise) {
		const shared = await inflightForceRefreshPromise;
		if (forceRefresh) {
			return filterHeadersForSubject(shared, expectedSub);
		}
		return shared?.headers || readStoredHeaders();
	}

	if (forceRefresh) {
		// If a concurrent request already refreshed this user's token before our 401 arrived,
		// reuse the newly stored token pair instead of forcing another Cognito refresh.
		const stored = readStoredTokens();
		if (
			stored &&
			failedAccessToken &&
			stored.accessToken !== failedAccessToken &&
			stored.sub &&
			stored.sub === expectedSub
		) {
			return stored.headers;
		}
	} else if (inflightSessionPromise) {
		const shared = await inflightSessionPromise;
		return shared?.headers || {};
	}

	const task = (async () => {
		if (!isAmplifyAuthConfigured()) {
			if (forceRefresh) {
				return { headers: {}, sub: null, accessToken: null, idToken: null };
			}
			const fallback = readStoredTokens();
			return fallback || { headers: {}, sub: null, accessToken: null, idToken: null };
		}
		try {
			const session = await fetchAuthSession(forceRefresh ? { forceRefresh: true } : undefined);
			const accessToken = session?.tokens?.accessToken;
			const idToken = session?.tokens?.idToken;
			if (accessToken && idToken) {
				syncStoredTokens(accessToken, idToken);
				const accessStr = accessToken.toString();
				const idStr = idToken.toString();
				const sub = accessToken.payload?.sub || idToken.payload?.sub || decodeJwtSub(accessStr) || decodeJwtSub(idStr);
				return {
					accessToken: accessStr,
					idToken: idStr,
					sub,
					headers: {
						Authorization: `Bearer ${accessStr}`,
						SiteIdentity: idStr,
					},
				};
			}
			// Amplify resolved without tokens: the session is confirmed signed out / expired.
			clearExpiredSession();
			return { headers: {}, sub: null, accessToken: null, idToken: null };
		} catch (e) {
			if (isConfirmedSessionInvalidError(e)) {
				clearExpiredSession();
				return { headers: {}, sub: null, accessToken: null, idToken: null };
			}
			if (forceRefresh) {
				console.warn('Silent token refresh failed:', e);
				return { headers: {}, sub: null, accessToken: null, idToken: null };
			}
			const fallback = readStoredTokens();
			return fallback || { headers: {}, sub: null, accessToken: null, idToken: null };
		}
	})().finally(() => {
		if (forceRefresh) {
			inflightForceRefreshPromise = null;
		} else {
			inflightSessionPromise = null;
		}
	});

	if (forceRefresh) {
		inflightForceRefreshPromise = task;
		const resolved = await task;
		return filterHeadersForSubject(resolved, expectedSub);
	}

	inflightSessionPromise = task;
	const resolved = await task;
	return resolved?.headers || {};
}

export class BaseAuthService {
	api;

	constructor() {
		this.api = createApiClient({
			baseURL: '/api',
			getHeaders: () => resolveFreshAuthHeaders({ forceRefresh: false }),
			onUnauthorized: ({ headers } = {}) => {
				const failedAccessToken = extractBearerToken(headers?.Authorization);
				const expectedSub = decodeJwtSub(failedAccessToken) || decodeJwtSub(headers?.SiteIdentity);
				return resolveFreshAuthHeaders({
					forceRefresh: true,
					failedAccessToken,
					expectedSub,
				});
			},
		});
	}
}
