package tareofaseo.ui;

import tareofaseo.modelo.Mensaje;
import java.util.List;
import javax.swing.JEditorPane;

/** Panel HTML del briefing del asistente (render_briefing). */
public class VistaMensajes extends JEditorPane {

    public VistaMensajes() {
        setContentType("text/html");
        setEditable(false);
    }

    public void mostrar(String titulo, List<Mensaje> mensajes) {
        StringBuilder sb = new StringBuilder("<html><body style='font-family:sans-serif;font-size:11px;background:#0f172a;color:#e2e8f0;padding:6px'>");
        sb.append("<div style='color:#93c5fd;font-weight:bold;margin-bottom:6px'>◉ ").append(tareofaseo.util.Texto.html(titulo)).append("</div>");
        for (Mensaje m : mensajes) {
            sb.append("<table cellpadding='3' width='100%'><tr><td valign='top' width='12' style='color:").append(m.nivel().getColor())
                    .append("'>●</td><td>").append(m.texto());
            if (m.detalle() != null && !m.detalle().isEmpty()) {
                sb.append("<br><span style='color:#94a3b8;font-size:10px'>").append(m.detalle()).append("</span>");
            }
            sb.append("</td></tr></table>");
        }
        sb.append("</body></html>");
        setText(sb.toString());
        setCaretPosition(0);
    }
}
