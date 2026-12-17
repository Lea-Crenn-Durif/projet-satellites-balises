package satellitesbalises.modele.evenement;

import eventHandler.AbstractEvent;
import satellitesbalises.modele.simulation.Simulation;

/**
 * Publié par la simulation qu'on vient de charger et de rebrancher (étape 8) : ceux qui l'affichent
 * redessinent tout à partir de son état, puisqu'ils n'ont vu passer aucun de ses événements.
 */
public class EvenementSimulationChargee extends AbstractEvent {

    private static final long serialVersionUID = 1L;

    public EvenementSimulationChargee(Simulation simulation) {
        super(simulation);
    }

    public Simulation getSimulation() {
        return (Simulation) getSource();
    }

    @Override
    public void sendTo(Object ecouteur) {
        ((EcouteurSimulation) ecouteur).simulationChargee(this);
    }
}
