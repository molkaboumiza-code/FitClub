
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS fitclub;

CREATE DATABASE fitclub CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE fitclub;


CREATE TABLE type_abonnement (
 
  id INT AUTO_INCREMENT PRIMARY KEY,
  
  libelle VARCHAR(30) NOT NULL UNIQUE,
  
  duree_mois INT NOT NULL,
 
  tarif DECIMAL(8,2) NOT NULL,
  
  CONSTRAINT chk_type_duree CHECK (duree_mois > 0),
  
  CONSTRAINT chk_type_tarif CHECK (tarif >= 0)
) ENGINE=InnoDB;


CREATE TABLE adherent (
  id INT AUTO_INCREMENT PRIMARY KEY,
 
  numero VARCHAR(20) NOT NULL UNIQUE,
  nom VARCHAR(50) NOT NULL,
  prenom VARCHAR(50) NOT NULL,
  telephone VARCHAR(20) NOT NULL,
  
  email VARCHAR(100) NOT NULL UNIQUE,
  
  etat VARCHAR(10) NOT NULL DEFAULT 'ACTIF',
  date_inscription DATE NOT NULL,
  
  CONSTRAINT chk_adherent_etat CHECK (etat IN ('ACTIF','SUSPENDU','INACTIF'))
) ENGINE=InnoDB;


CREATE TABLE abonnement (
  id INT AUTO_INCREMENT PRIMARY KEY,
  id_adherent INT NOT NULL,
  id_type INT NOT NULL,
  date_debut DATE NOT NULL,
  date_fin DATE NOT NULL,
  
  tarif DECIMAL(8,2) NOT NULL,
  statut VARCHAR(10) NOT NULL DEFAULT 'ACTIF',
 
  CONSTRAINT fk_abo_adherent FOREIGN KEY (id_adherent) REFERENCES adherent(id) ON DELETE CASCADE,
 
  CONSTRAINT fk_abo_type FOREIGN KEY (id_type) REFERENCES type_abonnement(id),
 
  CONSTRAINT chk_abo_dates CHECK (date_fin > date_debut),
  CONSTRAINT chk_abo_statut CHECK (statut IN ('ACTIF','RESILIE'))
) ENGINE=InnoDB;


CREATE TABLE coach (
  id INT AUTO_INCREMENT PRIMARY KEY,
  
  matricule VARCHAR(20) NOT NULL UNIQUE,
  nom VARCHAR(50) NOT NULL,
  prenom VARCHAR(50) NOT NULL,
  specialite VARCHAR(50) NOT NULL,
  telephone VARCHAR(20) NOT NULL
) ENGINE=InnoDB;


CREATE TABLE activite (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(50) NOT NULL UNIQUE,
  type VARCHAR(30) NOT NULL,
  duree_min INT NOT NULL,
  
  capacite INT NOT NULL,
  tarif DECIMAL(8,2) NOT NULL,
 
  image VARCHAR(60) NOT NULL DEFAULT 'defaut',
 
  id_coach INT NULL,
  
  CONSTRAINT fk_activite_coach FOREIGN KEY (id_coach) REFERENCES coach(id) ON DELETE SET NULL,
  CONSTRAINT chk_activite_duree CHECK (duree_min > 0),
  CONSTRAINT chk_activite_capacite CHECK (capacite > 0),
  CONSTRAINT chk_activite_tarif CHECK (tarif >= 0)
) ENGINE=InnoDB;


CREATE TABLE seance (
  id INT AUTO_INCREMENT PRIMARY KEY,
  id_activite INT NOT NULL,
  id_coach INT NOT NULL,
  date_seance DATE NOT NULL,
  heure TIME NOT NULL,
  salle VARCHAR(30) NOT NULL,
  
  CONSTRAINT fk_seance_activite FOREIGN KEY (id_activite) REFERENCES activite(id) ON DELETE CASCADE,
 
  CONSTRAINT fk_seance_coach FOREIGN KEY (id_coach) REFERENCES coach(id),
  
  CONSTRAINT uq_seance_salle_creneau UNIQUE (salle, date_seance, heure)
) ENGINE=InnoDB;


CREATE TABLE presence (
  id INT AUTO_INCREMENT PRIMARY KEY,
  id_seance INT NOT NULL,
  id_adherent INT NOT NULL,
  
  present BOOLEAN NOT NULL DEFAULT FALSE,
  date_inscription DATETIME NOT NULL,
  CONSTRAINT fk_presence_seance FOREIGN KEY (id_seance) REFERENCES seance(id) ON DELETE CASCADE,
  CONSTRAINT fk_presence_adherent FOREIGN KEY (id_adherent) REFERENCES adherent(id) ON DELETE CASCADE,
  
  CONSTRAINT uq_presence UNIQUE (id_seance, id_adherent)
) ENGINE=InnoDB;


INSERT INTO type_abonnement (libelle, duree_mois, tarif) VALUES
('Mensuel', 1, 60.00),
('Trimestriel', 3, 160.00),
('Annuel', 12, 550.00);

INSERT INTO adherent (numero, nom, prenom, telephone, email, etat, date_inscription) VALUES
('ADH-0001', 'Ben Salah', 'Amira',  '22145678', 'amira.bensalah@mail.tn',  'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 300 DAY)),
('ADH-0002', 'Trabelsi',  'Youssef','98563214', 'youssef.trabelsi@mail.tn','ACTIF',    DATE_SUB(CURDATE(), INTERVAL 60 DAY)),
('ADH-0003', 'Gharbi',    'Sarra',  '55478123', 'sarra.gharbi@mail.tn',    'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 30 DAY)),
('ADH-0004', 'Jlassi',    'Mehdi',  '20369874', 'mehdi.jlassi@mail.tn',    'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 27 DAY)),
('ADH-0005', 'Haddad',    'Nour',   '27458963', 'nour.haddad@mail.tn',     'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 200 DAY)),
('ADH-0006', 'Mansouri',  'Karim',  '93258741', 'karim.mansouri@mail.tn',  'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 10 DAY)),
('ADH-0007', 'Ayari',     'Ines',   '50123987', 'ines.ayari@mail.tn',      'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 5 DAY)),
('ADH-0008', 'Chaouch',   'Rami',   '24789632', 'rami.chaouch@mail.tn',    'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 20 DAY)),
('ADH-0009', 'Bouzid',    'Lina',   '98741256', 'lina.bouzid@mail.tn',     'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 60 DAY)),
('ADH-0010', 'Khelifi',   'Omar',   '21456398', 'omar.khelifi@mail.tn',    'ACTIF',    DATE_SUB(CURDATE(), INTERVAL 12 DAY)),
('ADH-0011', 'Sassi',     'Rania',  '52369147', 'rania.sassi@mail.tn',     'ACTIF'   , DATE_SUB(CURDATE(), INTERVAL 70 DAY)),
('ADH-0012', 'Dridi',     'Aziz',   '29874563', 'aziz.dridi@mail.tn',      'INACTIF',  DATE_SUB(CURDATE(), INTERVAL 120 DAY));

INSERT INTO abonnement (id_adherent, id_type, date_debut, date_fin, tarif, statut) VALUES
(1, 3, DATE_SUB(CURDATE(), INTERVAL 100 DAY), DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 100 DAY), INTERVAL 12 MONTH), INTERVAL 1 DAY), 550.00, 'ACTIF'),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 56 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 56 DAY),  INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 25 DAY),  INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(3, 2, DATE_SUB(CURDATE(), INTERVAL 30 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 30 DAY),  INTERVAL 3 MONTH),  INTERVAL 1 DAY), 160.00, 'ACTIF'),
(4, 1, DATE_SUB(CURDATE(), INTERVAL 27 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 27 DAY),  INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(5, 3, DATE_SUB(CURDATE(), INTERVAL 200 DAY), DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 200 DAY), INTERVAL 12 MONTH), INTERVAL 1 DAY), 550.00, 'ACTIF'),
(6, 2, DATE_SUB(CURDATE(), INTERVAL 10 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 10 DAY),  INTERVAL 3 MONTH),  INTERVAL 1 DAY), 160.00, 'ACTIF'),
(7, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY),   DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 5 DAY),   INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(8, 3, DATE_SUB(CURDATE(), INTERVAL 20 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 20 DAY),  INTERVAL 12 MONTH), INTERVAL 1 DAY), 550.00, 'ACTIF'),
(9, 2, DATE_SUB(CURDATE(), INTERVAL 60 DAY),  DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 60 DAY),  INTERVAL 3 MONTH),  INTERVAL 1 DAY), 160.00, 'ACTIF'),
(10, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 12 DAY),  INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(11, 1, DATE_SUB(CURDATE(), INTERVAL 70 DAY), DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 70 DAY),  INTERVAL 1 MONTH),  INTERVAL 1 DAY), 60.00,  'ACTIF'),
(12, 2, DATE_SUB(CURDATE(), INTERVAL 120 DAY),DATE_SUB(DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 120 DAY), INTERVAL 3 MONTH),  INTERVAL 1 DAY), 160.00, 'RESILIE');

INSERT INTO coach (matricule, nom, prenom, specialite, telephone) VALUES
('C-001', 'Hamdi',    'Sami',   'Musculation',     '22987456'),
('C-002', 'Ferjani',  'Mariem', 'Yoga & Pilates',  '98632147'),
('C-003', 'Mejri',    'Walid',  'Boxe',            '55369874'),
('C-004', 'Ben Amor', 'Salma',  'Cardio & Danse',  '20147852'),
('C-005', 'Rekik',    'Fares',  'Cross-training',  '27963258');

INSERT INTO activite (nom, type, duree_min, capacite, tarif, image, id_coach) VALUES
('Musculation',     'Musculation',    60, 20, 15.00, 'musculation', 1),
('Yoga Flow',       'Bien-être',      60, 15, 12.00, 'yoga',        2),
('Boxe Anglaise',   'Combat',         75, 12, 18.00, 'boxe',        3),
('Cardio Training', 'Cardio',         45, 25, 10.00, 'cardio',      4),
('Zumba',           'Danse',          50, 30, 10.00, 'zumba',       4),
('CrossFit',        'Cross-training', 60, 15, 20.00, 'crossfit',    5),
('Pilates Reformer','Bien-être',      50,  4, 25.00, 'pilates',     2);

INSERT INTO seance (id_activite, id_coach, date_seance, heure, salle) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '18:00:00', 'Salle A'),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00', 'Studio Zen'),
(3, 3, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '19:00:00', 'Ring'),
(4, 4, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '07:30:00', 'Plateau Cardio'),
(5, 4, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '18:30:00', 'Salle B'),
(6, 5, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:00:00', 'Salle A'),
(1, 1, CURDATE(), '08:00:00', 'Salle A'),
(2, 2, CURDATE(), '10:00:00', 'Studio Zen'),
(5, 4, CURDATE(), '18:00:00', 'Salle B'),
(3, 3, CURDATE(), '19:30:00', 'Ring'),
(7, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00:00', 'Studio Zen'),
(6, 5, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '18:00:00', 'Salle A'),
(4, 4, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '07:30:00', 'Plateau Cardio'),
(1, 1, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '18:00:00', 'Salle A');

INSERT INTO presence (id_seance, id_adherent, present, date_inscription) VALUES

(1, 1, TRUE,  NOW()), (1, 2, TRUE,  NOW()), (1, 5, TRUE,  NOW()), (1, 8, FALSE, NOW()), (1, 6, TRUE, NOW()),
(2, 3, TRUE,  NOW()), (2, 7, TRUE,  NOW()), (2, 9, FALSE, NOW()),
(3, 4, TRUE,  NOW()), (3, 6, TRUE,  NOW()), (3, 10, TRUE, NOW()),
(4, 1, TRUE,  NOW()), (4, 5, FALSE, NOW()), (4, 8, TRUE,  NOW()),
(5, 3, TRUE,  NOW()), (5, 7, TRUE,  NOW()), (5, 9, TRUE,  NOW()), (5, 2, TRUE, NOW()),
(6, 1, TRUE,  NOW()), (6, 6, TRUE,  NOW()), (6, 10, FALSE, NOW()),

(7, 1, FALSE, NOW()), (7, 5, FALSE, NOW()), (7, 8, FALSE, NOW()),
(8, 3, FALSE, NOW()), (8, 9, FALSE, NOW()),
(9, 7, FALSE, NOW()), (9, 2, FALSE, NOW()), (9, 3, FALSE, NOW()),
(11, 1, FALSE, NOW()), (11, 3, FALSE, NOW()), (11, 5, FALSE, NOW()), (11, 9, FALSE, NOW());