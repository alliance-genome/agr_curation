-- SCRUM-7071: persist where_expressed_statement submitted on HTP expression dataset samples
ALTER TABLE htpexpressiondatasetsampleannotation ADD COLUMN whereexpressedstatement TEXT;
