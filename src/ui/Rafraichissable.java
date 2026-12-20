package ui;

/**
 * Interface implémentée par chaque page de l'application.
 * Quand on clique sur une page dans le menu, MainFrame appelle rafraichir()
 * pour recharger les données depuis MySQL (polymorphisme : chaque page le fait à sa façon).
 */
public interface Rafraichissable {

    // Recharge les données affichées
    void rafraichir();
}