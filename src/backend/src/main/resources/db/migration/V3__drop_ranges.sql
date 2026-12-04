-- The old flat ranges are replaced by the spot model: their data was copied into the spots by V2_1, and Study reads
-- spots only, so the tables and their editing endpoint go.

DROP TABLE range_actions;
DROP TABLE ranges;
