# FitClub : guide du projet, sprint par sprint

Ce guide explique **comment le projet est construit**, **sprint par sprint** : ce que fait chaque fichier et chaque fonction, ainsi que les notions du cours utilisées.
L'explication **ligne par ligne** se trouve directement dans le code : chaque ligne Java est précédée d'un commentaire qui dit ce qu'elle fait.

---

## 0. Vue d'ensemble

### Le sujet (sujet 10, FitClub)
Gérer les adhérents, les abonnements, les activités, les coachs, les séances et les présences d'une salle de sport, avec un tableau de bord et des statistiques.

### Architecture en couches (exigée par le prof)

```
 ui     (Swing)      fenêtres, pages, formulaires, événements    ← ne contient AUCUN SQL
   │  manipule des objets
 dao    (JDBC)       tout le SQL, les règles métier, les transactions
   │  demande une connexion
 util                connexion MySQL, config, journal, validation, exceptions, export
 model               les objets métier (Adherent, Abonnement, Seance…), qui circulent entre les couches
```

Analogie : `ui` est la salle du restaurant, `dao` le serveur, MySQL la cuisine et `model` les plats.
La salle ne va jamais en cuisine, elle passe toujours par le serveur.

### Arborescence

```
FitClub/
├── src/
│   ├── model/   10 classes métier
│   ├── dao/      9 classes d'accès aux données
│   ├── util/    11 utilitaires
│   └── ui/      25 classes d'interface
├── database/fitclub.sql      script de création + données de démo
├── config/db.properties      paramètres de connexion MySQL
├── resources/images/         photos (remplaçables par tes vraies photos .jpg)
├── resources/icons/          icônes de navigation
├── lib/                      ici le .jar du pilote MySQL (non versionné)
├── docs/SPRINTS.md           ce guide
└── README.md
```

### Les 7 tables

| Table | Rôle | Contraintes importantes |
|---|---|---|
| `type_abonnement` | Mensuel / Trimestriel / Annuel | libellé UNIQUE, durée > 0, tarif ≥ 0 |
| `adherent` | les membres | numéro UNIQUE, **email UNIQUE**, état ∈ {ACTIF, SUSPENDU, INACTIF} |
| `abonnement` | abonnements vendus | FK adhérent (CASCADE), FK type, fin > début |
| `coach` | l'équipe | matricule UNIQUE |
| `activite` | le catalogue | nom UNIQUE, capacité > 0, FK coach (SET NULL) |
| `seance` | les cours planifiés | FK activité, FK coach, UNIQUE (salle, date, heure) |
| `presence` | inscription + pointage | FK séance, FK adhérent, **UNIQUE (séance, adhérent)** |

Jointures utilisées : abonnement⋈adhérent⋈type, activité⟕coach (LEFT JOIN), séance⋈activité⋈coach, présence⋈adhérent, présence⋈séance⋈activité/coach (statistiques).

---

## 1. Préparation (à faire une seule fois)

### 1.1 Base de données
1. Ouvre **XAMPP Control Panel** et clique sur **Start** devant **MySQL** (et Apache pour phpMyAdmin).
2. Va sur http://localhost/phpmyadmin, onglet **SQL**, colle le contenu de `database/fitclub.sql`, puis clique sur **Exécuter**.
3. Si ton mot de passe root n'est pas vide, modifie `config/db.properties`.

### 1.2 Eclipse
1. **File → Import → General → Existing Projects into Workspace** si tu as cloné le dépôt, ou **File → New → Java Project** nommé `FitClub`, dans lequel tu copies le contenu du dossier.
2. Vérifie que `src` est bien le dossier source (clic droit → Build Path → Use as Source Folder).
3. Télécharge **mysql-connector-j** (voir `lib/LISEZMOI.md`), mets le .jar dans `lib/`, puis **Build Path → Add JARs…**
4. Si Eclipse a créé un `module-info.java`, supprime-le, ou ajoute `requires java.sql; requires java.desktop;`.
5. Test : `util/TestConnexion.java` → Run As → Java Application → « Connexion réussie ! Nombre d'adhérents : 12 ».
6. Lancement : `ui/FitClubApp.java` → Run As → Java Application.

> Le **répertoire de travail** doit être la racine du projet (c'est le cas par défaut dans Eclipse) : c'est de là que sont lus `config/`, `resources/` et qu'est écrit `logs/`.

### 1.3 Git et GitHub
Le dossier contient déjà un dépôt Git avec **un commit et un tag par sprint** (`sprint-1` … `sprint-5`).

```bash
# 1. Mets ton nom et ton email sur les commits (une seule fois)
git config user.name "Ton Nom"
git config user.email "ton.email@exemple.com"
git rebase -r --root --exec "git commit --amend --no-edit --reset-author"

# 2. Crée un dépôt VIDE sur github.com (sans README), puis :
git remote add origin https://github.com/<ton-compte>/FitClub.git
git push -u origin main
git push origin --tags

# Voir l'historique des sprints
git log --oneline --decorate
# Revenir voir l'état du projet à la fin d'un sprint (lecture seule)
git checkout sprint-2      # puis : git checkout main pour revenir
```

**Pour la suite** (ton binôme et toi) : une branche par fonctionnalité, puis une fusion.
```bash
git checkout -b sprint-6-mot-de-passe
# ... modifications ...
git add -A
git commit -m "Ajout de l'écran de connexion"
git checkout main
git merge sprint-6-mot-de-passe
git push
```

---

## 2. Sprint 1 : fondations

**Objectif :** pouvoir parler à MySQL et disposer des objets métier, avant toute interface.

**User stories :** « En tant que développeuse, je veux une base de données avec ses contraintes et un jeu de démo » · « je veux tester la connexion JDBC ».

### Fichiers créés

#### `database/fitclub.sql`
Crée la base et les 7 tables (clés primaires, clés étrangères, `CHECK`, `UNIQUE`), puis insère les données de démo.
Les dates sont calculées avec `CURDATE()` : la démo est toujours à jour, quel que soit le jour où tu la lances.
Les données sont pensées pour montrer chaque règle métier :

| Donnée de démo | Règle illustrée |
|---|---|
| Youssef (ADH-0002) et Mehdi (ADH-0004) : abonnement qui expire dans moins de 7 jours | alerte du tableau de bord |
| Rania (ADH-0011) : active, mais abonnement expiré | inscription à une séance refusée |
| Sarra (ADH-0003) : abonnement trimestriel en cours | refus d'un 2ᵉ abonnement qui chevauche |
| Pilates Reformer demain : 4 inscrits sur 4 places | séance complète, inscription refusée |
| Aziz (ADH-0012) : inactif, abonnement résilié | réactivation automatique à l'achat |

#### Package `util`

| Classe | Rôle | Fonctions |
|---|---|---|
| `ConfigLoader` | lit `config/db.properties` ligne par ligne | `charger()` : `BufferedReader` + `readLine()`, découpe `cle=valeur` dans une `HashMap`. `get(cle, defaut)` : renvoie la valeur (chargement « paresseux » au 1er appel). |
| `Journal` | écrit les événements dans `logs/fitclub.log` | `info()`, `erreur()`, `ecrire()` : `BufferedWriter(new FileWriter(fichier, true))`, où `true` = mode ajout. |
| `ValidationException` | exception **vérifiée** perso : saisie invalide | constructeur → `super(message)` |
| `RegleMetierException` | exception perso : règle métier violée | idem |
| `Validateur` | contrôles de saisie (tous `static`) | `texteObligatoire`, `email` (regex), `telephone` (8 chiffres), `entierPositif` (attrape `NumberFormatException` et lance `ValidationException`), `decimalPositif`, `date` (attrape `DateTimeParseException`), `formater` |
| `DatabaseManager` | connexion JDBC | `getConnection()` : `Class.forName` + `DriverManager.getConnection`. `testerConnexion()`. `annuler(cnx)` : `rollback` sécurisé. |
| `TestConnexion` | test du guide XAMPP | `main` : `SELECT COUNT(*) FROM adherent` |

> **Différence avec le cours :** `getConnection()` ouvre une **nouvelle** connexion à chaque appel. Les DAO la ferment avec try-with-resources. Avec une connexion unique en `static`, chaque try-with-resources la fermerait et il faudrait la recréer à chaque requête.

#### Package `model`

| Classe | Notions | Contenu |
|---|---|---|
| `Personne` | **classe abstraite**, encapsulation | id, nom, prénom, téléphone ; `getNomComplet()` ; méthode **abstraite** `getRole()` ; `toString()` redéfini |
| `Adherent` | **héritage** (`extends Personne`), `super(...)` | numéro, email, état, date d'inscription ; `getRole()` → « Adhérent » ; `estActif()` |
| `Coach` | héritage, **polymorphisme** | matricule, spécialité ; `getRole()` → « Coach » |
| `EtatAdherent` | **enum** avec attribut | ACTIF / SUSPENDU / INACTIF + `getLibelle()` |
| `TypeAbonnement` | règle métier dans le modèle | `calculerDateFin(debut)` = début + durée − 1 jour |
| `StatutAbonnement` | enum | ACTIF / RESILIE |
| `Abonnement` | **composition** (contient un `Adherent` et un `TypeAbonnement`) | `couvre(jour)`, `joursRestants()`, `getEtatAffichage()` (Actif / Expire bientôt / Expiré / Résilié / À venir) |
| `Activite` | composition (coach facultatif) | `getNomCoach()` |
| `Seance` | calculs métier | `placesRestantes()`, `estComplete()`, `tauxRemplissage()`, `getHeureFin()`, `getCreneau()` |
| `Presence` | — | inscription + booléen `present` |

#### `dao/Dao.java`
**Interface générique** `Dao<T>` : le contrat CRUD (`ajouter`, `modifier`, `supprimer`, `trouverParId`, `trouverTous`).
Les méthodes d'écriture déclarent `throws SQLException, RegleMetierException`.

### Test de fin de sprint
`TestConnexion` affiche « Connexion réussie ! Nombre d'adhérents : 12 ».

```bash
git add -A
git commit -m "Sprint 1 : fondations (script SQL, model, util, interface Dao<T>)"
git tag sprint-1
```

---

## 3. Sprint 2 : socle graphique et adhérents

**Objectif :** une interface pro réutilisable par toutes les pages, et le premier CRUD complet.

**User stories :** « En tant qu'agent d'accueil, je veux inscrire, retrouver, modifier et supprimer un adhérent » · « je veux qu'un email ne puisse pas être utilisé deux fois ».

### Les composants réutilisables (package `ui`)

| Classe | Rôle | Comment ça marche |
|---|---|---|
| `Theme` | charte graphique centralisée | constantes de couleurs et de polices ; `appliquerGlobal()` (Look & Feel système) ; `creerChamp`, `styliserCombo`, `styliserTable`, `largeursColonnes`, `creerScroll`, `creerEntete(titre, sousTitre, JComponent... actions)` (**varargs**) ; `couleurEtat()` (switch sur String) ; classes internes `RenduCellule` (lignes zébrées + pastille colorée selon l'état) et `RenduEntete` |
| `Images` | photos et icônes | `image(nom)` : cherche `.jpg`, puis `.jpeg`, puis `.png` (`ImageIO.read`), avec **cache `HashMap`** ; `icone(nom, couleur)` recolore une icône (`AlphaComposite.SrcIn`) ; `dessinerCouverture()` remplit une zone sans déformer l'image |
| `BoutonStyle` | bouton arrondi avec survol | `extends JButton implements MouseListener` : `paintComponent` dessine le fond ; `mouseEntered` / `mouseExited` gèrent le survol ; enum `Variante` (PRIMAIRE / SECONDAIRE / DANGER) |
| `CartePanel` | carte blanche arrondie | `JPanel` dont seul `paintComponent` change |
| `PanneauImage` | bannière photo + dégradé + titre | `GradientPaint`, `clip()` arrondi, `drawString` |
| `ModeleTable<T>` | **modèle de tableau générique** | `extends AbstractTableModel` ; `getRowCount`, `getColumnCount`, `getColumnName`, `getValueAt` ; `setLignes()` appelle `fireTableDataChanged()` |
| `util.ConvertisseurLigne<T>` | interface générique à 1 méthode | `Object[] convertir(T)` → implémentée par des **lambdas** `a -> new Object[]{...}` |
| `Rafraichissable` | interface | `rafraichir()` : chaque page recharge ses données quand on l'ouvre (polymorphisme) |
| `Messages` | boîtes `JOptionPane` | `info`, `avertissement`, `erreurSQL` (affiche + journalise), `confirmer` (`showConfirmDialog` → `YES_OPTION`) |
| `DialogueFormulaire` | **classe abstraite** de tous les formulaires | `JDialog` **modal** ; en-tête sombre ; grille `GridLayout(0, 2)` ; `ajouterChamp()` ; méthode abstraite `enregistrer()` ; `actionPerformed` fait **try / catch ValidationException / catch RegleMetierException / catch SQLException** : c'est le patron « méthode modèle » |
| `SplashScreen` | écran de démarrage | `JWindow` (sans barre de titre) + `javax.swing.Timer` qui appelle `actionPerformed` toutes les 20 ms ; à 40 %, test réel de la connexion ; à 100 %, ouverture de `MainFrame` |
| `MainFrame` | fenêtre principale | barre latérale en `BoxLayout`, pages en **`CardLayout`**, `JMenuBar` avec mnémoniques (Alt+F) et raccourcis (Ctrl+1…, F5, Ctrl+Q), barre d'état ; `ajouterPage()` ; `afficherPage()` (appelle `rafraichir()` si la page est `Rafraichissable`) ; `quitter()` avec confirmation ; classe interne `BoutonNavigation` |
| `FitClubApp` | `main` | `SwingUtilities.invokeLater(() -> ...)` : Swing s'utilise sur son propre thread |

**Les 3 façons d'écrire un écouteur (comme dans le cours) sont toutes présentes dans `MainFrame` :**
- une classe anonyme : `miActualiser.addActionListener(new ActionListener() { ... })` ;
- une lambda : `bouton.addActionListener(e -> afficherPage(cle))` ;
- la fenêtre elle-même : `miQuitter.addActionListener(this)` + `actionPerformed` + `getActionCommand()`.

### Le CRUD des adhérents

| Classe | Fonctions |
|---|---|
| `AdherentDAO implements Dao<Adherent>` | `ajouter` (vérifie l'email unique, génère le numéro, `INSERT` avec `RETURN_GENERATED_KEYS`) · `modifier` · `supprimer` · `trouverParId` · `trouverTous` · `rechercher(motCle)` (4 × `LIKE ?`) · `trouverActifs` · `genererNumero()` (`MAX(CAST(SUBSTRING...))`) · `verifierEmailUnique` (**règle métier**) · `remplirParametres` · `lire(rs, prefixe)` **static**, réutilisée par les jointures des autres DAO avec le préfixe `a_` |
| `AdherentDialog extends DialogueFormulaire` | champs + `JRadioButton` dans un `ButtonGroup` ; `enregistrer()` : `Validateur` → objet → DAO |
| `AdherentPanel` | tableau + recherche instantanée (**`KeyListener`** via `KeyAdapter.keyReleased`) + filtre d'état (lambda) + double-clic (**`MouseListener`** via `MouseAdapter`) ; `filtrer()`, `selection()`, `ajouter()`, `modifier()`, `supprimer()` ; `actionPerformed` aiguille selon `getSource()` |

### Test de fin de sprint
1. Ajouter un adhérent → il apparaît avec le numéro ADH-0013.
2. Saisir l'email d'un autre adhérent → message « déjà utilisé ».
3. Taper « ben » dans la recherche → la liste se filtre à chaque touche.

```bash
git add -A
git commit -m "Sprint 2 : socle graphique (thème, splash, navigation CardLayout) + CRUD adhérents"
git tag sprint-2
```

---

## 4. Sprint 3 : abonnements

**User stories :** « Je veux vendre un abonnement mensuel, trimestriel ou annuel sans calculer la date de fin à la main » · « je ne veux pas vendre deux abonnements qui se chevauchent » · « je veux renouveler et résilier ».

| Classe | Fonctions |
|---|---|
| `TypeAbonnementDAO` | `trouverTous()` |
| `AbonnementDAO` | `SELECT_BASE` avec **2 jointures** · `trouverTous`, `rechercher`, `trouverParId`, `expirantDans(jours)` (`BETWEEN CURDATE() AND DATE_ADD(...)`) · **`creer()` = TRANSACTION** · `renouveler()` · **`resilier()` = TRANSACTION** · `aAbonnementValide(cnx, idAdherent, jour)` **static**, réutilisée par l'inscription aux séances · `verifierChevauchement()` |
| `AbonnementDialog` | listes typées `JComboBox<Adherent>` / `JComboBox<TypeAbonnement>` ; **`ItemListener`** (`getStateChange() == SELECTED`) + `KeyListener` → `majApercu()` affiche la date de fin et le tarif en direct |
| `AbonnementPanel` | tableau avec état calculé et coloré, filtre, boutons Nouveau / Renouveler / Résilier |

### Comment se passe la transaction de `creer()`
```
connexion.setAutoCommit(false)        ← début de la transaction
  1. verifierChevauchement()          ← SELECT : début1 <= fin2 ET fin1 >= début2 ?
  2. INSERT INTO abonnement
  3. UPDATE adherent SET etat='ACTIF' WHERE etat='INACTIF'   (réactivation)
connexion.commit()                    ← tout est validé d'un coup
catch (SQLException | RegleMetierException e)  ← MULTI-CATCH
  rollback() puis throw e             ← rien n'est enregistré
finally  close()
```
Analogie : un virement bancaire. On ne débite pas un compte sans créditer l'autre : c'est tout ou rien.

**Règles métier du sprint :** date de fin automatique, pas de chevauchement, adhérent suspendu refusé, date de début au plus 30 jours dans le passé, renouvellement le lendemain de la fin, résiliation qui passe l'adhérent en INACTIF s'il n'a plus aucun abonnement valable.

### Test de fin de sprint
- Nouvel abonnement pour **Sarra Gharbi** → refus « Chevauchement… ».
- Renouveler **Mehdi Jlassi** → nouvel abonnement « À venir » qui commence le lendemain de la fin du précédent.
- Nouvel abonnement pour **Aziz Dridi** (inactif) → il redevient actif.

```bash
git add -A
git commit -m "Sprint 3 : abonnements (date de fin auto, chevauchements, renouvellement, résiliation en transaction)"
git tag sprint-3
```

---

## 5. Sprint 4 : activités, coachs, séances, présences

**User stories :** « Je veux un catalogue d'activités avec photos » · « je veux affecter un coach à une activité » · « je veux planifier des séances sans conflit de salle ou de coach » · « je veux inscrire un adhérent dans la limite des places, seulement si son abonnement est valide, et pointer sa présence ».

| Classe | Fonctions et notions |
|---|---|
| `CoachDAO` | CRUD + `rechercher` + `genererMatricule` ; `supprimer` **refusé** si le coach anime des séances (vérification des références) ; `lire(rs, prefixe)` renvoie `null` si le `LEFT JOIN` n'a pas trouvé de coach |
| `ActiviteDAO` | CRUD avec **LEFT JOIN coach** ; `setNull(7, Types.INTEGER)` quand il n'y a pas de coach ; `rechercher(motCle, type)` |
| `SeanceDAO` | 2 jointures + 2 **sous-requêtes** `COUNT` (inscrits, présents) ; `trouverParPeriode()` (switch expression) ; `verifierPlanification()` : pas de date passée et **détection des chevauchements d'horaires** (`ADDTIME(heure, SEC_TO_TIME(durée*60))`) pour la salle **et** pour le coach |
| `PresenceDAO` | **`inscrire()` = TRANSACTION** avec `SELECT … FOR UPDATE` (verrou contre deux inscriptions simultanées) et 5 règles dans l'ordre : séance passée, adhérent actif, abonnement valide à la date de la séance, doublon, capacité · `desinscrire` · `definirPresence` (interdit pour une séance future) |
| `CoachPanel` / `CoachDialog` | CRUD ; spécialité en `JComboBox` **éditable** ; colonne « Rôle » = `getRole()` (polymorphisme) |
| `ActivitePanel` | **cartes avec photo** en `GridLayout(0, 3)` ; classe **interne** `CarteActivite` (accède aux méthodes de la page) ; `PhotoActivite` (photo + badge du type) ; `GrilleDefilante implements Scrollable` (la grille suit la largeur de la fenêtre) ; types triés et sans doublon grâce à un **`TreeSet`** |
| `ActiviteDialog` | `JComboBox<Object>` qui mélange une String et des `Coach` → **`instanceof`** ; la liste des photos est lue dans le dossier avec `java.io.File.listFiles()` + `TreeSet` ; `RenduVignette` affiche une vignette de chaque photo |
| `SeancePanel` | **`JSplitPane`** planning \| inscrits ; `ListSelectionListener` sur le tableau ; inscription via `JOptionPane.showConfirmDialog` contenant une `JComboBox` ; `JProgressBar` de remplissage, rouge quand la séance est complète |
| `SeanceDialog` | choisir une activité présélectionne son coach (`ItemListener`) ; heures de 06:00 à 21:30 générées par une boucle |

### Test de fin de sprint
- Séances → « À venir » → Pilates Reformer (4/4) → Inscrire → refus « Séance complète ».
- Zumba d'aujourd'hui → Inscrire **Rania Sassi** → refus « pas d'abonnement valide ».
- Planifier une Zumba aujourd'hui à 18:30 en Salle B → refus « Chevauchement d'horaires : la salle est déjà occupée ».
- Coachs → supprimer Sami Hamdi → refus « ce coach anime N séance(s) ».

```bash
git add -A
git commit -m "Sprint 4 : activités (cartes photo), coachs, séances, inscriptions transactionnelles et présences"
git tag sprint-4
```

---

## 6. Sprint 5 : tableau de bord, statistiques, export, préférences

**User stories :** « En tant que gérante, je veux voir d'un coup d'œil l'activité du jour » · « je veux des statistiques par période » · « je veux exporter vers Excel » · « je veux que l'appli se rouvre comme je l'ai laissée ».

| Classe | Fonctions et notions |
|---|---|
| `StatsDAO` | compteurs `COUNT` ; répartitions **`GROUP BY` + jointures** : fréquentation par activité et par coach, taux de remplissage (sous-requête), recettes par type (`LEFT JOIN` + `SUM`), adhérents les plus actifs (`HAVING`) ; **méthode générique** `<V> Map<String, V> carte(sql, params, LecteurValeur<V>)`, appelée avec `rs -> rs.getInt(2)` ou `rs -> rs.getDouble(2)` ; résultats dans des **`LinkedHashMap`** (ordre du `ORDER BY` conservé) |
| `DashboardPanel` | bannière photo + 4 cartes KPI (`GridLayout(1, 4)`) + séances du jour + abonnements qui expirent + graphique ; méthode générique `tableau(ModeleTable<T>)` |
| `GraphiqueBarres` | graphique dessiné à la main (`Graphics2D`) ; reçoit une `Map<String, ? extends Number>` (**joker** de la généricité : Integer ou Double) |
| `StatsPanel` | 6 graphiques en `GridLayout(2, 3)` ; liste des périodes (7, 30, 90 jours, tout) ; export de tous les chiffres |
| `util.ExportCSV` | **méthode générique** `<T> exporter(File, entêtes, List<T>, ConvertisseurLigne<T>)` ; `PrintWriter(new FileWriter(f, UTF_8))` ; BOM pour Excel ; séparateur `;` ; échappement des guillemets |
| `ui.ExportUI` | **`JFileChooser.showSaveDialog`** + filtre `.csv` + confirmation avant d'écraser |
| `util.PreferencesApp` | **sérialisation** : `implements Serializable`, `serialVersionUID`, `ObjectOutputStream.writeObject(this)` à la fermeture, `ObjectInputStream.readObject()` + cast au démarrage ; mémorise la dernière page, la taille de la fenêtre et le dossier d'export |

Boutons **Exporter** ajoutés aux pages Adhérents et Abonnements : ils exportent les lignes **affichées**, donc filtrées.
`MainFrame` rouvre la dernière page et sauvegarde les préférences dans `quitter()`.

```bash
git add -A
git commit -m "Sprint 5 : tableau de bord, statistiques (GROUP BY), export CSV, préférences sérialisées"
git tag sprint-5
```

---

## 7. Où trouver chaque notion du cours (pour l'oral)

| Chapitre | Notion | Où dans le projet |
|---|---|---|
| 0 | classe abstraite / méthode abstraite | `Personne.getRole()`, `DialogueFormulaire.enregistrer()` |
| 0 | héritage, `super` | `Adherent`/`Coach extends Personne`, tous les `*Dialog extends DialogueFormulaire` |
| 0 | polymorphisme / redéfinition | `getRole()`, `toString()`, `paintComponent()`, `rafraichir()` |
| 0 | interface | `Dao<T>`, `Rafraichissable`, `ConvertisseurLigne<T>`, `Serializable`, `Scrollable` |
| 0 | static | `Validateur`, `DatabaseManager`, `AdherentDAO.lire()`, constantes de `Theme` |
| 1 | exception perso + `throw` / `throws` | `ValidationException`, `RegleMetierException`, `Validateur` |
| 1 | try / catch multiples / finally / multi-catch | `DialogueFormulaire.actionPerformed`, `AbonnementDAO.creer()` |
| 1 | conversion d'une exception technique en message clair | `Validateur.entierPositif()` (`NumberFormatException`) |
| 2 | classe / interface / méthode **génériques** | `ModeleTable<T>`, `Dao<T>`, `ExportCSV.exporter<T>`, `StatsDAO.carte<V>` |
| 2 | joker `? extends` | `GraphiqueBarres.setDonnees(Map<String, ? extends Number>)` |
| 2 | ArrayList, HashMap, LinkedHashMap, TreeSet, Set.of | DAO, `Images` (cache), `MainFrame` (pages), `StatsDAO`, `ActivitePanel` |
| 3 | `BufferedReader` / `FileReader` | `ConfigLoader` |
| 3 | `BufferedWriter` / `FileWriter` (ajout) | `Journal` |
| 3 | `PrintWriter` | `ExportCSV` |
| 3 | flux d'octets (images) | `Images` (`ImageIO.read`) |
| 3 | **sérialisation** Object streams | `PreferencesApp` |
| 3 | `java.nio.file` / `File` | `Journal` (`Files.createDirectories`), `ActiviteDialog` (`listFiles`) |
| 4 | JFrame, JDialog, JWindow, JPanel | `MainFrame`, `DialogueFormulaire`, `SplashScreen` |
| 4 | BorderLayout, FlowLayout, GridLayout, CardLayout, BoxLayout | partout ; `CardLayout` = navigation |
| 4 | JMenuBar, mnémonique, accélérateur | `MainFrame.construireBarreMenus()` |
| 4 | ActionListener (3 formes), MouseListener, KeyListener, ItemListener | `MainFrame`, `BoutonStyle`, `AdherentPanel`, `AbonnementDialog` |
| 4 | JOptionPane (message, confirm, composant) | `Messages`, `SeancePanel.inscrire()` |
| 4 | JFileChooser | `ExportUI` |
| 4 | JTable, JComboBox, JRadioButton + ButtonGroup, JProgressBar, JSplitPane, JScrollPane | pages et formulaires |
| 5 | DriverManager, Connection, PreparedStatement, ResultSet | tous les DAO |
| 5 | patron DAO + architecture en couches | packages `model` / `dao` / `ui` / `util` |
| 5 | jointures, GROUP BY, sous-requêtes | `AbonnementDAO`, `SeanceDAO`, `StatsDAO` |
| 5 | transactions commit / rollback | `AbonnementDAO.creer/resilier`, `PresenceDAO.inscrire` |

---

## 8. Scénario de démo orale (10 minutes environ)

1. **Démarrage** : écran de démarrage, test de la connexion, puis tableau de bord (KPI, séances du jour, alertes d'expiration).
2. **Adhérents** : recherche instantanée, ajout d'un adhérent, essai avec un email en double (refus).
3. **Abonnements** : vente pour Sarra (refus pour chevauchement), renouvellement de Mehdi (date calculée), export CSV.
4. **Activités** : cartes photo, modification avec affectation d'un coach.
5. **Séances** : Pilates complet (refus), Rania avec un abonnement expiré (refus), inscription valide, pointage de présence, planification en conflit de salle (refus).
6. **Statistiques** : changement de période, export.
7. **Persistance** : fermer l'application, la relancer → les données sont toujours là et la dernière page s'ouvre.
8. **Code** : montrer `Dao<T>`, `ModeleTable<T>`, la transaction de `PresenceDAO.inscrire()`, et `DialogueFormulaire` (classe abstraite + try/catch).

---

## 9. Mettre de vraies photos

Les visuels fournis dans `resources/images/` sont des illustrations de remplacement. Pour des photos réelles :
1. Télécharge des photos libres de droits (par exemple sur Unsplash ou Pexels : « gym », « yoga class », « boxing »…).
2. Renomme-les **exactement** : `hero.jpg` (écran de démarrage), `banniere.jpg` (tableau de bord), `musculation.jpg`, `cardio.jpg`, `yoga.jpg`, `boxe.jpg`, `crossfit.jpg`, `zumba.jpg`, `pilates.jpg`, `defaut.jpg`.
3. Dépose-les dans `resources/images/`. Les `.jpg` sont chargés **avant** les `.png`, donc ils remplacent les illustrations sans toucher au code.
4. Format conseillé : paysage, au moins 1280 px de large pour `hero` et `banniere`, et 640 px pour les activités.