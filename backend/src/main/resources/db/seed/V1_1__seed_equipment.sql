-- Données de démo (profil dev uniquement).
-- Convention : le seed de la migration Vn s'appelle Vn_1 pour s'exécuter juste après elle.
INSERT INTO equipment (name, type, room, bench, power_watts, sleep_watts, status) VALUES
-- Lab A : électronique
('Oscilloscope Keysight #1',   'OSCILLOSCOPE',      'Lab A - Électronique', 'Paillasse 1', 120,  15, 'ON'),
('Oscilloscope Keysight #2',   'OSCILLOSCOPE',      'Lab A - Électronique', 'Paillasse 2', 120,  15, 'ON'),
('Alimentation labo #1',       'POWER_SUPPLY',      'Lab A - Électronique', 'Paillasse 1', 300,  10, 'ON'),
('Alimentation labo #2',       'POWER_SUPPLY',      'Lab A - Électronique', 'Paillasse 2', 300,  10, 'SLEEP'),
('Générateur de signaux #1',   'SIGNAL_GENERATOR',  'Lab A - Électronique', 'Paillasse 3',  60,   8, 'ON'),
('Station de soudage #1',      'SOLDERING_STATION', 'Lab A - Électronique', 'Paillasse 3',  80,   5, 'OFF'),
('PC de mesure A1',            'PC',                'Lab A - Électronique', 'Paillasse 1', 180,   5, 'ON'),
('PC de mesure A2',            'PC',                'Lab A - Électronique', 'Paillasse 2', 180,   5, 'ON'),
('Multimètre de table #1',     'MULTIMETER',        'Lab A - Électronique', 'Paillasse 4',  20,   3, 'ON'),
-- Lab B : prototypage
('Imprimante 3D Prusa #1',     'PRINTER_3D',        'Lab B - Prototypage',  'Paillasse 1', 250,  10, 'ON'),
('Imprimante 3D Prusa #2',     'PRINTER_3D',        'Lab B - Prototypage',  'Paillasse 1', 250,  10, 'OFF'),
('Étuve de séchage',           'OVEN',              'Lab B - Prototypage',  'Paillasse 2', 800,  50, 'ON'),
('Oscilloscope Rigol #3',      'OSCILLOSCOPE',      'Lab B - Prototypage',  'Paillasse 2',  50,   5, 'ON'),
('Alimentation labo #3',       'POWER_SUPPLY',      'Lab B - Prototypage',  'Paillasse 2', 200,   8, 'SLEEP'),
('PC CAO B1',                  'PC',                'Lab B - Prototypage',  'Paillasse 3', 350,   8, 'ON'),
('PC CAO B2',                  'PC',                'Lab B - Prototypage',  'Paillasse 3', 350,   8, 'ON'),
-- Salle serveurs
('Serveur de tests CI',        'SERVER',            'Salle serveurs',       'Baie 1',      450, 120, 'ON'),
('Serveur de simulation',      'SERVER',            'Salle serveurs',       'Baie 1',      600, 150, 'ON'),
('NAS sauvegardes',            'SERVER',            'Salle serveurs',       'Baie 2',      120,  40, 'ON'),
('Switch réseau labo',         'NETWORK_SWITCH',    'Salle serveurs',       'Baie 2',       90,  30, 'ON');
