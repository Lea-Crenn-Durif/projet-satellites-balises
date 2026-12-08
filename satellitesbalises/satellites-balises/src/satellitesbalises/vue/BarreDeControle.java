package satellitesbalises.vue;

import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.io.File;
import java.nio.file.Path;
import java.util.Objects;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * La barre du haut de la fenêtre : le numéro du pas, le bouton Pause / Reprendre, le réglage de la
 * vitesse (EX-1.10), les boutons Sauvegarder et Charger, et le compte rendu de la dernière sauvegarde
 * ou du dernier chargement (étape 8).
 */
class BarreDeControle extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int PAS_PAR_SECONDE_MIN = 1;
    private static final int PAS_PAR_SECONDE_MAX = 50;
    private static final String TEXTE_PAUSE = "Pause";
    private static final String TEXTE_REPRENDRE = "Reprendre";
    private static final String EXTENSION = ".sim";

    private final transient ActionsUtilisateur actions;
    private final JLabel libellePas = new JLabel();
    private final JButton boutonPause = new JButton(TEXTE_PAUSE);
    private final JSlider curseurVitesse;
    private final JLabel libelleEtat = new JLabel();

    BarreDeControle(ActionsUtilisateur actions, int pasParSecondeInitial) {
        super(new FlowLayout(FlowLayout.LEFT, 12, 6));
        this.actions = Objects.requireNonNull(actions, "actions");
        this.curseurVitesse = new JSlider(PAS_PAR_SECONDE_MIN, PAS_PAR_SECONDE_MAX, pasParSecondeInitial);

        afficherPas(0);
        boutonPause.addActionListener(clic -> basculerPause());
        curseurVitesse.addChangeListener(changement -> transmettreVitesse());

        add(libellePas);
        add(boutonPause);
        add(new JLabel("Vitesse (pas par seconde) :"));
        add(curseurVitesse);
        add(bouton("Sauvegarder…", clic -> choisirFichier(true)));
        add(bouton("Charger…", clic -> choisirFichier(false)));
        add(libelleEtat);
    }

    void afficherPas(long pas) {
        libellePas.setText("Pas " + pas);
    }

    private void basculerPause() {
        actions.basculerPause();
        boolean enPause = TEXTE_PAUSE.equals(boutonPause.getText());
        boutonPause.setText(enPause ? TEXTE_REPRENDRE : TEXTE_PAUSE);
    }

    /** Choisit un fichier .sim, puis sauvegarde ou charge ; le compte rendu s'affiche à droite. */
    private void choisirFichier(boolean pourSauvegarder) {
        JFileChooser choix = new JFileChooser(new File("."));
        choix.setFileFilter(new FileNameExtensionFilter("Simulations sauvegardées (*" + EXTENSION + ")", "sim"));
        int reponse = pourSauvegarder ? choix.showSaveDialog(this) : choix.showOpenDialog(this);
        if (reponse != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path fichier = choix.getSelectedFile().toPath();
        if (pourSauvegarder && !fichier.toString().endsWith(EXTENSION)) {
            fichier = Path.of(fichier + EXTENSION);
        }
        String compteRendu = pourSauvegarder ? actions.sauvegarder(fichier) : actions.charger(fichier);
        libelleEtat.setText(compteRendu);
        libelleEtat.setToolTipText(compteRendu);
    }

    private static JButton bouton(String texte, ActionListener action) {
        JButton bouton = new JButton(texte);
        bouton.addActionListener(action);
        return bouton;
    }

    private void transmettreVitesse() {
        if (!curseurVitesse.getValueIsAdjusting()) {
            actions.changerVitesse(1000 / curseurVitesse.getValue());
        }
    }
}
