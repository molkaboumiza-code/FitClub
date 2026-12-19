package util;


import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


public final class Journal {


    private static final String DOSSIER = "logs";
   
    private static final String FICHIER = DOSSIER + "/fitclub.log";
    
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    
    private Journal() { }

    
    public static void info(String message) {
        
        ecrire("INFO", message);
    }

    
    public static void erreur(String message, Exception e) {
        
        String detail = (e == null) ? "" : " -> " + e.getMessage();
        
        ecrire("ERREUR", message + detail);
    }

   
    private static void ecrire(String niveau, String message) {
        
        try {
            
            Files.createDirectories(Path.of(DOSSIER));
            
            try (BufferedWriter ecrivain = new BufferedWriter(new FileWriter(FICHIER, true))) {
                
                ecrivain.write("[" + LocalDateTime.now().format(FORMAT) + "] " + niveau + " : " + message);
                
                ecrivain.newLine();
            }
        } catch (IOException e) {
            
            System.err.println("Impossible d'écrire dans le journal : " + e.getMessage());
        }
    }
}