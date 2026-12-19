package util;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;


public final class Validateur {

    
    public static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    
    private static final String REGEX_EMAIL = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";
    
    private static final String REGEX_TELEPHONE = "^[2-9]\\d{7}$";

    
    private Validateur() { }

    
    public static String texteObligatoire(String valeur, String champ) throws ValidationException {
        
        if (valeur == null || valeur.trim().isEmpty()) {
            
            throw new ValidationException("Le champ « " + champ + " » est obligatoire.");
        }
        
        return valeur.trim();
    }

    
    public static String email(String valeur) throws ValidationException {
        
        String email = texteObligatoire(valeur, "Email").toLowerCase();
        
        if (!email.matches(REGEX_EMAIL)) {
           
            throw new ValidationException("L'email « " + email + " » n'est pas valide (ex : nom@mail.tn).");
        }
        
        return email;
    }

    
    public static String telephone(String valeur) throws ValidationException {
        
        String tel = texteObligatoire(valeur, "Téléphone").replace(" ", "");
        
        if (!tel.matches(REGEX_TELEPHONE)) {
            
            throw new ValidationException("Le téléphone doit contenir 8 chiffres (ex : 22145678).");
        }
        
        return tel;
    }

    
    public static int entierPositif(String valeur, String champ) throws ValidationException {
        
        String texte = texteObligatoire(valeur, champ);
        
        int nombre;
        
        try {
            
            nombre = Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            
            throw new ValidationException("« " + champ + " » doit être un nombre entier.");
        }
        
        if (nombre <= 0) {
            
            throw new ValidationException("« " + champ + " » doit être supérieur à 0.");
        }
        
        return nombre;
    }

    
    public static double decimalPositif(String valeur, String champ) throws ValidationException {
        
        String texte = texteObligatoire(valeur, champ).replace(',', '.');
        
        double nombre;
        
        try {
            
            nombre = Double.parseDouble(texte);
        } catch (NumberFormatException e) {
            
            throw new ValidationException("« " + champ + " » doit être un nombre (ex : 12.50).");
        }
        
        if (nombre < 0) {
            
            throw new ValidationException("« " + champ + " » ne peut pas être négatif.");
        }
       
        return nombre;
    }

    
    public static LocalDate date(String valeur, String champ) throws ValidationException {
        
        String texte = texteObligatoire(valeur, champ);
        
        try {


            return LocalDate.parse(texte, FORMAT_DATE);
        } catch (DateTimeParseException e) {
            
            throw new ValidationException("« " + champ + " » doit être une date valide au format jj/mm/aaaa.");
        }
    }

    
    public static String formater(LocalDate date) {
        
        return (date == null) ? "" : date.format(FORMAT_DATE);
    }
}