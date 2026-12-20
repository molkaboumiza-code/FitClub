package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement; 

import java.util.ArrayList;
import java.util.List;
import model.Adherent;
import model.EtatAdherent;
import util.DatabaseManager;
import util.RegleMetierException;


public class AdherentDAO implements Dao<Adherent> {
	private static final String COLONNES = "id, numero, nom, prenom, telephone, email, etat, date_inscription";
	
	public static final String COLONNES_JOINTURE = "a.id AS a_id, a.numero AS a_numero, a.nom AS a_nom, "
            + "a.prenom AS a_prenom, a.telephone AS a_telephone, a.email AS a_email, "
            + "a.etat AS a_etat, a.date_inscription AS a_date_inscription";
	
	@Override 
	public void ajouter(Adherent adherent) throws SQLException, RegleMetierException{
		verifierEmailUnique(adherent.getEmail(), 0);
		if (adherent.getNumero() == null || adherent.getNumero().isEmpty()) {
			adherent.setNumero(genererNumero());
			
		}
		String sql = "INSERT INTO adherent (numero, nom, prenom, telephone, email, etat, date_inscription) "
				+"VALUES (?,?,?,?,?,?,?)";
		try (Connection connexion = DatabaseManager.getConnection();
				 PreparedStatement ps = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
				 remplirParametres(ps, adherent);
				 ps.executeUpdate();
				 try (ResultSet cles = ps.getGeneratedKeys()) {
					 if (cles.next()) {
						 adherent.setId(cles.getInt(1));
				 }
			}
		}
	}
	
	@Override
	public void modifier(Adherent adherent) throws SQLException, RegleMetierException {
		verifierEmailUnique(adherent.getEmail(), adherent.getId());
		
		String sql = "UPDATE adherent SET numero = ?, nom = ?, prenom = ?, telephone = ?, email = ?, "
		        + "etat = ?, date_inscription = ? WHERE id = ?";
		try (Connection connexion = DatabaseManager.getConnection();
				PreparedStatement ps = connexion.prepareStatement(sql)) {
			     remplirParametres(ps, adherent);
			     ps.setInt(8, adherent.getId());
			     if (ps.executeUpdate() == 0) {
			    	 throw new RegleMetierException("Cet adhérent n'esxite plus.");
			     }
		}
	}
	
	@Override 
	public void supprimer(int id) throws SQLException, RegleMetierException {
		String sql = "DELETE FROM adherent Where id = ?";
		try (Connection connexion = DatabaseManager.getConnection();
			PreparedStatement ps = connexion.prepareStatement(sql)) {
			ps.setInt(1, id);
			if (ps.executeUpdate() == 0) {
				throw new RegleMetierException("Cet adhérent n'existe plus.");
				
			}
		}
				
	}
	
	@Override
	public Adherent trouverParId(int id) throws SQLException {
		String sql = "SELECT " + COLONNES + " FROM adherent WHERE id = ?";
		try (Connection connexion = DatabaseManager.getConnection();
				PreparedStatement ps = connexion.prepareStatement(sql)) {
			    ps.setInt(1, id);
			    try (ResultSet rs = ps.executeQuery()) {
			    	return rs.next() ? lire(rs, "") : null;
			    }
		}
	}
	
	@Override
    public List<Adherent> trouverTous() throws SQLException {
        
        return executerListe("SELECT " + COLONNES + " FROM adherent ORDER BY nom, prenom");
        
        
    }
	
	 public List<Adherent> rechercher(String motCle) throws SQLException {
		 String sql = "SELECT " + COLONNES + " FROM adherent "
	                + "WHERE nom LIKE ? OR prenom LIKE ? OR numero LIKE ? OR email LIKE ? ORDER BY nom, prenom";
		 String motif = "%" + motCle + "%";
		 List<Adherent> liste = new ArrayList<>();
		 try (Connection connexion = DatabaseManager.getConnection();
				 PreparedStatement ps = connexion.prepareStatement(sql)) {
			     for (int i = 1; i <= 4; i++) {
			    	 ps.setString(i, motif);
			     }
			     try (ResultSet rs = ps.executeQuery()) {
			    	 while (rs.next()) {
			    		 liste.add(lire(rs, ""));
			    	 }
			     }
		 }
		 return liste;
	 }
	 
	 public List<Adherent> trouverActifs() throws SQLException {
	 
	 
		 return executerListe("SELECT " + COLONNES + " FROM adherent WHERE etat = 'ACTIF' ORDER BY nom, prenom");
	 }
	 
	 public String genererNumero() throws SQLException {
		 String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(numero, 5) AS UNSIGNED)), 0) + 1 FROM adherent";
		 try (Connection connexion = DatabaseManager.getConnection();
				 Statement st = connexion.createStatement();
				 ResultSet rs = st.executeQuery(sql)) {
			     rs.next();
			     return String.format("ADH-%04d", rs.getInt(1));
	        }
	    }
	 private void verifierEmailUnique(String email, int idExclu) throws SQLException, RegleMetierException {
	       
	        String sql = "SELECT COUNT(*) FROM adherent WHERE email = ? AND id <> ?";
	        
	        try (Connection connexion = DatabaseManager.getConnection();
	             
	             PreparedStatement ps = connexion.prepareStatement(sql)) {
	            
	            ps.setString(1, email);
	            
	            ps.setInt(2, idExclu);
	            
	            try (ResultSet rs = ps.executeQuery()) {
	                
	                rs.next();
	                
	                if (rs.getInt(1) > 0) {
	                    
	                    throw new RegleMetierException("L'email « " + email + " » est déjà utilisé par un autre adhérent.");
	                }
	            }
	        }
	    }

	    
	    private void remplirParametres(PreparedStatement ps, Adherent a) throws SQLException {
	        
	        ps.setString(1, a.getNumero());
	        
	        ps.setString(2, a.getNom());
	        
	        ps.setString(3, a.getPrenom());
	        
	        ps.setString(4, a.getTelephone());
	        
	        ps.setString(5, a.getEmail());
	        
	        ps.setString(6, a.getEtat().name());
	        
	        ps.setDate(7, Date.valueOf(a.getDateInscription()));
	    }

	    
	    private List<Adherent> executerListe(String sql) throws SQLException {
	        
	        List<Adherent> liste = new ArrayList<>();
	        
	        try (Connection connexion = DatabaseManager.getConnection();
	             
	             PreparedStatement ps = connexion.prepareStatement(sql);
	             
	             ResultSet rs = ps.executeQuery()) {
	            
	            while (rs.next()) {
	                
	                liste.add(lire(rs, ""));
	            }
	        }
	        
	        return liste;
	    }

	    
	    public static Adherent lire(ResultSet rs, String prefixe) throws SQLException {
	        
	        return new Adherent(
	                rs.getInt(prefixe + "id"),
	                rs.getString(prefixe + "numero"),
	                rs.getString(prefixe + "nom"),
	                rs.getString(prefixe + "prenom"),
	                rs.getString(prefixe + "telephone"),
	                rs.getString(prefixe + "email"),
	               
	                EtatAdherent.valueOf(rs.getString(prefixe + "etat")),
	                
	                rs.getDate(prefixe + "date_inscription").toLocalDate());
	    
	
			 
			 
			 
		 }
	 }
	 