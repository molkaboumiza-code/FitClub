package util;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public final class DatabaseManager {

    
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    
    private static final String URL = "jdbc:mysql://"
            + ConfigLoader.get("db.hote", "localhost") + ":"
            + ConfigLoader.get("db.port", "3306") + "/"
            + ConfigLoader.get("db.base", "fitclub")
            + "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
   
    private static final String UTILISATEUR = ConfigLoader.get("db.utilisateur", "root");
    
    private static final String MOT_DE_PASSE = ConfigLoader.get("db.motdepasse", "");

   
    private DatabaseManager() { }

   
    public static Connection getConnection() throws SQLException {
        
        try {
            
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
           
            throw new SQLException("Pilote MySQL introuvable : ajoute mysql-connector-j.jar au Build Path.", e);
        }
    
        return DriverManager.getConnection(URL, UTILISATEUR, MOT_DE_PASSE);
    }

    
    public static boolean testerConnexion() {
        
        try (Connection connexion = getConnection()) {
            
            boolean ok = connexion.isValid(2);
            
            Journal.info("Connexion MySQL réussie : " + URL);
            
            return ok;
        } catch (SQLException e) {
            
            Journal.erreur("Connexion MySQL impossible", e);
            
            return false;
        }
    }

    
    public static void annuler(Connection connexion) {
        
        if (connexion == null) {
            
            return;
        }
        
        try {
            
            connexion.rollback();
        } catch (SQLException e) {
            
            Journal.erreur("Echec du rollback", e);
        }
    }
}