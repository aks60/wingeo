package builder.param;

import dataset.Record;
import metadb.domain.eSetting;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.making.TRecord;
import common.listener.ListenerAction;
import common.listener.ListenerRecord;
import dataset.Field;
import dataset.Query;
import metadb.domain.eSyspar1;
import java.util.ArrayList;
import metadb.domain.eJoining;
import metadb.domain.eJoinpar1;
import metadb.domain.eJoinvar;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

public class Par5s {

    protected ListenerRecord listener = null;

    protected final int ID = 1;   //Ключ в таблице  
    protected final int GRUP = 3;   //Ключ параметра    
    protected final int TEXT = 2;   //Текст 
    protected Wincalc winc = null;
    public boolean shortPass = false;
    protected String versionPs = eSetting.find(2);
    public HashMap<Integer, String> mapParamTmp = new HashMap<Integer, String>();
    public Record detailRec = null; //текущий элемент детализации
    protected ArrayList<ListenerAction> listenerList = null;

    public Par5s(Wincalc winc) {
        this.winc = winc;
    }

    //Фильтр параметров по умолчанию + выбранных клиентом
    protected boolean filterParamDef(List<Record> paramList) {

        for (Record paramRec : paramList) {
            if (paramRec.getInt(GRUP) < 0) {
                Record syspar1Rec = winc.mapPardef.get(paramRec.getInt(GRUP));
                if (syspar1Rec == null) {
                    return false; //если группы нет
                }
                if (paramRec.getStr(TEXT).equals(syspar1Rec.getStr(eSyspar1.text)) == false) {
                    return false; //если группа есть, а параметр не совпал
                }
            }
        }
        return true;
    }

    //Необработанные параметры
    protected void message(int code) {
//        if (code >= 0) {
//            //if (ParamList.find(code).pass() != 0) {
//            String str = ParamList.find(code).text();
//            System.err.println("Не обработан:  " + code + "-" + str);
//            //}
//        }
    }

    //Необработанные параметры
    protected void message(HashMap<Integer, String> mapParam, int code) {
        if (code >= 0) {
            boolean pass = ParamList.passList.contains(code);
            if (pass == false) {
                System.err.println("ВНИМАНИЕ! ПАРААМЕТР " + code + " VALUE " + mapParam.get(code) + " В РАЗРАБОТКЕ.");
            }
        }
    }

    //Необработанные параметры
    protected void message(TRecord spc, int code) {
        if (code >= 0) {
            boolean pass = ParamList.passList.contains(code);
            if (pass == false) {
                System.err.println("ВНИМАНИЕ! ID " + spc.id + " ПАРААМЕТР " + code + " VALUE " + spc.getParam("-1", code) + " В РАЗРАБОТКЕ.");
            }
        }
    }

    public void listenerFire() {
        for (ListenerAction lp : listenerList) {
            lp.action();
        }
    }

    protected Object calcScript(double q, double l, double h, String script) {
        try {
            Context cx = Context.enter();
            Scriptable scope = cx.initStandardObjects();
            ScriptableObject.putProperty(scope, "Q", q);
            ScriptableObject.putProperty(scope, "L", l);
            ScriptableObject.putProperty(scope, "H", h);
            Object result = cx.evaluateString(scope, script, "<cmd>", 1, null);
            return result;

        } catch (Exception e) {
            System.err.println("Error: Par5s.calcScript() " + e);
        } finally {
            Context.exit();
        }
        return 0;
    }

    protected Object calcScrip2(double Q, double L, double H, String script) {
//        try {
//            JexlEngine jexl = new JexlBuilder().create();
//            JexlExpression expression = jexl.createExpression(script);
//            MapContext context = new MapContext();
//            context.set("Q", Q);
//            context.set("L", L);
//            context.set("H", H);
//            Object result = expression.evaluate(context);
//            if (result == null) {
//                return 0;
//            }
//            return result;
//
//        } catch (Exception e) {
//            System.err.println("Error: Par5s.calcScript() " + e);
//            return 0;
//        }
        return null;
    }

    public static Object joiningFind(int artikl_id1, int artikl_id2, int type, String param) {
        Query qJoining = new Query(eJoining.values()).sql(eJoining.data(), eJoining.artikl_id1, artikl_id1, eJoining.artikl_id2, artikl_id2, "and");
        if (!qJoining.isEmpty()) {
            Query qJoinvar = new Query(eJoinvar.values()).sql(eJoinvar.data(), eJoinvar.joining_id, qJoining.get(0).getInt(eJoining.id), eJoinvar.types, type, "and");
            if (!qJoinvar.isEmpty()) {
                Query qJoinpar1 = new Query(eJoinpar1.values()).sql(eJoinpar1.data(), eJoinpar1.joinvar_id, qJoinvar.get(0).getStr(eJoinvar.id), eJoinpar1.groups_id, param, "and");
                if (!qJoinpar1.isEmpty()) {
                    return qJoinpar1.get(0).get(eJoinpar1.text);
                }
            }
        }
        return null;
    }
}
