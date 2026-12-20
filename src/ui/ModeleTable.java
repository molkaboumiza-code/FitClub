package ui;

// Collections
import java.util.ArrayList;
import java.util.List;
// Modèle de tableau Swing
import javax.swing.table.AbstractTableModel;
import util.ConvertisseurLigne;

/**
 * Modèle de tableau GENERIQUE (Chapitre 2) réutilisé par TOUS les écrans :
 * ModeleTable<Adherent>, ModeleTable<Coach>, ModeleTable<Seance>...
 * Le JTable demande au modèle « combien de lignes ? quelle valeur en (ligne, colonne) ? ».
 * Le modèle répond en utilisant la liste d'objets et le convertisseur (une lambda).
 */
public class ModeleTable<T> extends AbstractTableModel {

    // Titres des colonnes
    private final String[] colonnes;
    // Comment transformer un objet T en valeurs de colonnes
    private final ConvertisseurLigne<T> convertisseur;
    // Les objets affichés (une ligne = un objet)
    private List<T> lignes = new ArrayList<>();

    // Constructeur
    public ModeleTable(String[] colonnes, ConvertisseurLigne<T> convertisseur) {
        // Mémorise les colonnes et le convertisseur
        this.colonnes = colonnes;
        // Mémorise convertisseur dans l'attribut convertisseur
        this.convertisseur = convertisseur;
    }

    // Remplace toutes les lignes puis prévient le JTable de se redessiner
    public void setLignes(List<T> nouvellesLignes) {
        // Copie défensive : si la liste d'origine change, le tableau n'est pas affecté
        this.lignes = new ArrayList<>(nouvellesLignes);
        // Notifie le JTable : toutes les données ont changé
        fireTableDataChanged();
    }

    // Renvoie l'objet affiché à la ligne donnée (ex : l'adhérent sélectionné)
    public T getLigne(int index) {
        // get(index) de la List
        return lignes.get(index);
    }

    // Renvoie toutes les lignes (utile pour l'export CSV)
    public List<T> getLignes() {
        // Renvoie la liste
        return lignes;
    }

    // Nombre de lignes : demandé par JTable
    @Override
    public int getRowCount() {
        // Taille de la liste
        return lignes.size();
    }

    // Nombre de colonnes : demandé par JTable
    @Override
    public int getColumnCount() {
        // Taille du tableau des titres
        return colonnes.length;
    }

    // Titre de la colonne : demandé par JTable pour l'en-tête
    @Override
    public String getColumnName(int colonne) {
        // Case du tableau
        return colonnes[colonne];
    }

    // Valeur de la cellule (ligne, colonne)
    @Override
    public Object getValueAt(int ligne, int colonne) {
        // On convertit l'objet de la ligne, puis on prend la case de la colonne
        return convertisseur.convertir(lignes.get(ligne))[colonne];
    }
}