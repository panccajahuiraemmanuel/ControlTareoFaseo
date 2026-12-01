package tareofaseo.excel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Hoja que se va a crear dentro de un libro: celdas con valor y estilo, anchos, filtro y paneles. */
public class HojaNueva {

    /** Valor de celda que es una fórmula (por ejemplo "SUM(F2:F10)"). */
    public record Formula(String expresion) {
    }

    /** Celda a escribir. */
    public record Celda(Object valor, EstiloCelda estilo) {
    }

    private final String nombre;
    private final TreeMap<Integer, TreeMap<Integer, Celda>> celdas = new TreeMap<>();
    private final Map<Integer, Double> anchos = new TreeMap<>();
    private String autoFiltro;
    private boolean congelarPrimeraFila;

    public HojaNueva(String nombre) {
        this.nombre = nombre.length() > 31 ? nombre.substring(0, 31) : nombre;
    }

    public void poner(int fila, int col, Object valor, EstiloCelda estilo) {
        celdas.computeIfAbsent(fila, k -> new TreeMap<>()).put(col, new Celda(valor, estilo));
    }

    /** Agrega una fila al final (ws.append). */
    public int agregarFila(List<?> valores, EstiloCelda estilo) {
        int fila = celdas.isEmpty() ? 1 : celdas.lastKey() + 1;
        for (int i = 0; i < valores.size(); i++) {
            poner(fila, i + 1, valores.get(i), estilo);
        }
        return fila;
    }

    public int getMaxFila() {
        return celdas.isEmpty() ? 0 : celdas.lastKey();
    }

    public void setAncho(int col, double ancho) {
        anchos.put(col, ancho);
    }

    public void setAutoFiltro(String rango) {
        this.autoFiltro = rango;
    }

    public void setCongelarPrimeraFila(boolean v) {
        this.congelarPrimeraFila = v;
    }

    public String getNombre() {
        return nombre;
    }

    TreeMap<Integer, TreeMap<Integer, Celda>> getCeldas() {
        return celdas;
    }

    Map<Integer, Double> getAnchos() {
        return anchos;
    }

    String getAutoFiltro() {
        return autoFiltro;
    }

    boolean isCongelarPrimeraFila() {
        return congelarPrimeraFila;
    }

    List<Integer> filas() {
        return new ArrayList<>(celdas.keySet());
    }
}
