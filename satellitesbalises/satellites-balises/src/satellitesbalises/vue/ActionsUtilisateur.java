package satellitesbalises.vue;

import java.nio.file.Path;

/**
 * Ce que l'utilisateur peut demander depuis l'écran.
 *
 * <p>Défini dans la vue et implémenté par l'application (inversion de dépendance) : la vue
 * n'a pas besoin de savoir comment le temps, le langage ou la sauvegarde fonctionnent.
 * Pause et vitesse (étape 1), programme (étape 7), sauvegarde et chargement (étape 8).</p>
 */
public interface ActionsUtilisateur {

    /** Met la simulation en pause si elle tourne, la relance si elle est en pause. */
    void basculerPause();

    /** Change la durée d'un pas, en millisecondes. */
    void changerVitesse(int millisecondesParPas);

    /**
     * Analyse et exécute un programme du langage de commandes (étape 7).
     *
     * @return le compte rendu à montrer à l'utilisateur : commandes planifiées, ou erreurs avec leur ligne
     */
    String executerProgramme(String texte);

    /**
     * Sauvegarde la simulation, entre deux pas (étape 8).
     *
     * @return le compte rendu à montrer à l'utilisateur
     */
    String sauvegarder(Path fichier);

    /**
     * Remplace la simulation par celle du fichier, qui reprend où elle en était (étape 8).
     *
     * @return le compte rendu à montrer à l'utilisateur
     */
    String charger(Path fichier);
}
