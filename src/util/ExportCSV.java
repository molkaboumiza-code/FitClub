package util;

// Ecriture de fichiers texte (Chapitre 3)
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Export d'une liste d'objets vers un fichier CSV lisible par Excel.
 * Méthode GENERIQUE <T> : elle exporte des adhérents, des abonnements, des statistiques...
 */
public final class ExportCSV {

    // Séparateur attendu par Excel en français
    private static final String SEPARATEUR = ";";

    // Constructeur privé : classe utilitaire
    private ExportCSV() { }

    // Ecrit l'en-tête puis une ligne par objet ; renvoie le nombre de lignes exportées
    public static <T> int exporter(File fichier, String[] entetes, List<T> lignes, ConvertisseurLigne<T> convertisseur)
            throws IOException {
        // PrintWriter (écriture formatée) sur un FileWriter en UTF-8 ; fermé automatiquement
        try (PrintWriter ecrivain = new PrintWriter(new FileWriter(fichier, StandardCharsets.UTF_8))) {
            // BOM UTF-8 : indique à Excel que le fichier est en UTF-8 (sinon les accents sont abîmés)
            ecrivain.print('\uFEFF');
            // Ligne d'en-tête
            ecrivain.println(ligne(entetes));
            // Une ligne par objet (le convertisseur donne les valeurs des colonnes)
            for (T objet : lignes) {
                // Ecrit la ligne de l'objet
                ecrivain.println(ligne(convertisseur.convertir(objet)));
            }
        }
        // Trace
        Journal.info("Export CSV : " + lignes.size() + " ligne(s) -> " + fichier.getAbsolutePath());
        // Nombre de lignes écrites
        return lignes.size();
    }

    // Assemble les valeurs d'une ligne avec le séparateur
    private static String ligne(Object[] valeurs) {
        // StringBuilder : construction efficace d'une chaîne morceau par morceau
        StringBuilder sb = new StringBuilder();
        // Parcourt les valeurs de la ligne
        for (int i = 0; i < valeurs.length; i++) {
            // Séparateur avant chaque valeur sauf la première
            if (i > 0) {
                // Ajoute le ;
                sb.append(SEPARATEUR);
            }
            // Ajoute la valeur échappée
            sb.append(echapper(valeurs[i]));
        }
        // Chaîne finale
        return sb.toString();
    }

    // Met la valeur entre guillemets si elle contient un ; un " ou un retour à la ligne
    private static String echapper(Object valeur) {
        // Texte de la valeur (vide si null)
        String texte = (valeur == null) ? "" : valeur.toString();
        // Caractère spécial présent : il faut des guillemets
        if (texte.contains(SEPARATEUR) || texte.contains("\"") || texte.contains("\n")) {
            // Les guillemets internes sont doublés (règle du format CSV)
            return "\"" + texte.replace("\"", "\"\"") + "\"";
        }
        // Renvoie le texte tel quel
        return texte;
    }
}