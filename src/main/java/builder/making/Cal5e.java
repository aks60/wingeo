package builder.making;

import builder.Wincalc;

public abstract class Cal5e {

    public Wincalc winc = null;
    public int shortPass = 0; //0-полный расчёт., 1-полный без детал. 2-только створки без детализ.

    public Cal5e(Wincalc winc) {
        this.winc = winc;
    }
}
