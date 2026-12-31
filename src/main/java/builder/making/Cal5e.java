package builder.making;

import builder.Wincalc;
import java.util.HashSet;
import java.util.Set;

public abstract class Cal5e {

    public Wincalc winc = null;
    public boolean shortPass = false; //false-полный расчёт., true-полный без детал.
    public Set<dataset.Record> variantNuni = new HashSet<dataset.Record>();
    public Set<dataset.Record> variantElems = new HashSet<dataset.Record>();
    public Set<dataset.Record> variantFilter = new HashSet<dataset.Record>();
    public Set<dataset.Record> paramNuni = new HashSet<dataset.Record>();

    public Cal5e(Wincalc winc) {
        this.winc = winc;
    }

    public void prepare() {
        variantNuni.clear();
        variantElems.clear();
        variantFilter.clear();
        paramNuni.clear();
    }
}
