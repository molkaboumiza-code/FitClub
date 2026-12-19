package util;


import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;


 
public class TestConnexion {

    
    public static void main(String[] args) {
        
        try (Connection connexion = DatabaseManager.getConnection();
             
             Statement requete = connexion.createStatement();


             ResultSet resultat = requete.executeQuery("SELECT COUNT(*) FROM adherent")) {
            
            resultat.next();
            
            System.out.println("Connexion réussie ! Nombre d'adhérents : " + resultat.getInt(1));
        } catch (SQLException e) {
            
            System.out.println("Echec de la connexion : " + e.getMessage());
        }
    }
}