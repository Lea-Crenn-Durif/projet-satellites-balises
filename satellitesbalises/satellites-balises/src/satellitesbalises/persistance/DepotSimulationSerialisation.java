package satellitesbalises.persistance;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import satellitesbalises.modele.simulation.Simulation;

/**
 * Sauvegarde par sérialisation Java (décision D11).
 *
 * <ul>
 *   <li><b>Tout l'état</b> (EX-8.1, EX-8.3) : on écrit la simulation, et Java écrit avec elle tout ce
 *       qu'elle référence. Un objet référencé deux fois n'est écrit qu'une fois : après relecture, un
 *       transfert pointe sur la même balise que le monde.</li>
 *   <li><b>Pas de fichier abîmé</b> (EX-8.6) : on écrit d'abord dans « nom.sim.tmp », à côté du fichier
 *       final (même dossier, donc même disque), puis on le met à sa place d'un seul coup.</li>
 *   <li><b>Lecture prudente</b> : seules les classes du projet et de Java sont acceptées à la relecture,
 *       pour qu'un fichier piégé ne puisse pas faire créer n'importe quel objet.</li>
 * </ul>
 */
public class DepotSimulationSerialisation implements DepotSimulation {

    private static final ObjectInputFilter CLASSES_AUTORISEES =
            ObjectInputFilter.Config.createFilter("satellitesbalises.**;eventHandler.*;java.**;!*");

    @Override
    public void sauvegarder(Simulation simulation, Path fichier) {
        Path temporaire = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        try {
            try (ObjectOutputStream sortie = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporaire)))) {
                sortie.writeObject(simulation);
            }
            mettreEnPlace(temporaire, fichier);
        } catch (IOException erreur) {
            supprimerSansErreur(temporaire);
            throw new ErreurPersistance("Sauvegarde impossible dans « " + fichier.getFileName() + " » : "
                    + erreur.getMessage(), erreur);
        }
    }

    @Override
    public Simulation charger(Path fichier) {
        if (!Files.isRegularFile(fichier)) {
            throw new ErreurPersistance("Fichier introuvable : « " + fichier.getFileName() + " »");
        }
        try (ObjectInputStream entree = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(fichier)))) {
            entree.setObjectInputFilter(CLASSES_AUTORISEES);
            Object lu = entree.readObject();
            if (!(lu instanceof Simulation)) {
                throw new ErreurPersistance(pasUneSauvegarde(fichier));
            }
            return (Simulation) lu;
        } catch (StreamCorruptedException | InvalidClassException | ClassNotFoundException erreur) {
            throw new ErreurPersistance(pasUneSauvegarde(fichier), erreur);
        } catch (IOException erreur) {
            throw new ErreurPersistance("Lecture impossible de « " + fichier.getFileName() + " » : "
                    + erreur.getMessage(), erreur);
        }
    }

    /** Remplace le fichier final d'un seul coup ; si le système ne sait pas le faire, remplacement simple. */
    private static void mettreEnPlace(Path temporaire, Path fichier) throws IOException {
        try {
            Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException erreur) {
            Files.move(temporaire, fichier, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void supprimerSansErreur(Path temporaire) {
        try {
            Files.deleteIfExists(temporaire);
        } catch (IOException ignoree) {
            // Le temporaire restera ; l'ancien fichier, lui, n'a pas été touché.
        }
    }

    private static String pasUneSauvegarde(Path fichier) {
        return "« " + fichier.getFileName() + " » n'est pas une sauvegarde de simulation valide";
    }
}
