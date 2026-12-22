-- SCRUM-6823: Clean up orphaned crossreference rows, round 2.
--
-- The sources fixed in the same change: cross references dropped from an antibody's, transgenic
-- tool's or nucleic acid entity's list, or left behind when one was deleted, and direct-submission
-- HTP loads replacing an external database entity's cross references with new rows on every load.
--
-- v0.54.0.3 listed the referencing columns by hand, and that list has since fallen behind the
-- schema (transgenic tools, analyses and the nucleic acid entities all reference crossreference
-- now). So this builds the list when it runs: every column with a foreign key to crossreference,
-- plus, as a safeguard, any column named like a crossreference id even without a foreign key.
-- A row is only deleted when none of them reference it.
--
-- Affected rows: on alpha, the ticket's query found 1,331 unreferenced rows on 2026-11-05. That is an upper
-- bound, because its list of referencing tables is incomplete; some of those rows are still in use and are
-- kept. Beta and production weren't counted. The migration prints the number it deletes.
-- Run time: one DELETE on crossreference, with a NOT EXISTS check per referencing column. Not
-- timed on a full-size database.
-- Afterwards: nothing. Deleted rows were referenced by no entity, so no search index holds them.

DO $$
DECLARE
	conditions text;
	deleted bigint;
BEGIN
	SELECT string_agg(format('NOT EXISTS (SELECT 1 FROM %I x WHERE x.%I = c.id)', table_name, column_name), ' AND ' ORDER BY table_name, column_name)
	INTO conditions
	FROM (
		SELECT cl.relname::text AS table_name, a.attname::text AS column_name
		FROM pg_constraint k
		JOIN pg_class cl ON cl.oid = k.conrelid
		JOIN pg_namespace n ON n.oid = cl.relnamespace AND n.nspname = 'public'
		JOIN pg_attribute a ON a.attrelid = k.conrelid AND a.attnum = ANY (k.conkey)
		WHERE k.contype = 'f' AND k.confrelid = 'public.crossreference'::regclass
		UNION
		SELECT c.table_name::text, c.column_name::text
		FROM information_schema.columns c
		JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name AND t.table_type = 'BASE TABLE'
		WHERE c.table_schema = 'public' AND c.column_name LIKE '%crossreference%id' AND c.table_name <> 'crossreference'
	) referencing_columns;

	IF conditions IS NULL THEN
		RAISE EXCEPTION 'SCRUM-6823: found no columns referencing crossreference';
	END IF;

	EXECUTE 'DELETE FROM crossreference c WHERE ' || conditions;
	GET DIAGNOSTICS deleted = ROW_COUNT;
	RAISE NOTICE 'SCRUM-6823: deleted % orphaned crossreference rows', deleted;
END $$;
