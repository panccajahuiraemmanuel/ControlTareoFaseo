package tareofaseo.ui;

import tareofaseo.motor.ModoDesdeCero;
import tareofaseo.motor.ModoFaseo;
import tareofaseo.sesion.SesionTrabajo;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JRadioButton;

/** Pestaña «1. Fasear semana desde 0». */
public class PanelModo1 extends PanelModoBase {

    private final JRadioButton estructura = new JRadioButton(
            "Estructura de obra (mantiene Operadores 101 e Inducción legítima, re-fasea falsas inducciones en mina)", true);
    private final JRadioButton total = new JRadioButton("Regenerar 100% de la semana desde cero");
    private final JCheckBox confirmar = new JCheckBox("Entiendo que el Modo 1 reescribe la semana completa");
    private final JLabel aviso = new JLabel("<html><span style='color:#b45309'>Con la política estricta activa: el Modo 1 <b>reescribe toda la semana</b>, "
            + "también lo ya cargado. Si solo quieres llenar faltantes usa el Modo 2.</span></html>");

    public PanelModo1(SesionTrabajo sesion, VentanaPrincipal v) {
        super(sesion, v, "Modo 1 · Fasear toda la semana desde cero (bloque semanal coherente)",
                "Reconstruye todo el corte asignando a cada trabajador un único faseo semanal basado en su historial real, su oficio (0 albañiles en Mov. Tierras) y el APU.");
        ButtonGroup g = new ButtonGroup();
        g.add(estructura);
        g.add(total);
        opciones.add(fila(new JLabel("Alcance semanal:"), estructura, total));
        opciones.add(fila(aviso, confirmar));
        confirmar.addActionListener(e -> refrescar());
        ejecutar.setText("Ejecutar Modo 1 · Fasear toda la semana desde cero");
    }

    @Override
    public String titulo() {
        return "1. Fasear semana desde 0";
    }

    @Override
    protected String prefijoModo() {
        return "Modo 1";
    }

    @Override
    protected void actualizarOpciones() {
        boolean estricta = sesion.isPoliticaEstricta();
        aviso.setVisible(estricta);
        confirmar.setVisible(estricta);
        ejecutar.setEnabled(ejecutar.isEnabled() && (!estricta || confirmar.isSelected()));
    }

    @Override
    protected ModoFaseo crearModo() {
        return new ModoDesdeCero(estructura.isSelected());
    }
}
