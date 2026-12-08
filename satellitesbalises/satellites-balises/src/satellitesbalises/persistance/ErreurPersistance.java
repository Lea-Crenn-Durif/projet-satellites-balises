package satellitesbalises.persistance;

/** Une sauvegarde ou un chargement a échoué ; le message dit pourquoi, en clair (EX-8.7). */
public class ErreurPersistance extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErreurPersistance(String message, Throwable cause) {
        super(message, cause);
    }

    public ErreurPersistance(String message) {
        super(message);
    }
}
