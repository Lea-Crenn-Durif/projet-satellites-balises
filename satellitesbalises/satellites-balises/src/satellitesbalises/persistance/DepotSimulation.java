package satellitesbalises.persistance;

import java.nio.file.Path;

import satellitesbalises.modele.simulation.Simulation;

/**
 * Sauvegarder et reprendre une simulation (étape 8).
 *
 * <p>Interface : l'application ne dépend pas du format du fichier. On pourrait passer à un autre
 * format sans toucher au reste.</p>
 */
public interface DepotSimulation {

    /**
     * Écrit tout l'état de la simulation dans le fichier (EX-8.1). En cas d'échec, l'ancien fichier
     * reste intact (EX-8.6).
     *
     * @throws ErreurPersistance si l'écriture échoue
     */
    void sauvegarder(Simulation simulation, Path fichier);

    /**
     * Relit une simulation. Elle n'a pas d'EventHandler : appeler {@link Simulation#rebrancher} ensuite (EX-8.5).
     *
     * @throws ErreurPersistance si le fichier est absent ou n'est pas une sauvegarde valide (EX-8.7)
     */
    Simulation charger(Path fichier);
}
