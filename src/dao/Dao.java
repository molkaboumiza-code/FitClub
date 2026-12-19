package dao;


import java.sql.SQLException;
import java.util.List;
import util.RegleMetierException;


public interface Dao<T> {

    
    void ajouter(T objet) throws SQLException, RegleMetierException;

    
    void modifier(T objet) throws SQLException, RegleMetierException;

    
    void supprimer(int id) throws SQLException, RegleMetierException;

    
    T trouverParId(int id) throws SQLException;

    
    List<T> trouverTous() throws SQLException;
}