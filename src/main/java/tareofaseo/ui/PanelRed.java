package tareofaseo.ui;

import tareofaseo.ia.LecturaRed;
import tareofaseo.ia.MetricasRed;
import tareofaseo.ia.PaqueteRed;
import tareofaseo.modelo.Mensaje;
import tareofaseo.motor.ModoFaseo;
import tareofaseo.motor.ModoRedNeuronal;
import tareofaseo.sesion.SesionTrabajo;
import tareofaseo.util.Tabla;
import tareofaseo.util.Texto;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;

/** Pestaña «🧠 Red neuronal · Modo 3»: entrenamiento, métricas honestas, lectura del corte y re-faseo con la red. */
public class PanelRed extends PanelModoBase {

    private final JSpinner epocas = numero(30, 5, 100, 5);
    private final JSpinner ocultas = numero(64, 16, 256, 16);
    private final JSpinner maxCortes = numero(12, 3, 40, 1);
    private final JButton entrenar = new JButton("Entrenar red");
    private final JLabel metricas = new JLabel(" ");
    private final TablaDatos curva = new TablaDatos();
    private final TablaDatos porClase = new TablaDatos();
    private final TablaDatos lectura = new TablaDatos();
    private final VistaMensajes lecturaTxt = new VistaMensajes();
    private final JRadioButton aVacias = new JRadioButton("Solo vacías, amarillas y falsas inducciones", true);
    private final JRadioButton aAnomalias = new JRadioButton("Además, filas que la red considera anómalas");
    private final JRadioButton aSemana = new JRadioButton("Re-fasear toda la semana (ignora lo cargado; mantiene operadores)");

    public PanelRed(SesionTrabajo sesion, VentanaPrincipal v) {
        super(sesion, v, "Modo 3 · Volver a fasear con la red", "Necesita el APU para calcular la brecha de HH por frente.");
        ButtonGroup g = new ButtonGroup();
        g.add(aVacias);
        g.add(aAnomalias);
        g.add(aSemana);
        opciones.add(fila(new JLabel("Alcance:"), aVacias, aAnomalias, aSemana));
        ejecutar.setText("Ejecutar Modo 3 · Re-fasear con red neuronal");
        Tema.primario(entrenar);
        entrenar.addActionListener(e -> entrenar());

        JPanel arq = new JPanel(new BorderLayout());
        arq.add(seccion("Red neuronal de faseo", "Aprende de tus semanas anteriores qué faseo corresponde a cada trabajador-día. Entradas: puesto, categoría, "
                + "etiqueta, área, día, historial, faseo del corte anterior y el resto de su semana (con dropout del 40%). Capa oculta ReLU → softmax, "
                + "Adam + L2 + pesos por clase. Solo aprende de filas limpias y las reglas de oficio son la máscara final."), BorderLayout.NORTH);
        arq.add(fila(etiquetado("Épocas", epocas), etiquetado("Neuronas ocultas", ocultas), etiquetado("Cortes de entrenamiento", maxCortes), entrenar),
                BorderLayout.CENTER);
        arq.add(metricas, BorderLayout.SOUTH);
        JTabbedPane det = new JTabbedPane();
        det.addTab("Lectura del corte", new JPanel(new BorderLayout()) {
            {
                JScrollPane s = new JScrollPane(lecturaTxt);
                s.setPreferredSize(new Dimension(400, 120));
                add(s, BorderLayout.NORTH);
                add(lectura.conScroll(), BorderLayout.CENTER);
            }
        });
        det.addTab("Curva de aprendizaje", curva.conScroll());
        det.addTab("Calidad por faseo", porClase.conScroll());
        det.setPreferredSize(new Dimension(900, 260));

        Component norteModo = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.NORTH);
        Component centro = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.CENTER);
        remove(norteModo);
        remove(centro);
        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(arq, BorderLayout.NORTH);
        arriba.add(det, BorderLayout.CENTER);
        arriba.add(norteModo, BorderLayout.SOUTH);
        add(columna(arriba, (javax.swing.JComponent) centro), BorderLayout.CENTER);
        ((javax.swing.JComponent) centro).setPreferredSize(new Dimension(900, 500));
    }

    @Override
    public String titulo() {
        return "🧠 Red neuronal · Modo 3";
    }

    @Override
    protected String prefijoModo() {
        return "Modo 3";
    }

    @Override
    protected boolean disponible() {
        return sesion.listos() && sesion.getRedVigente() != null;
    }

    @Override
    protected void actualizarOpciones() {
        entrenar.setEnabled(sesion.hayBaseDatos());
        if (sesion.getTareo() != null) {
            entrenar.setText("Entrenar red para el corte " + sesion.getTareo().getUltimoCorteTexto());
        }
        PaqueteRed pk = sesion.getRedVigente();
        if (pk == null) {
            metricas.setText(sesion.isRedDesactualizada() ? "La BD o el corte cambiaron desde el último entrenamiento: vuelve a entrenar la red." : " ");
            curva.mostrar(Tabla.vacia());
            porClase.mostrar(Tabla.vacia());
            lectura.mostrar(Tabla.vacia());
            lecturaTxt.mostrar("Lectura de la red sobre el corte", List.of());
            return;
        }
        MetricasRed mt = pk.getMetricas();
        String txt = "<html>Filas de entrenamiento <b>" + Texto.miles(mt.getNEntrenamiento()) + "</b> · Faseos que aprendió <b>" + pk.getClases().size()
                + "</b> · Acierto (semana conocida) <b>" + pct(mt.getAccConContexto()) + "</b> · Acierto (semana vacía) <b>" + pct(mt.getAccSinContexto())
                + "</b> · Top-2 (semana vacía) <b>" + pct(mt.getTop2SinContexto()) + "</b> · Regla simple <b>" + pct(mt.getAccBaseline()) + "</b>";
        if (mt.tieneValidacion()) {
            double gana = mt.getAccSinContexto() - mt.getAccBaseline();
            txt += "<br>Validación honesta: entrené sin el corte " + mt.getCorteValidacion() + " y le pedí que lo adivine (" + Texto.miles(mt.getNValidacion())
                    + " filas). Sin ver la semana, la red " + (gana > 0 ? "supera" : "no supera") + " en " + Texto.fijo(Math.abs(gana) * 100, 1)
                    + " pts a la regla «su faseo más frecuente».";
        }
        metricas.setText(txt + "</html>");
        curva.mostrar(pk.getCurva());
        porClase.mostrar(mt.getPorClase() == null ? Tabla.vacia() : mt.getPorClase());
        LecturaRed lr = LecturaRed.calcular(sesion.getBd(), sesion.getCorteTrabajo(), pk, sesion.getTareo().getHistorico());
        lecturaTxt.mostrar("Lectura de la red sobre el corte", List.of(
                Mensaje.info("Para el corte " + sesion.getTareo().getUltimoCorteTexto() + ", la red marca <b>" + lr.filasAtipicas()
                        + "</b> filas con un faseo muy improbable (menos de 5%, con otra opción por encima de 70%).",
                        "Puedes verlas en «Auditoría semanal» con «Usar red neuronal», o re-fasearlas abajo con el alcance «Además, filas anómalas»."),
                Mensaje.info("Celdas vacías del corte: <b>" + lr.celdasVacias() + "</b> · las HH esperadas incluyen lo que la red predice para ellas.", "")));
        lectura.mostrar(lr.comparacion());
    }

    private static String pct(double v) {
        return Double.isNaN(v) ? "—" : Texto.fijo(v * 100, 1) + "%";
    }

    private void entrenar() {
        int ep = (int) valor(epocas);
        int hid = (int) valor(ocultas);
        int mc = (int) valor(maxCortes);
        enSegundoPlano("Entrenando la red con las semanas anteriores…", () -> sesion.entrenarRed(ep, hid, mc), pk -> {
            if (pk == null) {
                aviso("No hay suficiente historial limpio (se necesitan al menos 2 cortes previos con faseos válidos).");
            }
            refrescar();
            revalidate();
        });
    }

    @Override
    protected ModoFaseo crearModo() {
        ModoRedNeuronal.Alcance a = aSemana.isSelected() ? ModoRedNeuronal.Alcance.SEMANA
                : aAnomalias.isSelected() ? ModoRedNeuronal.Alcance.ANOMALIAS : ModoRedNeuronal.Alcance.VACIAS;
        return new ModoRedNeuronal(sesion.getRedVigente(), a);
    }
}
