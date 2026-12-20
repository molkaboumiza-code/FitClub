package dao;

// JDBC
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.TypeAbonnement;
import util.DatabaseManager;

/**
 * DAO des types d'abonnement (table de référence en lecture seule dans l'application).
 */
public class TypeAbonnementDAO {

    // Tous les types, du plus court au plus long
    public List<TypeAbonnement> trouverTous() throws SQLException {
        // Requête de lecture
        String sql = "SELECT id, libelle, duree_mois, tarif FROM type_abonnement ORDER BY duree_mois";
        // Liste résultat
        List<TypeAbonnement> liste = new ArrayList<>();
        // Connexion + requête + résultat, fermés automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql);
             // Exécute le SELECT et récupère le résultat
             ResultSet rs = ps.executeQuery()) {
            // Une ligne = un type
            while (rs.next()) {
                // Construit l'objet à partir de la ligne et l'ajoute à la liste
                liste.add(new TypeAbonnement(rs.getInt("id"), rs.getString("libelle"),
                        rs.getInt("duree_mois"), rs.getDouble("tarif")));
            }
        }
        // Renvoie la liste
        return liste;
    }
}