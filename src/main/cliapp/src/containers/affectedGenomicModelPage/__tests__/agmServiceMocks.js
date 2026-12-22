/**
 * Module factories for the services the AGM pages build, for `vi.mock`. The services are stubbed directly because
 * BaseAuthService builds no client without a token, and each test file makes its own hoisted `vi.mock` call that
 * loads these inside the factory. This module imports nothing, so loading it inside a factory cannot pull in a module
 * that is itself mocked.
 */

const emptyListResponse = () => Promise.resolve({ data: { entities: [] } });

/**
 * Routes each list's reads and writes to `getRows(path, agmId)` and `replaceRows(path, agmId, rows)`, so a test can
 * stub and check any list by its path under the AGM. A list not stubbed reads and writes as empty.
 *
 * @param {Object} [functions]
 * @param {Function} [functions.getRows]
 * @param {Function} [functions.replaceRows]
 */
export const mockAgmSubResourceService = ({ getRows, replaceRows } = {}) => ({
	AgmSubResourceService: class {
		getList = (agmId, path) => (getRows ?? emptyListResponse)(path, agmId);
		replaceList = (agmId, path, rows) => (replaceRows ?? emptyListResponse)(path, agmId, rows);
	},
});
