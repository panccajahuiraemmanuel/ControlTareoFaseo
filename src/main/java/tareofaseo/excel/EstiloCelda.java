package tareofaseo.excel;

/**
 * Descripción inmutable de un estilo de celda a escribir (relleno, formato, fuente, borde, alineación).
 * Al ser un record, sirve como clave de caché para no duplicar estilos en styles.xml.
 */
public record EstiloCelda(String rellenoRgb, String formatoNumero, Fuente fuente, boolean borde, String alineacion) {

    /** Fuentes que el exportador sabe crear. */
    public enum Fuente { CONSERVAR, CALIBRI_10, CALIBRI_10_NEGRITA, APTOS_11, NEGRITA }

    public static EstiloCelda soloRelleno(String rgb) {
        return new EstiloCelda(rgb, null, Fuente.CONSERVAR, false, null);
    }

    public EstiloCelda conRelleno(String rgb) {
        return new EstiloCelda(rgb, formatoNumero, fuente, borde, alineacion);
    }

    public EstiloCelda conFormato(String fmt) {
        return new EstiloCelda(rellenoRgb, fmt, fuente, borde, alineacion);
    }

    public EstiloCelda conFuente(Fuente f) {
        return new EstiloCelda(rellenoRgb, formatoNumero, f, borde, alineacion);
    }

    public EstiloCelda conAlineacion(String a) {
        return new EstiloCelda(rellenoRgb, formatoNumero, fuente, borde, a);
    }
}
