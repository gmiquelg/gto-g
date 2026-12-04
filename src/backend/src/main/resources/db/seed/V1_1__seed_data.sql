-- Initial data for a fresh database: main menu, the six 6-max positions and one open-raise (RFI) chart per position.
-- The charts are standard approximate 100 BB raise-or-fold ranges, meant as a starting point to edit in Study.
-- Hand IDs follow the frontend grid (Poker/HandGrid.ts): 1-13 pairs, 14-91 suited, 92-169 offsuit.
-- Only the application loads this location (db/seed); the tests use db/migration alone.

INSERT INTO menu (code, name) VALUES ('MMAIN', 'Main menu');

INSERT INTO menu_item (menu_id, name, route, icon, sort_order)
SELECT id, item.name, item.route, item.icon, item.sort_order
FROM menu
CROSS JOIN (
    SELECT 'Home' AS name, '/' AS route, 'home' AS icon, 1 AS sort_order
    UNION ALL SELECT 'Trainer', '/trainer', 'trainer', 2
    UNION ALL SELECT 'Study', '/study', 'study', 3
) AS item
WHERE menu.code = 'MMAIN';

INSERT INTO positions (name, sort_order) VALUES
    ('UTG', 1),
    ('MP', 2),
    ('CO', 3),
    ('BTN', 4),
    ('SB', 5),
    ('BB', 6);

-- UTG open: 55+, A2s+, KTs+, QTs+, JTs, T9s, 98s, AJo+, KQo (34 hands, 14.2 % of combos)
INSERT INTO ranges (hero_position_id, villain_position_id, situation_type, description, sort_order)
SELECT id, NULL, 'RFI', 'UTG open', 1 FROM positions WHERE name = 'UTG';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'raise', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6), ROW(7), ROW(8), ROW(9), ROW(10), ROW(14), ROW(15), ROW(16), ROW(17), ROW(18), ROW(19), ROW(20), ROW(21), ROW(22), ROW(23),
        ROW(24), ROW(25), ROW(26), ROW(27), ROW(28), ROW(37), ROW(38), ROW(47), ROW(56), ROW(64), ROW(92), ROW(93), ROW(94), ROW(95)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'UTG' AND r.situation_type = 'RFI';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'fold', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(11), ROW(12), ROW(13), ROW(29), ROW(30), ROW(31), ROW(32), ROW(33), ROW(34), ROW(35), ROW(36), ROW(39), ROW(40), ROW(41), ROW(42), ROW(43), ROW(44), ROW(45), ROW(46), ROW(48),
        ROW(49), ROW(50), ROW(51), ROW(52), ROW(53), ROW(54), ROW(55), ROW(57), ROW(58), ROW(59), ROW(60), ROW(61), ROW(62), ROW(63), ROW(65), ROW(66), ROW(67), ROW(68), ROW(69), ROW(70),
        ROW(71), ROW(72), ROW(73), ROW(74), ROW(75), ROW(76), ROW(77), ROW(78), ROW(79), ROW(80), ROW(81), ROW(82), ROW(83), ROW(84), ROW(85), ROW(86), ROW(87), ROW(88), ROW(89), ROW(90),
        ROW(91), ROW(96), ROW(97), ROW(98), ROW(99), ROW(100), ROW(101), ROW(102), ROW(103), ROW(104), ROW(105), ROW(106), ROW(107), ROW(108), ROW(109), ROW(110), ROW(111), ROW(112), ROW(113), ROW(114),
        ROW(115), ROW(116), ROW(117), ROW(118), ROW(119), ROW(120), ROW(121), ROW(122), ROW(123), ROW(124), ROW(125), ROW(126), ROW(127), ROW(128), ROW(129), ROW(130), ROW(131), ROW(132), ROW(133), ROW(134),
        ROW(135), ROW(136), ROW(137), ROW(138), ROW(139), ROW(140), ROW(141), ROW(142), ROW(143), ROW(144), ROW(145), ROW(146), ROW(147), ROW(148), ROW(149), ROW(150), ROW(151), ROW(152), ROW(153), ROW(154),
        ROW(155), ROW(156), ROW(157), ROW(158), ROW(159), ROW(160), ROW(161), ROW(162), ROW(163), ROW(164), ROW(165), ROW(166), ROW(167), ROW(168), ROW(169)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'UTG' AND r.situation_type = 'RFI';

-- MP open: 44+, A2s+, K9s+, Q9s+, J9s+, T9s, 98s, 87s, ATo+, KJo+ (41 hands, 17.6 % of combos)
INSERT INTO ranges (hero_position_id, villain_position_id, situation_type, description, sort_order)
SELECT id, NULL, 'RFI', 'MP open', 1 FROM positions WHERE name = 'MP';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'raise', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6), ROW(7), ROW(8), ROW(9), ROW(10), ROW(11), ROW(14), ROW(15), ROW(16), ROW(17), ROW(18), ROW(19), ROW(20), ROW(21), ROW(22),
        ROW(23), ROW(24), ROW(25), ROW(26), ROW(27), ROW(28), ROW(29), ROW(37), ROW(38), ROW(39), ROW(47), ROW(48), ROW(56), ROW(64), ROW(71), ROW(92), ROW(93), ROW(94), ROW(95), ROW(96),
        ROW(98)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'MP' AND r.situation_type = 'RFI';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'fold', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(12), ROW(13), ROW(30), ROW(31), ROW(32), ROW(33), ROW(34), ROW(35), ROW(36), ROW(40), ROW(41), ROW(42), ROW(43), ROW(44), ROW(45), ROW(46), ROW(49), ROW(50), ROW(51), ROW(52),
        ROW(53), ROW(54), ROW(55), ROW(57), ROW(58), ROW(59), ROW(60), ROW(61), ROW(62), ROW(63), ROW(65), ROW(66), ROW(67), ROW(68), ROW(69), ROW(70), ROW(72), ROW(73), ROW(74), ROW(75),
        ROW(76), ROW(77), ROW(78), ROW(79), ROW(80), ROW(81), ROW(82), ROW(83), ROW(84), ROW(85), ROW(86), ROW(87), ROW(88), ROW(89), ROW(90), ROW(91), ROW(97), ROW(99), ROW(100), ROW(101),
        ROW(102), ROW(103), ROW(104), ROW(105), ROW(106), ROW(107), ROW(108), ROW(109), ROW(110), ROW(111), ROW(112), ROW(113), ROW(114), ROW(115), ROW(116), ROW(117), ROW(118), ROW(119), ROW(120), ROW(121),
        ROW(122), ROW(123), ROW(124), ROW(125), ROW(126), ROW(127), ROW(128), ROW(129), ROW(130), ROW(131), ROW(132), ROW(133), ROW(134), ROW(135), ROW(136), ROW(137), ROW(138), ROW(139), ROW(140), ROW(141),
        ROW(142), ROW(143), ROW(144), ROW(145), ROW(146), ROW(147), ROW(148), ROW(149), ROW(150), ROW(151), ROW(152), ROW(153), ROW(154), ROW(155), ROW(156), ROW(157), ROW(158), ROW(159), ROW(160), ROW(161),
        ROW(162), ROW(163), ROW(164), ROW(165), ROW(166), ROW(167), ROW(168), ROW(169)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'MP' AND r.situation_type = 'RFI';

-- CO open: 22+, A2s+, K7s+, Q8s+, J8s+, T8s+, 97s+, 86s+, 76s, 65s, A9o+, KTo+, QTo+, JTo (57 hands, 25.8 % of combos)
INSERT INTO ranges (hero_position_id, villain_position_id, situation_type, description, sort_order)
SELECT id, NULL, 'RFI', 'CO open', 1 FROM positions WHERE name = 'CO';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'raise', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6), ROW(7), ROW(8), ROW(9), ROW(10), ROW(11), ROW(12), ROW(13), ROW(14), ROW(15), ROW(16), ROW(17), ROW(18), ROW(19), ROW(20),
        ROW(21), ROW(22), ROW(23), ROW(24), ROW(25), ROW(26), ROW(27), ROW(28), ROW(29), ROW(30), ROW(31), ROW(37), ROW(38), ROW(39), ROW(40), ROW(47), ROW(48), ROW(49), ROW(56), ROW(57),
        ROW(64), ROW(65), ROW(71), ROW(72), ROW(77), ROW(82), ROW(92), ROW(93), ROW(94), ROW(95), ROW(96), ROW(97), ROW(98), ROW(99), ROW(100), ROW(101), ROW(102)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'CO' AND r.situation_type = 'RFI';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'fold', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(32), ROW(33), ROW(34), ROW(35), ROW(36), ROW(41), ROW(42), ROW(43), ROW(44), ROW(45), ROW(46), ROW(50), ROW(51), ROW(52), ROW(53), ROW(54), ROW(55), ROW(58), ROW(59), ROW(60),
        ROW(61), ROW(62), ROW(63), ROW(66), ROW(67), ROW(68), ROW(69), ROW(70), ROW(73), ROW(74), ROW(75), ROW(76), ROW(78), ROW(79), ROW(80), ROW(81), ROW(83), ROW(84), ROW(85), ROW(86),
        ROW(87), ROW(88), ROW(89), ROW(90), ROW(91), ROW(103), ROW(104), ROW(105), ROW(106), ROW(107), ROW(108), ROW(109), ROW(110), ROW(111), ROW(112), ROW(113), ROW(114), ROW(115), ROW(116), ROW(117),
        ROW(118), ROW(119), ROW(120), ROW(121), ROW(122), ROW(123), ROW(124), ROW(125), ROW(126), ROW(127), ROW(128), ROW(129), ROW(130), ROW(131), ROW(132), ROW(133), ROW(134), ROW(135), ROW(136), ROW(137),
        ROW(138), ROW(139), ROW(140), ROW(141), ROW(142), ROW(143), ROW(144), ROW(145), ROW(146), ROW(147), ROW(148), ROW(149), ROW(150), ROW(151), ROW(152), ROW(153), ROW(154), ROW(155), ROW(156), ROW(157),
        ROW(158), ROW(159), ROW(160), ROW(161), ROW(162), ROW(163), ROW(164), ROW(165), ROW(166), ROW(167), ROW(168), ROW(169)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'CO' AND r.situation_type = 'RFI';

-- BTN open: 22+, A2s+, K2s+, Q5s+, J7s+, T7s+, 96s+, 85s+, 75s+, 64s+, 54s, A2o+, K9o+, Q9o+, J9o+, T9o, 98o (84 hands, 41.2 % of combos)
INSERT INTO ranges (hero_position_id, villain_position_id, situation_type, description, sort_order)
SELECT id, NULL, 'RFI', 'BTN open', 1 FROM positions WHERE name = 'BTN';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'raise', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6), ROW(7), ROW(8), ROW(9), ROW(10), ROW(11), ROW(12), ROW(13), ROW(14), ROW(15), ROW(16), ROW(17), ROW(18), ROW(19), ROW(20),
        ROW(21), ROW(22), ROW(23), ROW(24), ROW(25), ROW(26), ROW(27), ROW(28), ROW(29), ROW(30), ROW(31), ROW(32), ROW(33), ROW(34), ROW(35), ROW(36), ROW(37), ROW(38), ROW(39), ROW(40),
        ROW(41), ROW(42), ROW(43), ROW(47), ROW(48), ROW(49), ROW(50), ROW(56), ROW(57), ROW(58), ROW(64), ROW(65), ROW(66), ROW(71), ROW(72), ROW(73), ROW(77), ROW(78), ROW(82), ROW(83),
        ROW(86), ROW(92), ROW(93), ROW(94), ROW(95), ROW(96), ROW(97), ROW(98), ROW(99), ROW(100), ROW(101), ROW(102), ROW(103), ROW(104), ROW(105), ROW(106), ROW(107), ROW(112), ROW(113), ROW(120),
        ROW(128), ROW(137), ROW(147), ROW(158)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'BTN' AND r.situation_type = 'RFI';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'fold', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(44), ROW(45), ROW(46), ROW(51), ROW(52), ROW(53), ROW(54), ROW(55), ROW(59), ROW(60), ROW(61), ROW(62), ROW(63), ROW(67), ROW(68), ROW(69), ROW(70), ROW(74), ROW(75), ROW(76),
        ROW(79), ROW(80), ROW(81), ROW(84), ROW(85), ROW(87), ROW(88), ROW(89), ROW(90), ROW(91), ROW(108), ROW(109), ROW(110), ROW(111), ROW(114), ROW(115), ROW(116), ROW(117), ROW(118), ROW(119),
        ROW(121), ROW(122), ROW(123), ROW(124), ROW(125), ROW(126), ROW(127), ROW(129), ROW(130), ROW(131), ROW(132), ROW(133), ROW(134), ROW(135), ROW(136), ROW(138), ROW(139), ROW(140), ROW(141), ROW(142),
        ROW(143), ROW(144), ROW(145), ROW(146), ROW(148), ROW(149), ROW(150), ROW(151), ROW(152), ROW(153), ROW(154), ROW(155), ROW(156), ROW(157), ROW(159), ROW(160), ROW(161), ROW(162), ROW(163), ROW(164),
        ROW(165), ROW(166), ROW(167), ROW(168), ROW(169)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'BTN' AND r.situation_type = 'RFI';

-- SB open: 22+, A2s+, K5s+, Q7s+, J7s+, T7s+, 97s+, 86s+, 76s, 65s, 54s, A2o+, K9o+, Q9o+, J9o+, T9o (74 hands, 37.6 % of combos)
INSERT INTO ranges (hero_position_id, villain_position_id, situation_type, description, sort_order)
SELECT id, NULL, 'RFI', 'SB open', 1 FROM positions WHERE name = 'SB';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'raise', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(1), ROW(2), ROW(3), ROW(4), ROW(5), ROW(6), ROW(7), ROW(8), ROW(9), ROW(10), ROW(11), ROW(12), ROW(13), ROW(14), ROW(15), ROW(16), ROW(17), ROW(18), ROW(19), ROW(20),
        ROW(21), ROW(22), ROW(23), ROW(24), ROW(25), ROW(26), ROW(27), ROW(28), ROW(29), ROW(30), ROW(31), ROW(32), ROW(33), ROW(37), ROW(38), ROW(39), ROW(40), ROW(41), ROW(47), ROW(48),
        ROW(49), ROW(50), ROW(56), ROW(57), ROW(58), ROW(64), ROW(65), ROW(71), ROW(72), ROW(77), ROW(82), ROW(86), ROW(92), ROW(93), ROW(94), ROW(95), ROW(96), ROW(97), ROW(98), ROW(99),
        ROW(100), ROW(101), ROW(102), ROW(103), ROW(104), ROW(105), ROW(106), ROW(107), ROW(113), ROW(120), ROW(128), ROW(137), ROW(147), ROW(158)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'SB' AND r.situation_type = 'RFI';

INSERT INTO range_actions (range_id, hand_id, action, frequency)
SELECT r.id, h.hand_id, 'fold', 100
FROM ranges r
JOIN positions p ON p.id = r.hero_position_id
CROSS JOIN (
    SELECT hand_id FROM (VALUES
        ROW(34), ROW(35), ROW(36), ROW(42), ROW(43), ROW(44), ROW(45), ROW(46), ROW(51), ROW(52), ROW(53), ROW(54), ROW(55), ROW(59), ROW(60), ROW(61), ROW(62), ROW(63), ROW(66), ROW(67),
        ROW(68), ROW(69), ROW(70), ROW(73), ROW(74), ROW(75), ROW(76), ROW(78), ROW(79), ROW(80), ROW(81), ROW(83), ROW(84), ROW(85), ROW(87), ROW(88), ROW(89), ROW(90), ROW(91), ROW(108),
        ROW(109), ROW(110), ROW(111), ROW(112), ROW(114), ROW(115), ROW(116), ROW(117), ROW(118), ROW(119), ROW(121), ROW(122), ROW(123), ROW(124), ROW(125), ROW(126), ROW(127), ROW(129), ROW(130), ROW(131),
        ROW(132), ROW(133), ROW(134), ROW(135), ROW(136), ROW(138), ROW(139), ROW(140), ROW(141), ROW(142), ROW(143), ROW(144), ROW(145), ROW(146), ROW(148), ROW(149), ROW(150), ROW(151), ROW(152), ROW(153),
        ROW(154), ROW(155), ROW(156), ROW(157), ROW(159), ROW(160), ROW(161), ROW(162), ROW(163), ROW(164), ROW(165), ROW(166), ROW(167), ROW(168), ROW(169)
    ) AS v (hand_id)
) AS h
WHERE p.name = 'SB' AND r.situation_type = 'RFI';
