package tareofaseo.exportacion;

import tareofaseo.excel.EditorLibroExcel;
import tareofaseo.excel.EstiloCelda;
import tareofaseo.excel.EstiloCelda.Fuente;
import tareofaseo.excel.HojaExcel;
import tareofaseo.excel.HojaNueva;
import tareofaseo.excel.LibroExcel;
import tareofaseo.excel.PaqueteXlsx;
import tareofaseo.modelo.Catalogo;
import tareofaseo.util.Tabla;
import tareofaseo.util.Texto;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * exportar_excel_completo: escribe en el Excel original los faseos decididos (amarillo / naranja),
 * marca las inducciones pendientes, corrige FECHA CORTE y agrega las hojas de análisis.
 * Los comentarios de celda de openpyxl se reemplazan por la hoja «Notas_Sistema».
 */
public class ExportadorExcel {

    private static final String VERDE = "E2EFDA";
    private static final String GRIS_CABECERA = "F2F2F2";
    private static final String AZUL_TOTAL = "D9E1F2";
    private static final Set<String> COLS_NUMERICAS = Set.of("Suma de HH", "Suma de COSTO", "HH", "Δ HH", "HH Sem.", "HH Semana",
            "HH Objetivo", "HH Asignadas", "Brecha HH", "Total HH", "Total COSTO", "COSTO");
    private static final Set<String> COLS_TOTAL = Set.of("Suma de HH", "Suma de COSTO", "Completados (Amarillos)", "HH");

    private static final EstiloCelda AMARILLO = new EstiloCelda(Catalogo.AMARILLO_EXCEL, null, Fuente.APTOS_11, false, null);
    private static final EstiloCelda NARANJA = new EstiloCelda(Catalogo.NARANJA_EXCEL, null, Fuente.APTOS_11, false, null);
    private static final EstiloCelda BASE = new EstiloCelda(null, null, Fuente.CALIBRI_10, true, null);

    /** Nota que en Python era un comentario de celda. */
    private record Nota(String hoja, String celda, String texto) {
    }

    public byte[] exportar(byte[] original, ContenidoExportacion c) throws IOException {
        LibroExcel lector = new LibroExcel(original);
        EditorLibroExcel ed = new EditorLibroExcel(original);
        ed.activarRecalculoAlAbrir();
        String hojaBd = lector.tieneHoja("BD") ? "BD" : lector.getNombresHojas().get(0);
        HojaExcel ws = lector.hoja(hojaBd);
        Map<String, Integer> headers = new HashMap<>();
        for (int ci = ws.getMaxColumna(); ci >= 1; ci--) {
            headers.put(Texto.aTexto(ws.valor(1, ci)).trim().toUpperCase(), ci);
        }
        int colFaseo = headers.getOrDefault("FASEO MO", 13);
        Integer colId = headers.get("ID FASEO MO");
        Integer colFc = headers.get("FECHA CORTE");
        List<Nota> notas = new ArrayList<>();
        Map<Integer, String> dec = c.getDecisiones();
        Set<Integer> naranja = c.getFilasNaranja();

        for (Map.Entry<Integer, String> e : dec.entrySet()) {
            int fila = e.getKey();
            String f = e.getValue();
            boolean esInd = naranja.contains(fila);
            ed.editarCelda(hojaBd, fila, colFaseo, f, esInd ? NARANJA : AMARILLO);
            if (esInd) {
                notas.add(new Nota(hojaBd, ref(fila, colFaseo), Catalogo.INDUCCION.equals(f)
                        ? "Etiqueta ANTAUTA: siempre «MO. Induccion personal» (regla obligatoria, corregido por el sistema)."
                        : "Era «MO. Induccion personal» en turno de mina. Corregido a «" + f + "» por el sistema."));
            }
            if (colId != null) {
                EstiloCelda est = esInd ? EstiloCelda.soloRelleno(Catalogo.NARANJA_EXCEL) : null;
                if (!ws.tieneFormula(fila, colId)) {
                    ed.editarCelda(hojaBd, fila, colId, (double) Catalogo.ID_FASEO.getOrDefault(f, 107), est);
                } else if (est != null) {
                    ed.pintarCelda(hojaBd, fila, colId, est);
                }
            }
        }
        int nPend = 0;
        for (Map.Entry<Integer, String> e : c.getPendientesNaranja().entrySet()) {
            if (dec.containsKey(e.getKey())) {
                continue;
            }
            nPend++;
            ed.pintarCelda(hojaBd, e.getKey(), colFaseo, EstiloCelda.soloRelleno(Catalogo.NARANJA_SUAVE_EXCEL));
            notas.add(new Nota(hojaBd, ref(e.getKey(), colFaseo), Catalogo.INDUCCION.equals(e.getValue())
                    ? "Etiqueta ANTAUTA: debería ser «MO. Induccion personal» (pendiente de aplicar en el sistema)."
                    : "Inducción en turno de mina: debería cambiar a «" + e.getValue() + "» (pendiente de aplicar en el sistema)."));
        }
        if (colFc != null) {
            for (Map.Entry<Integer, LocalDate> e : c.getCortesFix().entrySet()) {
                if (ws.tieneFormula(e.getKey(), colFc)) {
                    continue; // es fórmula: se recalcula sola al abrir
                }
                ed.editarCelda(hojaBd, e.getKey(), colFc, e.getValue(), new EstiloCelda(Catalogo.AMARILLO_EXCEL, "d/mm/yy", Fuente.CONSERVAR, false, null));
            }
        }

        for (Map.Entry<String, Tabla> h : c.getHojas().entrySet()) {
            escribirHoja(ed, h.getKey(), h.getValue(), c.conTotal(h.getKey()));
        }
        escribirLeyenda(ed, (int) dec.keySet().stream().filter(naranja::contains).count(), nPend,
                (int) dec.keySet().stream().filter(x -> !naranja.contains(x)).count());
        escribirNotas(ed, notas);
        return ed.guardar();
    }

    private static String ref(int fila, int col) {
        return PaqueteXlsx.numeroAColumna(col) + fila;
    }

    private void escribirHoja(EditorLibroExcel ed, String titulo, Tabla t, boolean conTotal) throws IOException {
        String nombre = titulo.length() > 31 ? titulo.substring(0, 31) : titulo;
        if (ed.tieneHoja(nombre)) {
            ed.eliminarHoja(nombre);
        }
        HojaNueva ws = new HojaNueva(nombre);
        List<String> cols = t.getColumnas();
        EstiloCelda cab = new EstiloCelda(GRIS_CABECERA, null, Fuente.CALIBRI_10_NEGRITA, true, "center");
        ws.agregarFila(cols, cab);
        int iTipo = cols.indexOf("Tipo");
        int ri = 2;
        for (Map<String, Object> fila : t.getFilas()) {
            boolean esInd = iTipo >= 0 && Texto.normalizar(fila.get("Tipo")).contains("INDUCC");
            for (int ci = 1; ci <= cols.size(); ci++) {
                String cn = cols.get(ci - 1);
                EstiloCelda est = BASE;
                if (cn.equals("Suma de HH") || cn.equals("Suma de COSTO")) {
                    est = est.conFuente(Fuente.CALIBRI_10_NEGRITA);
                }
                if ("FASEO MO".equals(cn)) {
                    est = est.conRelleno(VERDE);
                } else if ("FASEO CORREGIDO".equals(cn) || ("FASEO PROPUESTO".equals(cn) && esInd)) {
                    est = est.conRelleno(Catalogo.NARANJA_EXCEL);
                } else if (COLS_NUMERICAS.contains(cn)) {
                    est = est.conFormato("#,##0.00").conAlineacion("right");
                } else if ("% Var".equals(cn)) {
                    est = est.conFormato("0.0\"%\"");
                }
                ws.poner(ri, ci, fila.get(cn), est);
            }
            ri++;
        }
        int n = t.tamanio();
        if (conTotal) {
            int ft = n + 2;
            EstiloCelda tot = new EstiloCelda(AZUL_TOTAL, null, Fuente.CALIBRI_10_NEGRITA, true, null);
            for (int ci = 1; ci <= cols.size(); ci++) {
                String cn = cols.get(ci - 1);
                Object v = null;
                EstiloCelda est = tot;
                if (ci == 1) {
                    v = "Total general";
                } else if (COLS_TOTAL.contains(cn)) {
                    String l = PaqueteXlsx.numeroAColumna(ci);
                    v = new HojaNueva.Formula("SUM(" + l + "2:" + l + (n + 1) + ")");
                    if (!"Completados (Amarillos)".equals(cn)) {
                        est = est.conFormato("#,##0.00");
                    }
                }
                ws.poner(ft, ci, v, est);
            }
        }
        for (int ci = 1; ci <= cols.size(); ci++) {
            ws.setAncho(ci, Math.max(13, Math.min(42, cols.get(ci - 1).length() + 6)));
        }
        ws.setAutoFiltro("A1:" + PaqueteXlsx.numeroAColumna(cols.size()) + (n + 1));
        ws.setCongelarPrimeraFila(true);
        ed.agregarHoja(ws);
    }

    private void escribirLeyenda(EditorLibroExcel ed, int nNaranja, int nPend, int nAmarillo) throws IOException {
        for (String vieja : List.of("Leyenda_DAVS", "Leyenda_Colores")) { // también borra la versión antigua
            if (ed.tieneHoja(vieja)) {
                ed.eliminarHoja(vieja);
            }
        }
        HojaNueva wl = new HojaNueva("Leyenda_Colores");
        EstiloCelda negrita = new EstiloCelda(null, null, Fuente.NEGRITA, false, null);
        wl.agregarFila(List.of("Color", "Significado", "Filas"), negrita);
        Object[][] filas = {
            {Catalogo.NARANJA_EXCEL, "Regla de etiqueta corregida: MINA sacada de Inducción, o ANTAUTA puesta en Inducción", nNaranja},
            {Catalogo.NARANJA_SUAVE_EXCEL, "Regla de etiqueta incumplida (MINA en Inducción o ANTAUTA fuera de Inducción), pendiente (ver Notas_Sistema)", nPend},
            {Catalogo.AMARILLO_EXCEL, "Faseo completado o corregido por el sistema (resto de correcciones)", nAmarillo},
        };
        for (Object[] f : filas) {
            int r = wl.agregarFila(List.of("", f[1], ((Integer) f[2]).doubleValue()), null);
            wl.poner(r, 1, "", EstiloCelda.soloRelleno((String) f[0]));
        }
        wl.setAncho(1, 10);
        wl.setAncho(2, 78);
        ed.agregarHoja(wl);
    }

    private void escribirNotas(EditorLibroExcel ed, List<Nota> notas) throws IOException {
        for (String vieja : List.of("Notas_DAVS", "Notas_Sistema")) { // también borra la versión antigua
            if (ed.tieneHoja(vieja)) {
                ed.eliminarHoja(vieja);
            }
        }
        if (notas.isEmpty()) {
            return;
        }
        HojaNueva wn = new HojaNueva("Notas_Sistema");
        EstiloCelda cab = new EstiloCelda(GRIS_CABECERA, null, Fuente.CALIBRI_10_NEGRITA, true, "center");
        wn.agregarFila(List.of("Hoja", "Celda", "Nota (autor: sistema)"), cab);
        for (Nota n : notas) {
            wn.agregarFila(List.of(n.hoja(), n.celda(), n.texto()), BASE);
        }
        wn.setAncho(1, 12);
        wn.setAncho(2, 10);
        wn.setAncho(3, 100);
        wn.setAutoFiltro("A1:C" + (notas.size() + 1));
        wn.setCongelarPrimeraFila(true);
        ed.agregarHoja(wn);
    }
}
