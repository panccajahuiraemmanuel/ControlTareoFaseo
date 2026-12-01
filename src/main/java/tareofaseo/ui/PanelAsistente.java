package tareofaseo.ui;

import tareofaseo.asistente.AsistenteFaseo;
import tareofaseo.modelo.Mensaje;
import tareofaseo.motor.ResultadoFaseo;
import tareofaseo.sesion.SesionTrabajo;
import tareofaseo.util.Tabla;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;

/** Pestaña «◉ Asistente»: indicadores, briefing, consola de consultas y razonamiento por trabajador. */
public class PanelAsistente extends PanelSeccion {

    private final AsistenteFaseo asistente;
    private final VistaMensajes briefing = new VistaMensajes();
    private final VistaMensajes respuesta = new VistaMensajes();
    private final TablaDatos tablaRespuesta = new TablaDatos();
    private final TablaDatos razonamiento = new TablaDatos();
    private final JLabel indicadores = new JLabel();
    private final JLabel notaRespuesta = new JLabel();
    private final JTextField consulta = new JTextField(36);

    public PanelAsistente(SesionTrabajo sesion, VentanaPrincipal v) {
        super(sesion, v);
        this.asistente = new AsistenteFaseo(sesion);
        JButton preguntar = new JButton("Preguntar");
        Tema.primario(preguntar);
        preguntar.addActionListener(e -> responder());
        consulta.addActionListener(e -> responder());

        JPanel consola = new JPanel(new BorderLayout(4, 4));
        consola.add(new JPanel(new BorderLayout()) {
            {
                add(seccion("Consola", "Escribe un DNI o un nombre, o pregunta por «auditoría», «capataz», «anomalías», «inducción», «cobertura», «revisar» o «resumen»."),
                        BorderLayout.NORTH);
                add(fila(consulta, preguntar), BorderLayout.CENTER);
            }
        }, BorderLayout.NORTH);
        JSplitPane resp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(respuesta), tablaRespuesta.conScroll());
        resp.setResizeWeight(0.5);
        consola.add(resp, BorderLayout.CENTER);
        consola.add(notaRespuesta, BorderLayout.SOUTH);

        JScrollPane sb = new JScrollPane(briefing);
        sb.setPreferredSize(new Dimension(600, 300));
        JSplitPane arriba = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sb, consola);
        arriba.setResizeWeight(0.5);
        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(new JLabel("<html><b>Razonamiento completo por trabajador</b></html>"), BorderLayout.NORTH);
        abajo.add(razonamiento.conScroll(), BorderLayout.CENTER);
        JSplitPane todo = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        todo.setResizeWeight(0.6);
        add(indicadores, BorderLayout.NORTH);
        add(todo, BorderLayout.CENTER);
    }

    @Override
    public String titulo() {
        return "◉ Asistente";
    }

    @Override
    public void refrescar() {
        List<Mensaje> m = new ArrayList<>();
        if (!sesion.listos()) {
            m.add(Mensaje.info("Esperando archivos. Carga la BD de mano de obra y el APU con los botones de arriba.",
                    "Cuando los tenga, te diré qué encontré, qué voy a decidir y dónde tengo dudas."));
            if (sesion.getTareo() != null || sesion.getApu() != null) {
                m.addAll(asistente.briefing(sesion.getTareo(), sesion.getApu(), null));
            }
            indicadores.setText(" ");
            razonamiento.mostrar(Tabla.vacia());
        } else {
            ResultadoFaseo res = sesion.getResultado();
            Tabla raz = res == null ? Tabla.vacia() : res.getRazonamiento();
            long nRev = raz.getFilas().stream().filter(r -> "Revisar".equals(r.get("Estado"))).count();
            double conf = raz.getFilas().stream().mapToDouble(r -> r.get("Confianza") instanceof Number n ? n.doubleValue() : 0).average().orElse(Double.NaN);
            var t = sesion.getTareo();
            indicadores.setText("<html><table cellpadding='6'><tr>" + celda("Corte", t.getUltimoCorteTexto())
                    + celda("Filas por fasear", tareofaseo.util.Texto.miles(t.getNBloqueAmarillo()))
                    + celda("Anomalías de oficio", String.valueOf(t.getAnomaliasAmarillas().tamanio() + t.getAnomaliasBlancas().tamanio()))
                    + celda("Confianza media", Double.isNaN(conf) ? "—" : tareofaseo.util.Texto.fijo(conf, 0))
                    + celda("Por revisar", res == null ? "—" : String.valueOf(nRev)) + "</tr></table></html>");
            m.addAll(asistente.briefing());
            if (res == null) {
                m.add(Mensaje.info("<b>Siguiente paso:</b> ejecuta el Modo 2 si solo quieres completar las celdas amarillas, o el Modo 1 si quieres regenerar la semana entera.", ""));
            }
            razonamiento.mostrar(raz);
        }
        briefing.mostrar("Briefing del asistente", m);
    }

    private static String celda(String l, String v) {
        return "<td style='border:1px solid #cbd5e1'><small>" + l + "</small><br><b style='font-size:14px'>" + v + "</b></td>";
    }

    private void responder() {
        if (!sesion.hayBaseDatos()) {
            return;
        }
        String q = consulta.getText();
        enSegundoPlano("Pensando…", () -> asistente.responder(q), r -> {
            if (r == null) {
                return;
            }
            respuesta.mostrar(r.titulo(), r.mensajes());
            tablaRespuesta.mostrar(r.tabla() == null ? Tabla.vacia() : r.tabla());
            notaRespuesta.setText(r.nota() == null ? " " : "<html>" + r.nota() + "</html>");
        });
    }
}
