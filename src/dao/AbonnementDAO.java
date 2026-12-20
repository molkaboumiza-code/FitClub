package dao;

// JDBC
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
// Dates
import java.time.LocalDate;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.Abonnement;
import model.Adherent;
import model.EtatAdherent;
import model.StatutAbonnement;
import model.TypeAbonnement;
import util.DatabaseManager;
import util.Journal;
import util.RegleMetierException;
import util.Validateur;

/**
 * DAO des abonnements.
 * Règles métier gérées ici :
 *  - la date de fin est calculée automatiquement à partir du type ;
 *  - deux abonnements ACTIFS d'un même adhérent ne peuvent pas se chevaucher ;
 *  - un adhérent suspendu ne peut pas acheter d'abonnement ;
 *  - création, renouvellement et résiliation sont des TRANSACTIONS (tout ou rien).
 */
public class AbonnementDAO {

    // Nombre maximum de jours dans le passé pour la date de début (pas d'antidatage abusif)
    private static final int RETRO_MAX_JOURS = 30;

    // SELECT commun avec DEUX JOINTURES : abonnement -> adherent et abonnement -> type_abonnement
    private static final String SELECT_BASE = "SELECT ab.id, ab.date_debut, ab.date_fin, ab.tarif, ab.statut, "
            + "t.id AS t_id, t.libelle AS t_libelle, t.duree_mois AS t_duree, t.tarif AS t_tarif, "
            + AdherentDAO.COLONNES_JOINTURE + " "
            + "FROM abonnement ab "
            + "JOIN adherent a ON a.id = ab.id_adherent "
            + "JOIN type_abonnement t ON t.id = ab.id_type ";

    // ======================= LECTURE =======================

    // Tous les abonnements, les plus récents d'abord
    public List<Abonnement> trouverTous() throws SQLException {
        // Pas de paramètre
        return executerListe(SELECT_BASE + "ORDER BY ab.date_fin DESC", null);
    }

    // Recherche par nom, prénom ou numéro de l'adhérent
    public List<Abonnement> rechercher(String motCle) throws SQLException {
        // Trois LIKE sur les colonnes de l'adhérent
        String sql = SELECT_BASE + "WHERE a.nom LIKE ? OR a.prenom LIKE ? OR a.numero LIKE ? ORDER BY ab.date_fin DESC";
        // Le même motif pour les trois ?
        String motif = "%" + motCle + "%";
        // Le même motif pour les 3 ?
        return executerListe(sql, new Object[]{motif, motif, motif});
    }

    // Un abonnement par son id (ou null)
    public Abonnement trouverParId(int id) throws SQLException {
        // Liste d'au plus un élément
        List<Abonnement> liste = executerListe(SELECT_BASE + "WHERE ab.id = ?", new Object[]{id});
        // Premier élément ou null
        return liste.isEmpty() ? null : liste.get(0);
    }

    // Abonnements actifs qui se terminent dans les « jours » prochains jours (tableau de bord)
    public List<Abonnement> expirantDans(int jours) throws SQLException {
        // BETWEEN aujourd'hui ET aujourd'hui + jours
        String sql = SELECT_BASE + "WHERE ab.statut = 'ACTIF' "
                + "AND ab.date_fin BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL ? DAY) ORDER BY ab.date_fin";
        // Un seul paramètre : le nombre de jours
        return executerListe(sql, new Object[]{jours});
    }

    // ======================= CREATION (TRANSACTION) =======================

    // Crée un abonnement ; renvoie l'objet créé avec sa date de fin calculée
    public Abonnement creer(Adherent adherent, TypeAbonnement type, LocalDate debut)
            throws SQLException, RegleMetierException {
        // Règles simples vérifiées avant d'ouvrir la connexion
        if (adherent.getEtat() == EtatAdherent.SUSPENDU) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException(adherent.getNomComplet()
                    + " est suspendu(e) : réactive l'adhérent avant de lui vendre un abonnement.");
        }
        // Pas plus de 30 jours dans le passé
        if (debut.isBefore(LocalDate.now().minusDays(RETRO_MAX_JOURS))) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("La date de début ne peut pas remonter à plus de "
                    + RETRO_MAX_JOURS + " jours.");
        }
        // REGLE : calcul automatique de la date de fin
        LocalDate fin = type.calculerDateFin(debut);
        // Objet à enregistrer (le tarif est copié depuis le type)
        Abonnement abonnement = new Abonnement(0, adherent, type, debut, fin, type.getTarif(), StatutAbonnement.ACTIF);

        // Connexion déclarée hors du try pour pouvoir faire rollback dans le catch
        Connection connexion = null;
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Ouverture de la connexion
            connexion = DatabaseManager.getConnection();
            // DEBUT DE TRANSACTION : les requêtes ne sont validées qu'au commit()
            connexion.setAutoCommit(false);
            // 1) REGLE : pas de chevauchement avec un autre abonnement actif
            verifierChevauchement(connexion, adherent.getId(), debut, fin);
            // 2) Insertion de l'abonnement
            String sql = "INSERT INTO abonnement (id_adherent, id_type, date_debut, date_fin, tarif, statut) "
                    + "VALUES (?, ?, ?, ?, ?, 'ACTIF')";
            // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
            try (PreparedStatement ps = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                // Remplace le 1er ? de la requête par id
                ps.setInt(1, adherent.getId());
                // Remplace le 2e ? de la requête par id
                ps.setInt(2, type.getId());
                // 3e ? : la date debut, convertie de LocalDate en java.sql.Date
                ps.setDate(3, Date.valueOf(debut));
                // 4e ? : la date fin, convertie de LocalDate en java.sql.Date
                ps.setDate(4, Date.valueOf(fin));
                // Remplace le 5e ? de la requête par tarif
                ps.setDouble(5, type.getTarif());
                // Exécute la requête (INSERT / UPDATE / DELETE)
                ps.executeUpdate();
                // Récupère l'id généré
                try (ResultSet cles = ps.getGeneratedKeys()) {
                    // S'il y a une ligne dans le résultat
                    if (cles.next()) {
                        // Donne à abonnement l'id généré par MySQL
                        abonnement.setId(cles.getInt(1));
                    }
                }
            }
            // 3) Un adhérent INACTIF qui achète un abonnement redevient ACTIF
            try (PreparedStatement ps = connexion.prepareStatement(
                    "UPDATE adherent SET etat = 'ACTIF' WHERE id = ? AND etat = 'INACTIF'")) {
                // Remplace le 1er ? de la requête par id
                ps.setInt(1, adherent.getId());
                // Exécute la requête (INSERT / UPDATE / DELETE)
                ps.executeUpdate();
            }
            // Tout s'est bien passé : on VALIDE les 2 (ou 3) requêtes d'un coup
            connexion.commit();
            // Trace
            Journal.info("Abonnement créé pour " + adherent.getNumero() + " jusqu'au " + fin);
            // Renvoie l'abonnement
            return abonnement;
        } catch (SQLException | RegleMetierException e) {
            // MULTI-CATCH : quelle que soit l'erreur, on ANNULE tout ce qui a été fait
            DatabaseManager.annuler(connexion);
            // Puis on relance l'exception pour que l'interface l'affiche
            throw e;
        } finally {
            // finally : exécuté dans TOUS les cas -> on ferme la connexion
            fermer(connexion);
        }
    }

    // Renouvelle : nouvel abonnement du même type, qui commence le lendemain de la fin (ou aujourd'hui si expiré)
    public Abonnement renouveler(int idAbonnement) throws SQLException, RegleMetierException {
        // Charge l'abonnement d'origine
        Abonnement ancien = trouverParId(idAbonnement);
        // Introuvable
        if (ancien == null) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Abonnement introuvable.");
        }
        // On ne renouvelle pas un abonnement résilié
        if (ancien.getStatut() == StatutAbonnement.RESILIE) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Un abonnement résilié ne peut pas être renouvelé : crée un nouvel abonnement.");
        }
        // Lendemain de la fin
        LocalDate debut = ancien.getDateFin().plusDays(1);
        // Si l'abonnement est déjà expiré, le nouveau commence aujourd'hui
        if (debut.isBefore(LocalDate.now())) {
            // Abonnement expiré : le nouveau commence aujourd'hui
            debut = LocalDate.now();
        }
        // Réutilise la création : toutes les règles (chevauchement...) s'appliquent
        return creer(ancien.getAdherent(), ancien.getType(), debut);
    }

    // ======================= RESILIATION (TRANSACTION) =======================

    // Résilie un abonnement ; si l'adhérent n'a plus aucun abonnement valable, il passe INACTIF
    public void resilier(int idAbonnement) throws SQLException, RegleMetierException {
        // Charge l'abonnement
        Abonnement abonnement = trouverParId(idAbonnement);
        // Contrôles
        if (abonnement == null) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Abonnement introuvable.");
        }
        // Déjà résilié
        if (abonnement.getStatut() == StatutAbonnement.RESILIE) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Cet abonnement est déjà résilié.");
        }
        // Date de fin déjà dépassée
        if (abonnement.getDateFin().isBefore(LocalDate.now())) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Cet abonnement est déjà expiré : inutile de le résilier.");
        }
        // Transaction
        Connection connexion = null;
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Ouvre la connexion (gardée dans une variable pour le rollback et le finally)
            connexion = DatabaseManager.getConnection();
            // DEBUT DE TRANSACTION : plus de validation automatique après chaque requête
            connexion.setAutoCommit(false);
            // 1) Passe le statut à RESILIE
            try (PreparedStatement ps = connexion.prepareStatement(
                    "UPDATE abonnement SET statut = 'RESILIE' WHERE id = ?")) {
                // Remplace le 1er ? de la requête par idAbonnement
                ps.setInt(1, idAbonnement);
                // Exécute la requête (INSERT / UPDATE / DELETE)
                ps.executeUpdate();
            }
            // 2) Reste-t-il un abonnement actif, en cours ou futur ?
            boolean resteValide;
            // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
            try (PreparedStatement ps = connexion.prepareStatement(
                    "SELECT COUNT(*) FROM abonnement WHERE id_adherent = ? AND statut = 'ACTIF' AND date_fin >= CURDATE()")) {
                // Remplace le 1er ? de la requête par l'id de adherent
                ps.setInt(1, abonnement.getAdherent().getId());
                // Exécute le SELECT ; le ResultSet sera fermé automatiquement
                try (ResultSet rs = ps.executeQuery()) {
                    // Place le curseur sur la première (et unique) ligne du résultat
                    rs.next();
                    // Vrai s'il reste au moins un abonnement valable
                    resteValide = rs.getInt(1) > 0;
                }
            }
            // 3) Sinon l'adhérent devient INACTIF (sauf s'il est suspendu : on ne touche pas)
            if (!resteValide) {
                // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
                try (PreparedStatement ps = connexion.prepareStatement(
                        "UPDATE adherent SET etat = 'INACTIF' WHERE id = ? AND etat = 'ACTIF'")) {
                    // Remplace le 1er ? de la requête par l'id de adherent
                    ps.setInt(1, abonnement.getAdherent().getId());
                    // Exécute la requête (INSERT / UPDATE / DELETE)
                    ps.executeUpdate();
                }
            }
            // Validation de la transaction
            connexion.commit();
            // Ecrit l'événement dans logs/fitclub.log
            Journal.info("Abonnement " + idAbonnement + " résilié");
        } catch (SQLException e) {
            // Annulation en cas d'erreur
            DatabaseManager.annuler(connexion);
            // Relance l'exception vers l'appelant (l'interface affichera le message)
            throw e;
        } finally {
            // Fermeture dans tous les cas
            fermer(connexion);
        }
    }

    // ======================= REGLES PARTAGEES =======================

    // L'adhérent a-t-il un abonnement qui couvre ce jour ? (utilisé par l'inscription aux séances)
    public static boolean aAbonnementValide(Connection connexion, int idAdherent, LocalDate jour) throws SQLException {
        // Abonnement ACTIF dont la période contient le jour
        String sql = "SELECT COUNT(*) FROM abonnement WHERE id_adherent = ? AND statut = 'ACTIF' "
                + "AND date_debut <= ? AND date_fin >= ?";
        // On utilise la connexion de l'appelant (pour rester dans SA transaction)
        try (PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par idAdherent
            ps.setInt(1, idAdherent);
            // 2e ? : la date jour, convertie de LocalDate en java.sql.Date
            ps.setDate(2, Date.valueOf(jour));
            // 3e ? : la date jour, convertie de LocalDate en java.sql.Date
            ps.setDate(3, Date.valueOf(jour));
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Place le curseur sur la première (et unique) ligne du résultat
                rs.next();
                // Renvoie la valeur de la 1re colonne (vrai si au moins un)
                return rs.getInt(1) > 0;
            }
        }
    }

    // REGLE : lève une exception si un abonnement actif chevauche la période [debut ; fin]
    private void verifierChevauchement(Connection connexion, int idAdherent, LocalDate debut, LocalDate fin)
            throws SQLException, RegleMetierException {
        // Deux périodes se chevauchent si : debut1 <= fin2 ET fin1 >= debut2
        String sql = "SELECT date_debut, date_fin FROM abonnement WHERE id_adherent = ? AND statut = 'ACTIF' "
                + "AND date_debut <= ? AND date_fin >= ? LIMIT 1";
        // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
        try (PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par idAdherent
            ps.setInt(1, idAdherent);
            // 2e ? : la date fin, convertie de LocalDate en java.sql.Date
            ps.setDate(2, Date.valueOf(fin));
            // 3e ? : la date debut, convertie de LocalDate en java.sql.Date
            ps.setDate(3, Date.valueOf(debut));
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Une ligne trouvée = conflit
                if (rs.next()) {
                    // Lance une exception métier : la suite de la méthode n'est pas exécutée
                    throw new RegleMetierException("Chevauchement : cet adhérent a déjà un abonnement actif du "
                            + Validateur.formater(rs.getDate(1).toLocalDate()) + " au "
                            + Validateur.formater(rs.getDate(2).toLocalDate()) + ".");
                }
            }
        }
    }

    // ======================= OUTILS PRIVES =======================

    // Exécute un SELECT (avec ou sans paramètres) et transforme chaque ligne en Abonnement
    private List<Abonnement> executerListe(String sql, Object[] parametres) throws SQLException {
        // Liste résultat
        List<Abonnement> liste = new ArrayList<>();
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // setObject choisit le bon type JDBC selon la valeur (String, Integer...)
            if (parametres != null) {
                // Boucle sur chaque paramètre
                for (int i = 0; i < parametres.length; i++) {
                    // Remplit le ? n° i+1 (les ? sont numérotés à partir de 1) ; setObject choisit le type JDBC
                    ps.setObject(i + 1, parametres[i]);
                }
            }
            // Exécution et parcours
            try (ResultSet rs = ps.executeQuery()) {
                // Parcourt chaque ligne du résultat (next() renvoie false à la fin)
                while (rs.next()) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    liste.add(lire(rs));
                }
            }
        }
        // Renvoie la liste construite
        return liste;
    }

    // Construit un Abonnement (avec son Adherent et son TypeAbonnement) depuis la ligne courante
    private Abonnement lire(ResultSet rs) throws SQLException {
        // Objet type à partir des colonnes renommées t_...
        TypeAbonnement type = new TypeAbonnement(rs.getInt("t_id"), rs.getString("t_libelle"),
                rs.getInt("t_duree"), rs.getDouble("t_tarif"));
        // Objet adhérent : on réutilise la méthode statique d'AdherentDAO avec le préfixe a_
        Adherent adherent = AdherentDAO.lire(rs, "a_");
        // Abonnement complet
        return new Abonnement(rs.getInt("id"), adherent, type,
                rs.getDate("date_debut").toLocalDate(), rs.getDate("date_fin").toLocalDate(),
                rs.getDouble("tarif"), StatutAbonnement.valueOf(rs.getString("statut")));
    }

    // Ferme une connexion ouverte « à la main » (hors try-with-resources)
    private static void fermer(Connection connexion) {
        if (connexion != null) {
            // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
            try {
                // Ferme la connexion
                connexion.close();
            } catch (SQLException e) {
                // Ecrit l'erreur dans logs/fitclub.log
                Journal.erreur("Fermeture de connexion", e);
            }
        }
    }
}