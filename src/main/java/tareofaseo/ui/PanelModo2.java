package tareofaseo.ui;

import tareofaseo.motor.ModoCompletarLogico;
import tareofaseo.motor.ModoFaseo;
import tareofaseo.sesion.SesionTrabajo;
import tareofaseo.util.Texto;
import javax.swing.JCheckBox;

/** Pestaña «2. Completar / Limpiar amarillas». */
public class PanelModo2 extends PanelModoBase {

    private final JCheckBox reprocesar = new JCheckBox("Reprocesar celdas pintadas de amarillo para limpiar corridas previas", true);
    private final JCheckBox sanear = new JCheckBox("Corregir también las anomalías de cargo detectadas en celdas blancas");

    public PanelModo2(SesionTrabajo sesion, VentanaPrincipal v) {
        super(sesion, v, "Modo 2 · Completar y limpiar solo el bloque amarillo (Historial DNI + Continuidad semanal)",
                "Respeta las celdas blancas válidas. Reprocesa las celdas vacías/amarillas y corrige albañiles mal cargados en Tierras, "
                        + "manteniendo un solo faseo coherente por persona durante toda la semana.");
        sanear.setToolTipText("Con la política estricta viene desmarcado: lo ya cargado no se toca. Las reglas ANTAUTA/MINA se corrigen siempre.");
        opciones.add(fila(reprocesar, sanear));
        reprocesar.addActionListener(e -> actualizarOpciones());
    }

    @Override
    public String titulo() {
        return "2. Completar / Limpiar amarillas";
    }

    @Override
    protected String prefijoModo() {
        return "Modo 2";
    }

    @Override
    protected void actualizarOpciones() {
        var t = sesion.getTareo();
        if (t == null) {
            ejecutar.setText("Ejecutar Modo 2");
            return;
        }
        int nBl = t.getAnomaliasBlancas().tamanio();
        reprocesar.setText("Reprocesar celdas pintadas de amarillo (" + t.getNAmarillasColor() + " filas) para limpiar corridas previas");
        sanear.setText(nBl > 0 ? "Corregir también " + nBl + " anomalías de cargo detectadas en celdas blancas" : "0 anomalías en celdas blancas");
        sanear.setEnabled(nBl > 0);
        if (nBl == 0 || sesion.isPoliticaEstricta()) {
            sanear.setSelected(false);
        }
        int n = reprocesar.isSelected() ? t.getNBloqueAmarillo() : t.getNVacias();
        ejecutar.setText("Ejecutar Modo 2 · Fasear coherentemente " + Texto.miles(n) + " filas");
    }

    @Override
    protected ModoFaseo crearModo() {
        return new ModoCompletarLogico(reprocesar.isSelected(), sanear.isSelected());
    }
}
