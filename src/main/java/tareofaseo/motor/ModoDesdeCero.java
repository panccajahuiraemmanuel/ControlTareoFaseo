package tareofaseo.motor;

import tareofaseo.analisis.ResultadoTareo;
import tareofaseo.modelo.BaseDatosTareo;
import tareofaseo.modelo.Catalogo;
import tareofaseo.modelo.RegistroTareo;
import tareofaseo.reglas.ReglasEtiqueta;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Modo 1 · Fasear toda la semana desde cero con un único faseo por trabajador (ejecutar_modo_desde_cero). */
public class ModoDesdeCero extends ModoFaseo {

    private final boolean mantenerOperadoresEInduccion;

    public ModoDesdeCero(boolean mantenerOperadoresEInduccion) {
        this.mantenerOperadoresEInduccion = mantenerOperadoresEInduccion;
    }

    @Override
    public String nombre() {
        return "Modo 1 · Semana completa desde 0";
    }

    @Override
    protected Set<Integer> seleccionarObjetivo(BaseDatosTareo df, ResultadoTareo tareo, LocalDate corte) {
        Set<Integer> obj = new HashSet<>();
        for (RegistroTareo r : df.delCorte(corte)) {
            // Operadores e Inducción legítima (p. ej. Antauta) se respetan; una falsa inducción en mina se re-fasea
            boolean yaFijo = !r.esFaseoVacio()
                    && (Catalogo.OPERADORES.equals(r.getFaseo()) || Catalogo.INDUCCION.equals(r.getFaseo()))
                    && !ReglasEtiqueta.esFalsaInduccion(r, df.isTieneEtiqueta());
            if (!mantenerOperadoresEInduccion || !yaFijo) {
                obj.add(r.getFilaExcel());
            }
        }
        return obj;
    }

    @Override
    protected void asignar(List<BloqueSemanal> bloques, Contexto ctx) {
        for (BloqueSemanal b : bloques) {
            SelectorFaseoSemanal.Decision d = selector.elegir(b.categoria(), b.hh(), b.regla(), ctx.tareo().perfil(b.dniKey()), ctx.contabilidad());
            for (RegistroTareo r : b.filas()) {
                ctx.estado().decidir(r.getFilaExcel(), d.faseo(), "Modo 1 · " + d.motivo(), d.confianza());
            }
            ctx.estado().registrarTraza(b.dniKey(), d.traza());
            ctx.contabilidad().sumar(d.faseo(), b.categoria(), b.hh());
        }
    }
}
