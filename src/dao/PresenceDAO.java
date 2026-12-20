package dao;

// JDBC
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
// Dates
import java.time.LocalDate;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.Adherent;
import model.Presence;
import util.DatabaseManager;
import util.Journal;
import util.RegleMetierException;
import util.Validateur;

/**
 * DAO des inscriptions / présences.
 * L'inscription est une TRANSACTION qui vérifie, dans l'ordre :
 * séance non passée, adhérent actif, abonnement valide à la date de la séance,
 * pas d'inscription en double, capacité non dépassée.
 */
public class PresenceDAO {

    // Liste des inscrits d'une séance (JOINTURE presence -> adherent)
    public List<Presence> trouverParSeance(int idSeance) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT p.id, p.id_seance, p.present, p.date_inscription, " + AdherentDAO.COLONNES_JOINTURE
                + " FROM presence p JOIN adherent a ON a.id = p.id_adherent WHERE p.id_seance = ? ORDER BY a.nom, a.prenom";
        // Liste vide qui recevra les résultats
        List<Presence> liste = new ArrayList<>();
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par idSeance
            ps.setInt(1, idSeance);
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Parcourt chaque ligne du résultat (next() renvoie false à la fin)
                while (rs.next()) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    liste.add(new Presence(rs.getInt("id"), rs.getInt("id_seance"), AdherentDAO.lire(rs, "a_"),
                            rs.getBoolean("present"), rs.getTimestamp("date_inscription").toLocalDateTime()));
                }
            }
        }
        // Renvoie la liste construite
        return liste;
    }

    // ======================= INSCRIPTION (TRANSACTION) =======================
    public void inscrire(int idSeance, Adherent adherent) throws SQLException, RegleMetierException {
        // Déclarée avant le try pour être visible dans catch et finally
        Connection connexion = null;
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Ouvre la connexion (gardée dans une variable pour le rollback et le finally)
            connexion = DatabaseManager.getConnection();
            // Début de transaction
            connexion.setAutoCommit(false);

            // 1) Lecture de la séance ; FOR UPDATE VERROUILLE la ligne jusqu'au commit :
            //    deux inscriptions simultanées ne peuvent pas dépasser la capacité
            int capacite;
            // Date de la séance
            LocalDate date;
            // Nom de l'activité (pour le message)
            String nomActivite;
            // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
            try (PreparedStatement ps = connexion.prepareStatement(
                    "SELECT act.capacite, act.nom, s.date_seance FROM seance s JOIN activite act ON act.id = s.id_activite "
                            + "WHERE s.id = ? FOR UPDATE")) {
                // Remplace le 1er ? de la requête par idSeance
                ps.setInt(1, idSeance);
                // Exécute le SELECT ; le ResultSet sera fermé automatiquement
                try (ResultSet rs = ps.executeQuery()) {
                    // Aucune ligne trouvée
                    if (!rs.next()) {
                        // Lance une exception métier : la suite de la méthode n'est pas exécutée
                        throw new RegleMetierException("Séance introuvable.");
                    }
                    // Lecture de la capacité
                    capacite = rs.getInt("capacite");
                    // Lecture du nom
                    nomActivite = rs.getString("nom");
                    // Lecture de la date
                    date = rs.getDate("date_seance").toLocalDate();
                }
            }
            // 2) Séance passée
            if (date.isBefore(LocalDate.now())) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Cette séance est déjà passée.");
            }
            // 3) Adhérent actif
            if (!adherent.estActif()) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException(adherent.getNomComplet() + " n'est pas actif (état : "
                        + adherent.getEtat().getLibelle() + ").");
            }
            // 4) Abonnement valide le jour de la séance (méthode partagée, même connexion = même transaction)
            if (!AbonnementDAO.aAbonnementValide(connexion, adherent.getId(), date)) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Inscription refusée : " + adherent.getNomComplet()
                        + " n'a pas d'abonnement valide le " + Validateur.formater(date) + " (expiré ou inexistant).");
            }
            // 5) Déjà inscrit ?  6) Nombre d'inscrits actuel
            int dejaInscrit;
            // Nombre d'inscrits actuel
            int inscrits;
            // Prépare une requête paramétrée sur la même connexion (fermée automatiquement)
            try (PreparedStatement ps = connexion.prepareStatement(
                    "SELECT SUM(id_adherent = ?), COUNT(*) FROM presence WHERE id_seance = ?")) {
                // Remplace le 1er ? de la requête par id
                ps.setInt(1, adherent.getId());
                // Remplace le 2e ? de la requête par idSeance
                ps.setInt(2, idSeance);
                // Exécute le SELECT ; le ResultSet sera fermé automatiquement
                try (ResultSet rs = ps.executeQuery()) {
                    // Place le curseur sur la première (et unique) ligne du résultat
                    rs.next();
                    // SUM renvoie NULL s'il n'y a aucune ligne : getInt renvoie alors 0
                    dejaInscrit = rs.getInt(1);
                    // Nombre total d'inscrits
                    inscrits = rs.getInt(2);
                }
            }
            // REGLE : pas d'inscription en double
            if (dejaInscrit > 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException(adherent.getNomComplet() + " est déjà inscrit(e) à cette séance.");
            }
            // REGLE : capacité atteinte
            if (inscrits >= capacite) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Séance complète : " + inscrits + "/" + capacite
                        + " places occupées pour " + nomActivite + ".");
            }
            // 7) Toutes les règles sont respectées : insertion
            try (PreparedStatement ps = connexion.prepareStatement(
                    "INSERT INTO presence (id_seance, id_adherent, present, date_inscription) VALUES (?, ?, FALSE, NOW())")) {
                // Remplace le 1er ? de la requête par idSeance
                ps.setInt(1, idSeance);
                // Remplace le 2e ? de la requête par id
                ps.setInt(2, adherent.getId());
                // Exécute la requête (INSERT / UPDATE / DELETE)
                ps.executeUpdate();
            }
            // Validation
            connexion.commit();
            // Ecrit l'événement dans logs/fitclub.log
            Journal.info(adherent.getNumero() + " inscrit à la séance " + idSeance);
        } catch (SQLException | RegleMetierException e) {
            // Annulation et relance
            DatabaseManager.annuler(connexion);
            // Relance l'exception vers l'appelant (l'interface affichera le message)
            throw e;
        } finally {
            // Fermeture de la connexion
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

    // Désinscription
    public void desinscrire(int idPresence) throws SQLException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement("DELETE FROM presence WHERE id = ?")) {
            // Remplace le 1er ? de la requête par idPresence
            ps.setInt(1, idPresence);
            // Exécute la requête (INSERT / UPDATE / DELETE)
            ps.executeUpdate();
        }
    }

    // Pointage présent / absent ; interdit pour une séance future
    public void definirPresence(int idPresence, boolean present, LocalDate dateSeance)
            throws SQLException, RegleMetierException {
        // Règle : on ne pointe pas quelqu'un pour une séance qui n'a pas encore eu lieu
        if (dateSeance.isAfter(LocalDate.now())) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("On ne peut pointer la présence qu'à partir du jour de la séance.");
        }
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement("UPDATE presence SET present = ? WHERE id = ?")) {
            // Remplace le 1er ? de la requête par present
            ps.setBoolean(1, present);
            // Remplace le 2e ? de la requête par idPresence
            ps.setInt(2, idPresence);
            // Exécute la requête (INSERT / UPDATE / DELETE)
            ps.executeUpdate();
        }
    }

    // Nombre d'inscriptions sur une date (utile aux statistiques)
    public int compterInscriptions(LocalDate date) throws SQLException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(
                     "SELECT COUNT(*) FROM presence p JOIN seance s ON s.id = p.id_seance WHERE s.date_seance = ?")) {
            // 1er ? : la date date, convertie de LocalDate en java.sql.Date
            ps.setDate(1, Date.valueOf(date));
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Place le curseur sur la première (et unique) ligne du résultat
                rs.next();
                // Renvoie la valeur de la 1re colonne
                return rs.getInt(1);
            }
        }
    }
}