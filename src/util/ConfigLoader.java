package util;


import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

import java.util.HashMap;
import java.util.Map;

public final class ConfigLoader {

    
    private static final String FICHIER = "config/db.properties";

    
    private static Map<String, String> proprietes = null;

    
    private ConfigLoader() { }

    
    private static void charger() {
        
        proprietes = new HashMap<>();
        
        try (BufferedReader lecteur = new BufferedReader(new FileReader(FICHIER))) {
            
            String ligne;
            
            while ((ligne = lecteur.readLine()) != null) {
                
                ligne = ligne.trim();
                
                if (ligne.isEmpty() || ligne.startsWith("#")) {
                    
                    continue;
                }
                
                int position = ligne.indexOf('=');
                
                if (position < 0) {
                    
                    continue;
                }
                
                String cle = ligne.substring(0, position).trim();
                
                String valeur = ligne.substring(position + 1).trim();
                
                proprietes.put(cle, valeur);
            }
        } catch (IOException e) {
            
            Journal.erreur("Fichier de configuration introuvable, valeurs par défaut utilisées", e);
        }
    }

    
    public static String get(String cle, String parDefaut) {
        
        if (proprietes == null) {
            
            charger();
        }
       
        return proprietes.getOrDefault(cle, parDefaut);
    }
}