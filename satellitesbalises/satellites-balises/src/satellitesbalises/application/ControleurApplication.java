package satellitesbalises.application;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import eventHandler.EventHandler;
import satellitesbalises.langage.analyse.AnalyseurProgramme;
import satellitesbalises.langage.analyse.ErreurSyntaxe;
import satellitesbalises.langage.arbre.ErreurProgramme;
import satellitesbalises.langage.interpretation.InterpreteurProgramme;
import satellitesbalises.langage.interpretation.RapportExecution;
import satellitesbalises.modele.evenement.EvenementSimulationChargee;
import satellitesbalises.modele.simulation.Simulation;
import satellitesbalises.persistance.DepotSimulation;
import satellitesbalises.persistance.ErreurPersistance;
import satellitesbalises.vue.ActionsUtilisateur;

/**
 * Reçoit les demandes de l'utilisateur et les transmet à qui sait les traiter : la boucle temps réel
 * pour la pause et la vitesse, le langage pour les programmes, le dépôt pour la sauvegarde.
 *
 * <p>Tout se passe sur le fil d'affichage Swing, comme les pas de la minuterie : un programme, une
 * sauvegarde ou un chargement a donc toujours lieu entre deux pas, jamais au milieu (EX-8.2).</p>
 */
class ControleurApplication implements ActionsUtilisateur {

    private final BoucleTempsReel boucle;
    private final AnalyseurProgramme analyseur;
    private final InterpreteurProgramme interpreteur;
    private final DepotSimulation depot;
    private final EventHandler eventHandler;
    /** La simulation affichée ; elle change quand on en charge une autre. */
    private Simulation simulation;

    ControleurApplication(Simulation simulation, BoucleTempsReel boucle, AnalyseurProgramme analyseur,
                          InterpreteurProgramme interpreteur, DepotSimulation depot, EventHandler eventHandler) {
        this.simulation = Objects.requireNonNull(simulation, "simulation");
        this.boucle = Objects.requireNonNull(boucle, "boucle");
        this.analyseur = Objects.requireNonNull(analyseur, "analyseur");
        this.interpreteur = Objects.requireNonNull(interpreteur, "interpreteur");
        this.depot = Objects.requireNonNull(depot, "depot");
        this.eventHandler = Objects.requireNonNull(eventHandler, "eventHandler");
    }

    @Override
    public void basculerPause() {
        if (boucle.estEnPause()) {
            boucle.demarrer();
        } else {
            boucle.mettreEnPause();
        }
    }

    @Override
    public void changerVitesse(int millisecondesParPas) {
        boucle.changerVitesse(millisecondesParPas);
    }

    @Override
    public String executerProgramme(String texte) {
        long premierPas = simulation.getPasCourant() + 1;
        try {
            RapportExecution rapport = interpreteur.interpreter(analyseur.analyser(texte), simulation);
            if (rapport.estReussi()) {
                return "Programme accepté : " + rapport.getNombreDeCommandes()
                        + " commande(s) planifiée(s) à partir du pas " + premierPas + ".";
            }
            return refus(rapport.getErreurs());
        } catch (ErreurSyntaxe erreur) {
            return refus(erreur.getErreurs());
        }
    }

    @Override
    public String sauvegarder(Path fichier) {
        try {
            depot.sauvegarder(simulation, fichier);
            return "Sauvegardé au pas " + simulation.getPasCourant() + " dans « " + fichier.getFileName() + " ».";
        } catch (ErreurPersistance erreur) {
            return "Échec : " + erreur.getMessage();
        }
    }

    /**
     * Charge une simulation, la rebranche sur l'EventHandler de l'écran (EX-8.5), la confie à la boucle,
     * puis l'annonce : la vue et le panneau redessinent tout à partir de son état.
     */
    @Override
    public String charger(Path fichier) {
        Simulation relue;
        try {
            relue = depot.charger(fichier);
        } catch (ErreurPersistance erreur) {
            return "Échec : " + erreur.getMessage();
        }
        if (!relue.getMonde().getGeometrie().equals(simulation.getMonde().getGeometrie())) {
            return "Échec : « " + fichier.getFileName() + " » a été sauvegardée avec un monde d'une autre taille.";
        }
        relue.rebrancher(eventHandler);
        simulation = relue;
        boucle.changerSimulation(relue);
        relue.envoyer(new EvenementSimulationChargee(relue));
        return "Chargé : la simulation reprend au pas " + relue.getPasCourant() + ".";
    }

    /** Tout ou rien (EX-7.7) : on liste toutes les erreurs et on rappelle que rien n'a été planifié. */
    private static String refus(List<ErreurProgramme> erreurs) {
        return "Programme refusé, rien n'a été planifié :\n" + erreurs.stream()
                .map(erreur -> "  " + erreur)
                .collect(Collectors.joining("\n"));
    }
}
