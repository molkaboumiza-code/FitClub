# FitClub – Gestion d'une salle de sport

Projet Java Desktop (Swing + MySQL/JDBC), POO Java 

> Sprint 1 terminé : base de données, classes métier, utilitaires et connexion JDBC.

# FitClub – Gestion d'une salle de sport

Projet Java Desktop (Swing + MySQL/JDBC), POO Java 2, Polytechnique Sousse 2026-2027, sujet 10.

> Sprint 2 terminé : interface graphique (thème, splash, navigation) + gestion des adhérents.

# FitClub – Gestion d'une salle de sport

Projet Java Desktop (Swing + MySQL/JDBC), POO Java 2, Polytechnique Sousse 2026-2027, sujet 10.

> Sprint 3 terminé : abonnements (date de fin automatique, chevauchements, renouvellement, résiliation).

# FitClub – Gestion d'une salle de sport

Projet Java Desktop (Swing + MySQL/JDBC), POO Java 2, Polytechnique Sousse 2026-2027, sujet 10.

> Sprint 4 terminé : activités (cartes photo), coachs, séances, inscriptions et présences.

# FitClub : gestion d'une salle de sport

Application **Java Desktop** (Swing + MySQL via JDBC), réalisée dans le module POO Java 2 (Polytechnique Sousse, 2026-2027), sujet 10.

## Fonctionnalités
- **Tableau de bord** : adhérents actifs, abonnements qui expirent sous 7 jours, séances du jour, taux de fréquentation, activités les plus suivies.
- **Adhérents** : CRUD, recherche instantanée par nom ou numéro, filtre par état, email unique, validation des champs, export CSV.
- **Abonnements** : mensuel, trimestriel ou annuel ; date de fin calculée automatiquement ; refus des chevauchements ; renouvellement ; résiliation (transactions JDBC) ; export CSV.
- **Activités** : catalogue en cartes avec photo ; durée, capacité et tarif ; affectation d'un coach ; recherche par type.
- **Coachs** : CRUD, recherche par spécialité, suppression interdite s'il anime des séances.
- **Séances et présences** : planification avec détection des chevauchements (salle et coach) ; inscription transactionnelle (capacité, abonnement valide, doublon) ; pointage des présences.
- **Statistiques** : fréquentation par activité et par coach, taux de remplissage, recettes par type, adhérents les plus actifs, par période, avec export CSV.
- Écran de démarrage, menus avec raccourcis (Ctrl+1 à Ctrl+7, F5, Ctrl+Q), journal `logs/fitclub.log`, préférences mémorisées (dernière page, taille de la fenêtre).

## Installation
1. **XAMPP** : démarrer MySQL, puis exécuter `database/fitclub.sql` dans phpMyAdmin (onglet SQL).
2. **Pilote JDBC** : copier `mysql-connector-j-x.y.z.jar` dans `lib/` puis l'ajouter au Build Path (voir `lib/LISEZMOI.md`).
3. **Configuration** : adapter `config/db.properties` si le mot de passe root n'est pas vide.
4. **Test** : lancer `util.TestConnexion`.
5. **Lancement** : lancer `ui.FitClubApp` (Run As → Java Application), depuis la racine du projet.

Java 17 ou plus récent.

## Architecture
```
src/
├── model/  Personne (abstraite), Adherent, Coach, TypeAbonnement, Abonnement, Activite, Seance, Presence, enums
├── dao/    Dao<T> (interface générique), un DAO par entité, StatsDAO (requêtes agrégées)
├── ui/     MainFrame (CardLayout), pages, formulaires (DialogueFormulaire abstraite), composants stylés
└── util/   DatabaseManager, ConfigLoader, Journal, Validateur, exceptions métier, ExportCSV, PreferencesApp
```

## Règles métier
Email adhérent unique · date de fin d'abonnement automatique · pas de chevauchement d'abonnements pour un même adhérent · adhérent suspendu : pas de vente · capacité des séances · abonnement valide obligatoire pour s'inscrire · pas d'inscription en double · pas de chevauchement de salle ou de coach · pas de séance dans le passé · pointage impossible avant le jour de la séance · coach avec des séances non supprimable.

## Documentation
Le détail de chaque sprint, de chaque classe et de chaque fonction, la correspondance avec les notions du cours et le scénario de démo sont dans **[docs/SPRINTS.md](docs/SPRINTS.md)**.
Chaque ligne du code Java est commentée.

## Historique Git
Un commit et un tag par sprint : `sprint-1` (fondations) → `sprint-2` (interface + adhérents) → `sprint-3` (abonnements) → `sprint-4` (activités, coachs, séances) → `sprint-5` (tableau de bord, statistiques, export).