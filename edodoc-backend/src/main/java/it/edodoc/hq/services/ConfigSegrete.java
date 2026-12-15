package it.edodoc.hq.services;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chiavi della tabella {@code config} che contengono segreti (password, token, chiavi API, certificati):
 * il loro valore non esce mai in chiaro dalle API, si può solo sostituire.
 */
public final class ConfigSegrete {

    private static final Pattern SEGRETA = Pattern.compile("^(?!MESSAGGIO_|EMAIL_).*_(PASSWORD|SECRET|TOKEN|API_KEY|P12|WEBHOOK_URL)$");

    private ConfigSegrete() {
    }

    public static boolean isSegreta(String chiave) {
        return chiave != null && SEGRETA.matcher(chiave.trim().toUpperCase(Locale.ROOT)).matches();
    }
}
