import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const mockFetchAuthSession = vi.fn();
const mockHubDispatch = vi.fn();
const mockGetConfig = vi.fn(() => ({ Auth: { Cognito: { userPoolId: 'us-east-1_test' } } }));

vi.mock('aws-amplify', () => ({
	Amplify: {
		getConfig: (...args) => mockGetConfig(...args),
	},
}));

vi.mock('aws-amplify/auth', () => ({
	fetchAuthSession: (...args) => mockFetchAuthSession(...args),
}));

vi.mock('aws-amplify/utils', () => ({
	Hub: {
		dispatch: (...args) => mockHubDispatch(...args),
	},
}));

import { BaseAuthService } from '../BaseAuthService';

function makeJwt(sub, tag = 't1') {
	const header = btoa(JSON.stringify({ alg: 'RS256' })).replace(/=+$/, '');
	const payload = btoa(JSON.stringify({ sub, tag })).replace(/=+$/, '');
	return `${header}.${payload}.sig`;
}

function makeAmplifyToken(jwt, sub) {
	return {
		toString: () => jwt,
		payload: { sub },
	};
}

describe('BaseAuthService silent Cognito token refresh', () => {
	const originalFetch = global.fetch;

	beforeEach(() => {
		localStorage.clear();
		mockFetchAuthSession.mockReset();
		mockHubDispatch.mockReset();
		mockGetConfig.mockReset().mockReturnValue({ Auth: { Cognito: { userPoolId: 'us-east-1_test' } } });
		global.fetch = vi.fn();
	});

	afterEach(() => {
		global.fetch = originalFetch;
	});

	it('attaches fresh Authorization and SiteIdentity headers and retries a 401 once', async () => {
		const oldAccess = makeJwt('user-a', 'old-acc');
		const oldId = makeJwt('user-a', 'old-id');
		const newAccess = makeJwt('user-a', 'new-acc');
		const newId = makeJwt('user-a', 'new-id');

		mockFetchAuthSession
			.mockResolvedValueOnce({
				tokens: {
					accessToken: makeAmplifyToken(oldAccess, 'user-a'),
					idToken: makeAmplifyToken(oldId, 'user-a'),
				},
			})
			.mockResolvedValueOnce({
				tokens: {
					accessToken: makeAmplifyToken(newAccess, 'user-a'),
					idToken: makeAmplifyToken(newId, 'user-a'),
				},
			});

		global.fetch
			.mockResolvedValueOnce(new Response(JSON.stringify({ detail: 'expired' }), { status: 401 }))
			.mockResolvedValueOnce(new Response(JSON.stringify({ saved: true }), { status: 200 }));

		const service = new BaseAuthService();
		const res = await service.api.put('/gene/1', { symbol: 'dpp' });

		expect(res.data).toEqual({ saved: true });
		expect(mockFetchAuthSession).toHaveBeenCalledTimes(2);
		expect(mockFetchAuthSession).toHaveBeenNthCalledWith(1, undefined);
		expect(mockFetchAuthSession).toHaveBeenNthCalledWith(2, { forceRefresh: true });
		expect(global.fetch).toHaveBeenCalledTimes(2);
		expect(global.fetch.mock.calls[0][1].headers.Authorization).toBe(`Bearer ${oldAccess}`);
		expect(global.fetch.mock.calls[0][1].headers.SiteIdentity).toBe(oldId);
		expect(global.fetch.mock.calls[1][1].headers.Authorization).toBe(`Bearer ${newAccess}`);
		expect(global.fetch.mock.calls[1][1].headers.SiteIdentity).toBe(newId);
		expect(global.fetch.mock.calls[1][1].body).toBe(JSON.stringify({ symbol: 'dpp' }));
	});

	it('reuses refreshed tokens on staggered 401s without forcing a second refresh', async () => {
		const oldAccess = makeJwt('user-a', 'old-acc');
		const oldId = makeJwt('user-a', 'old-id');
		const newAccess = makeJwt('user-a', 'new-acc');
		const newId = makeJwt('user-a', 'new-id');

		mockFetchAuthSession.mockImplementation(async (opts) => {
			if (opts?.forceRefresh) {
				return {
					tokens: {
						accessToken: makeAmplifyToken(newAccess, 'user-a'),
						idToken: makeAmplifyToken(newId, 'user-a'),
					},
				};
			}
			return {
				tokens: {
					accessToken: makeAmplifyToken(oldAccess, 'user-a'),
					idToken: makeAmplifyToken(oldId, 'user-a'),
				},
			};
		});

		let resolveSecond401;
		const secondInitialResponse = new Promise((resolve) => {
			resolveSecond401 = resolve;
		});

		let callIdx = 0;
		global.fetch.mockImplementation(async (_url, cfg) => {
			callIdx += 1;
			if (callIdx === 1) {
				return new Response('', { status: 401 });
			}
			if (callIdx === 2) {
				return secondInitialResponse;
			}
			expect(cfg.headers.Authorization).toBe(`Bearer ${newAccess}`);
			return new Response(JSON.stringify({ ok: true }), { status: 200 });
		});

		const service = new BaseAuthService();
		const req1 = service.api.get('/one');
		const req2 = service.api.get('/two');

		await req1;
		resolveSecond401(new Response('', { status: 401 }));
		await req2;

		const forcedCalls = mockFetchAuthSession.mock.calls.filter(([arg]) => arg?.forceRefresh === true);
		expect(forcedCalls).toHaveLength(1);
	});

	it('refuses to replay a 401 write if another tab switched curator accounts', async () => {
		const userAAccess = makeJwt('user-a', 'a-acc');
		const userAId = makeJwt('user-a', 'a-id');
		const userBAccess = makeJwt('user-b', 'b-acc');
		const userBId = makeJwt('user-b', 'b-id');

		mockFetchAuthSession
			.mockResolvedValueOnce({
				tokens: {
					accessToken: makeAmplifyToken(userAAccess, 'user-a'),
					idToken: makeAmplifyToken(userAId, 'user-a'),
				},
			})
			.mockResolvedValueOnce({
				tokens: {
					accessToken: makeAmplifyToken(userBAccess, 'user-b'),
					idToken: makeAmplifyToken(userBId, 'user-b'),
				},
			});

		global.fetch.mockResolvedValueOnce(new Response(JSON.stringify({ detail: 'unauthorized' }), { status: 401 }));

		const service = new BaseAuthService();
		await expect(service.api.put('/gene/1', { symbol: 'wg' })).rejects.toThrow('status 401');
		expect(global.fetch).toHaveBeenCalledTimes(1);
	});

	it('clears cached storage and dispatches signedOut when Amplify confirms no active session', async () => {
		const staleAccess = makeJwt('user-a', 'stale-acc');
		const staleId = makeJwt('user-a', 'stale-id');
		localStorage.setItem(
			'cognito-token-storage',
			JSON.stringify({
				accessToken: { accessToken: staleAccess, tokenType: 'Bearer', payload: { sub: 'user-a' } },
				idToken: { idToken: staleId, payload: { sub: 'user-a' } },
			})
		);

		mockFetchAuthSession.mockResolvedValueOnce({ tokens: undefined });
		global.fetch.mockResolvedValueOnce(new Response('', { status: 401 }));

		const service = new BaseAuthService();
		await expect(service.api.get('/gene/1')).rejects.toThrow('status 401');

		expect(localStorage.getItem('cognito-token-storage')).toBeNull();
		expect(mockHubDispatch).toHaveBeenCalledWith('auth', { event: 'signedOut' });
		expect(global.fetch.mock.calls[0][1].headers.Authorization).toBeUndefined();
	});

	it('refuses to replay an unauthenticated 401 and clears storage on terminal Cognito errors like UserNotFoundException', async () => {
		const userBAccess = makeJwt('user-b', 'b-acc');
		const userBId = makeJwt('user-b', 'b-id');

		// 1. Anonymous initial PUT must NOT replay as user B if user B signs in before 401 resolves
		mockFetchAuthSession.mockResolvedValueOnce({ tokens: undefined }).mockResolvedValueOnce({
			tokens: {
				accessToken: makeAmplifyToken(userBAccess, 'user-b'),
				idToken: makeAmplifyToken(userBId, 'user-b'),
			},
		});
		global.fetch.mockResolvedValueOnce(new Response('', { status: 401 }));

		const service = new BaseAuthService();
		await expect(service.api.put('/gene/2', { symbol: 'notch' })).rejects.toThrow('status 401');
		expect(global.fetch).toHaveBeenCalledTimes(1);
		expect(mockFetchAuthSession).toHaveBeenCalledTimes(1);

		// 2. Terminal Cognito error clears cached storage and dispatches signedOut
		mockFetchAuthSession.mockReset();
		localStorage.setItem(
			'cognito-token-storage',
			JSON.stringify({
				accessToken: { accessToken: userBAccess, tokenType: 'Bearer', payload: { sub: 'user-b' } },
				idToken: { idToken: userBId, payload: { sub: 'user-b' } },
			})
		);
		mockHubDispatch.mockReset();
		mockFetchAuthSession.mockRejectedValueOnce(
			Object.assign(new Error('User does not exist.'), { name: 'UserNotFoundException' })
		);
		global.fetch.mockResolvedValueOnce(new Response('', { status: 401 }));

		await expect(service.api.get('/gene/2')).rejects.toThrow('status 401');
		expect(localStorage.getItem('cognito-token-storage')).toBeNull();
		expect(mockHubDispatch).toHaveBeenCalledWith('auth', { event: 'signedOut' });
		expect(global.fetch.mock.calls[1][1].headers.Authorization).toBeUndefined();
	});

	it('preserves localStorage and skips Amplify calls when Amplify Auth is not configured', async () => {
		mockGetConfig.mockReturnValue({});
		const stored = JSON.stringify({ accessToken: { payload: { 'cognito:groups': ['SGDStaff'] } } });
		localStorage.setItem('cognito-token-storage', stored);
		global.fetch.mockResolvedValueOnce(new Response(JSON.stringify({ ok: true }), { status: 200 }));

		const service = new BaseAuthService();
		await service.api.get('/gene/3');

		expect(mockFetchAuthSession).not.toHaveBeenCalled();
		expect(mockHubDispatch).not.toHaveBeenCalled();
		expect(localStorage.getItem('cognito-token-storage')).toBe(stored);
	});
});
