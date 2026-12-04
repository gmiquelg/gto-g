-- Moves the data to the spot model: the 6-max positions take their solver names, the 9-max positions are added, and
-- the open (RFI) ranges become the first-in spots of cash 6-max 100 BB, keeping their current frequencies.

UPDATE positions SET name = 'LJ' WHERE table_size = 6 AND name = 'UTG';
UPDATE positions SET name = 'HJ' WHERE table_size = 6 AND name = 'MP';
UPDATE ranges SET description = 'LJ open' WHERE description = 'UTG open';
UPDATE ranges SET description = 'HJ open' WHERE description = 'MP open';

INSERT INTO positions (name, table_size, sort_order) VALUES
    ('UTG', 9, 1),
    ('UTG+1', 9, 2),
    ('UTG+2', 9, 3),
    ('LJ', 9, 4),
    ('HJ', 9, 5),
    ('CO', 9, 6),
    ('BTN', 9, 7),
    ('SB', 9, 8),
    ('BB', 9, 9);

-- Each range's strategy as 169 [fold, raise] pairs in tenths of a percent. A hand without a raise row folds.
SET SESSION group_concat_max_len = 1048576;

CREATE TEMPORARY TABLE tmp_hands (hand_id INT NOT NULL PRIMARY KEY);
INSERT INTO tmp_hands (hand_id)
WITH RECURSIVE numbers (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM numbers WHERE n < 169)
SELECT n FROM numbers;

CREATE TEMPORARY TABLE tmp_rfi_strategy AS
SELECT h.range_id,
       CONCAT('[', GROUP_CONCAT(CONCAT('[', 1000 - h.raise_tenths, ',', h.raise_tenths, ']') ORDER BY h.hand_id), ']')
           AS strategy
FROM (
    SELECT r.id AS range_id, t.hand_id, COALESCE(ROUND(SUM(a.frequency) * 10), 0) AS raise_tenths
    FROM ranges r
    CROSS JOIN tmp_hands t
    LEFT JOIN range_actions a ON a.range_id = r.id AND a.hand_id = t.hand_id AND a.action = 'raise'
    WHERE r.situation_type = 'RFI'
    GROUP BY r.id, t.hand_id
) AS h
GROUP BY h.range_id;

-- First-in spots: everyone before the actor folded. Pot 1.5 BB (blinds); the SB has 0.5 BB in already.
INSERT INTO spots (format_id, path, actor_position_id, pot_bb, to_call_bb, reach, strategy)
SELECT f.id, s.path, p.id, 1.5, s.to_call, NULL, CAST(t.strategy AS JSON)
FROM formats f
CROSS JOIN (
    SELECT * FROM (VALUES
        ROW('LJ', '', 1.0),
        ROW('HJ', 'LJ:F', 1.0),
        ROW('CO', 'LJ:F HJ:F', 1.0),
        ROW('BTN', 'LJ:F HJ:F CO:F', 1.0),
        ROW('SB', 'LJ:F HJ:F CO:F BTN:F', 0.5)
    ) AS v (position, path, to_call)
) AS s
JOIN positions p ON p.table_size = 6 AND p.name = s.position
JOIN ranges r ON r.hero_position_id = p.id AND r.situation_type = 'RFI'
JOIN tmp_rfi_strategy t ON t.range_id = r.id
WHERE f.code = 'cash-6max-100bb';

-- Their choices, in the strategy's order: fold, then raise to 2.5 BB (3 BB from the SB).
INSERT INTO spot_actions (spot_id, action_order, kind, size_bb)
SELECT s.id, 1, 'fold', NULL
FROM spots s JOIN formats f ON f.id = s.format_id
WHERE f.code = 'cash-6max-100bb';

INSERT INTO spot_actions (spot_id, action_order, kind, size_bb)
SELECT s.id, 2, 'raise', CASE WHEN p.name = 'SB' THEN 3.0 ELSE 2.5 END
FROM spots s
JOIN formats f ON f.id = s.format_id
JOIN positions p ON p.id = s.actor_position_id
WHERE f.code = 'cash-6max-100bb';

DROP TEMPORARY TABLE tmp_rfi_strategy;
DROP TEMPORARY TABLE tmp_hands;
