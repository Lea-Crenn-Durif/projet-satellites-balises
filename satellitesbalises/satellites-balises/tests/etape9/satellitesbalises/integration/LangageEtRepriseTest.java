package satellitesbalises.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import eventHandler.EventHandler;
import satellitesbalises.langage.DossierExemples;
import satellitesbalises.langage.analyse.AnalyseurProgramme;
import satellitesbalises.langage.interpretation.InterpreteurProgramme;
import satellitesbalises.langage.interpretation.RapportExecution;
import satellitesbalises.modele.communication.StatutSatellite;
import satellitesbalises.modele.creation.CataloguesParDefaut;
import satellitesbalises.modele.creation.FabriqueEntites;
import satellitesbalises.modele.deplacement.DeplacementHorizontal;
import satellitesbalises.modele.deplacement.DeplacementVertical;
import satellitesbalises.modele.entite.Balise;
import satellitesbalises.modele.mesure.EnvironnementSimule;
import satellitesbalises.modele.monde.GeometrieMonde;
import satellitesbalises.modele.monde.Monde;
import satellitesbalises.modele.simulation.Simulation;
import satellitesbalises.persistance.DepotSimulationSerialisation;

/**
 * Étape 9 — EX-9.1 : les composants travaillent ensemble, du texte d'un programme jusqu'au fichier
 * de sauvegarde. Points du §6 : « création et modification d'une simulation à l'aide du langage »,
 * « sauvegarde, arrêt complet et reprise ».
 */
class LangageEtRepriseTest {

    private final GeometrieMonde geometrie = new GeometrieMonde(800, 300, 300);

    private Simulation simulationVide() {
        return new Simulation(new Monde(geometrie), EnvironnementSimule.parDefaut(), new EventHandler());
    }

    private static RapportExecution executer(String texte, Simulation simulation) {
        return new InterpreteurProgramme(new FabriqueEntites(simulation.getMonde().getGeometrie()),
                CataloguesParDefaut.creer()).interpreter(new AnalyseurProgramme().analyser(texte), simulation);
    }

    private static void avancerJusquAuPas(Simulation simulation, long pas) {
        while (simulation.getPasCourant() < pas) {
            simulation.avancerDUnPas();
        }
    }

    /** Exemple 2 : chaque modification arrive exactement au pas prévu par les « attendre ». */
    @Test
    void exemple2_lesModificationsArriventAuPasPrevu() throws IOException {
        Simulation simulation = simulationVide();
        String texte = Files.readString(DossierExemples.fichier("02-evolution.sb"), StandardCharsets.UTF_8);
        assertTrue(executer(texte, simulation).estReussi());

        avancerJusquAuPas(simulation, 100);
        Balise b1 = simulation.getMonde().trouverBalise("b1").orElseThrow();
        assertInstanceOf(DeplacementVertical.class, b1.getDeplacement(), "pas 100 : encore vertical");
        avancerJusquAuPas(simulation, 101);
        assertInstanceOf(DeplacementHorizontal.class, b1.getDeplacement(), "pas 101 : devenu horizontal");

        avancerJusquAuPas(simulation, 200);
        assertEquals(20, b1.getMemoire().getCapacite(), "pas 200 : capacité d'origine");
        avancerJusquAuPas(simulation, 201);
        assertEquals(40, b1.getMemoire().getCapacite(), "pas 201 : capacité reconfigurée");
    }

    /** Une commande planifiée par un programme survit à la sauvegarde et s'exécute après la reprise. */
    @Test
    void commandeDuLangage_planifiee_survitALaSauvegarde(@TempDir Path dossier) {
        Simulation simulation = simulationVide();
        assertTrue(executer("satellite s1 en (100, 200)\nattendre 299\narreter s1", simulation).estReussi());
        avancerJusquAuPas(simulation, 100);

        DepotSimulationSerialisation depot = new DepotSimulationSerialisation();
        depot.sauvegarder(simulation, dossier.resolve("campagne.sim"));
        Simulation relue = depot.charger(dossier.resolve("campagne.sim"));
        relue.rebrancher(new EventHandler());

        avancerJusquAuPas(relue, 299);
        assertEquals(StatutSatellite.DISPONIBLE, relue.getMonde().trouverSatellite("s1").orElseThrow().getStatut());
        avancerJusquAuPas(relue, 300);
        assertEquals(StatutSatellite.HORS_SERVICE, relue.getMonde().trouverSatellite("s1").orElseThrow().getStatut());
    }

    /** Un programme exécuté après une reprise s'applique à la simulation relue, à partir de son pas courant. */
    @Test
    void programmeApresReprise_sAppliqueALaSimulationRelue(@TempDir Path dossier) {
        Simulation simulation = simulationVide();
        assertTrue(executer("balise b1 en (100, -80)", simulation).estReussi());
        avancerJusquAuPas(simulation, 50);

        DepotSimulationSerialisation depot = new DepotSimulationSerialisation();
        depot.sauvegarder(simulation, dossier.resolve("campagne.sim"));
        Simulation relue = depot.charger(dossier.resolve("campagne.sim"));
        relue.rebrancher(new EventHandler());

        assertTrue(executer("configurer b1 { memoire = 99 }", relue).estReussi(), "b1 est connue après la reprise");
        avancerJusquAuPas(relue, 51);
        assertEquals(99, relue.getMonde().trouverBalise("b1").orElseThrow().getMemoire().getCapacite());
        assertEquals(50, simulation.getMonde().trouverBalise("b1").orElseThrow().getMemoire().getCapacite(),
                "l'original n'est pas touché");
    }
}
