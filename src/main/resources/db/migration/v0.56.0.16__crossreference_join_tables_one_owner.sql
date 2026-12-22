-- SCRUM-6823: each cross reference in these join tables belongs to one owner. The lists are orphanRemoval, so
-- a row held by two owners would be deleted when either one dropped it. Existing data is made to fit first:
--   * a row listed twice for the same owner keeps one join row;
--   * a row shared by several owners stays with the lowest owner id, and every other owner gets its own copy.
-- Then a unique constraint on crossreferences_id keeps it that way. Its index replaces the plain index on that
-- column, which is dropped (as v0.56.0.6 did for the other unique constraints).
--
-- Affected rows: the duplicate and shared rows this repairs weren't counted in any environment. Before
-- SCRUM-6823, only a curation UI edit naming another entity's cross reference id could link one row to two
-- owners, so few are expected. The migration prints the counts for each table.
-- Run time: small join tables; adding each constraint briefly locks its table while the index is built.
-- Afterwards: nothing. A copied row only gets a new id, and these entities' search index holds the cross
-- reference's curie, display name and page, not its id.
DO $$
DECLARE
	join_table record;
	shared record;
	copy_id bigint;
	removed bigint;
	copied bigint;
BEGIN
	FOR join_table IN
		SELECT * FROM (VALUES
			('antibody_crossreference', 'antibody_id', 'antibody_crossreference'),
			('transgenictool_crossreference', 'transgenictool_id', 'transgenictool_crossreference'),
			('nucleicacidreagent_crossreference', 'nucleicacidreagent_id', 'nucleicacidreagent_crossreference'),
			('primerpair_crossreference', 'primerpair_id', 'primerpair_crossreference'),
			('nucleicacidsequencerecord_crossreference', 'nucleicacidsequencerecord_id', 'nasequencerecord_crossreference'),
			('nucleicacidlibrary_crossreference', 'nucleicacidlibrary_id', 'nucleicacidlibrary_crossreference')
		) AS t(table_name, owner_column, name_prefix)
	LOOP
		EXECUTE format(
			'DELETE FROM %1$I a USING %1$I b WHERE a.ctid > b.ctid AND a.%2$I = b.%2$I AND a.crossreferences_id = b.crossreferences_id',
			join_table.table_name, join_table.owner_column);
		GET DIAGNOSTICS removed = ROW_COUNT;

		copied := 0;
		FOR shared IN EXECUTE format(
			'SELECT t.%2$I AS owner_id, t.crossreferences_id FROM %1$I t '
			'WHERE EXISTS (SELECT 1 FROM %1$I o WHERE o.crossreferences_id = t.crossreferences_id AND o.%2$I < t.%2$I)',
			join_table.table_name, join_table.owner_column)
		LOOP
			copy_id := nextval('crossreference_seq');
			INSERT INTO crossreference (id, referencedcurie, displayname, resourcedescriptorpage_id, internal, obsolete,
					datecreated, dateupdated, createdby_id, updatedby_id, dbdatecreated, dbdateupdated)
				SELECT copy_id, referencedcurie, displayname, resourcedescriptorpage_id, internal, obsolete,
					datecreated, dateupdated, createdby_id, updatedby_id, now(), now()
				FROM crossreference WHERE id = shared.crossreferences_id;
			EXECUTE format('UPDATE %1$I SET crossreferences_id = $1 WHERE %2$I = $2 AND crossreferences_id = $3',
					join_table.table_name, join_table.owner_column)
				USING copy_id, shared.owner_id, shared.crossreferences_id;
			copied := copied + 1;
		END LOOP;

		EXECUTE format('ALTER TABLE %1$I ADD CONSTRAINT %2$I UNIQUE (crossreferences_id)',
			join_table.table_name, join_table.name_prefix || '_crossreferences_id_uk');
		EXECUTE format('DROP INDEX %I', join_table.name_prefix || '_crossreferences_index');

		RAISE NOTICE 'SCRUM-6823: %: removed % duplicate join rows, copied % shared cross references',
			join_table.table_name, removed, copied;
	END LOOP;
END $$;
