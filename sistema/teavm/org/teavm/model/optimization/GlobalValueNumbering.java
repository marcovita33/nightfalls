package org.teavm.model.optimization;
import org.teavm.model.Program;
/** Sostituisce quella di TeaVM 0.12.3, che riusa in un catch valori calcolati nel try e poi si ferma se in mezzo c'e' un'attesa.
    Non si perde velocita': lo stesso lavoro lo rifa' GCC sul C prodotto. */
public class GlobalValueNumbering implements MethodOptimization {
    public GlobalValueNumbering(boolean eliminate){}
    public boolean optimize(Program program){return false;}
    @Override public boolean optimize(MethodOptimizationContext context,Program program){return false;}
}
