package satellitesbalises.modele.evenement;

/** Est prévenu quand une simulation chargée depuis un fichier remplace celle qu'on affichait. */
@FunctionalInterface
public interface EcouteurSimulation {

    void simulationChargee(EvenementSimulationChargee evenement);
}
