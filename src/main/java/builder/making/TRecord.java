package builder.making;

import dataset.Record;
import metadb.domain.eArtikl;
import metadb.domain.eColor;
import metadb.enums.UseUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Vector;
import builder.model.ElemSimple;
import builder.model.UPar;
import java.util.List;

/**
 * Спецификация элемента окна
 */
public class TRecord {

    public ArrayList<TRecord> spcList = new ArrayList<TRecord>(); //список составов, фурнитур и т. д.  
    public HashMap<Integer, String> mapParam = null;  //параметры спецификации
    public ElemSimple elem5e = null;  //элемент пораждающий спецификацию (контейнер)
    public Record variantRec = null;  //вариант в конструктиве
    public Record detailRec = null;  //детализация в конструктиве

    public Record artiklRec = null;  //артикул элемента
    public Record artdetRec[] = {null, null, null};  //текстуры артикула

    public double id = -1; //ID
    public String place = "---";  //Место размешения
    public String code = "-";  //Артикул
    public String name = "-";  //Наименование
    public int colorID1 = -3;  //Осн.текстура
    public int colorID2 = -3;  //Внутр.текстура
    public int colorID3 = -3;  //Внешн.текстура
    public double width = 0;  //Длина
    public double height = 0;  //Ширина
    public double weight = 0;  //Масса
    public double anglCut0 = 0;  //Угол1
    public double anglCut1 = 0;  //Угол2
    public double anglHoriz = 0; // Угол к горизонту    
    public double count = 1;  //Кол. единиц
    public int unit = 0;  //Ед.изм   
    public double waste = 0;  //Процент отхода см. eArtikl.otx_norm     
    public double quant1 = 0;  //Количество без отхода
    public double quant2 = 0;  //Количество (с отх./без отх.)
    public double costprice = 0;  //Себестоимость   
    public double price = 0;  //Цена за единицу измерения
    public double cost1 = 0;  //Стоимость без скидки менеджера
    public double cost2 = 0;  //Стоимость со скидкой менеджера

    public TRecord() {
    }

    public TRecord(TRecord spec) {
        this.id = spec.id;
        this.place = spec.place;
        this.code = spec.code;
        this.artiklRec = spec.artiklRec;
        this.variantRec = spec.variantRec;
        this.detailRec = spec.detailRec;
        this.name = spec.name;
        this.colorID1 = spec.colorID1;
        this.colorID2 = spec.colorID2;
        this.colorID3 = spec.colorID3;
        this.width = spec.width;
        this.height = spec.height;
        this.weight = spec.weight;
        this.anglCut0 = spec.anglCut0;
        this.anglCut1 = spec.anglCut1;
        this.count = spec.count;
        this.unit = spec.unit;
        this.quant1 = spec.quant1;
        this.waste = spec.waste;
        this.quant2 = spec.quant2;
        this.costprice = spec.costprice;
        this.price = spec.price;
        this.cost1 = spec.cost1;
        this.cost2 = spec.cost2;
        this.anglHoriz = spec.anglHoriz;
        this.mapParam = spec.mapParam;
        this.elem5e = spec.elem5e;
    }

    public TRecord(double id, ElemSimple elem5e) {
        ++elem5e.winc.nppID;
        this.id = id;
        this.elem5e = elem5e;
        this.mapParam = new HashMap<Integer, String>();
    }

    public TRecord(String place, Record artiklRec, ElemSimple elem5e, HashMap<Integer, String> mapParam) {
        this.id = ++elem5e.winc.nppID;
        this.elem5e = elem5e;
        this.mapParam = mapParam;
        this.place = place;
        artiklRec(artiklRec);
    }

    public TRecord(String place, Record detailRec, Record artiklRec, ElemSimple elem5e, HashMap<Integer, String> mapParam) {
        this.id = ++elem5e.winc.nppID;
        this.elem5e = elem5e;
        this.mapParam = mapParam;
        this.detailRec = detailRec;
        this.place = place;
        artiklRec(artiklRec);
    }

//    public TRecord(String place, Record variantRec, Record detailRec, Record artiklRec, ElemSimple elem5e, HashMap<Integer, String> mapParam) {
//        this.id = ++elem5e.winc.nppID;
//        this.elem5e = elem5e;
//        this.mapParam = mapParam;
//        this.variantRec = variantRec;
//        this.detailRec = detailRec;
//        this.place = place;
//        artiklRec(artiklRec);
//    }

    public TRecord(String place, double id, Record detailRec, Record artiklRec, HashMap<Integer, String> mapParam) {
        this.id = id;
        this.mapParam = mapParam;
        this.detailRec = detailRec;
        this.place = place;
        artiklRec(artiklRec);
    }

    public void artiklRec(Record artiklRec) {
        this.code = artiklRec.getStr(eArtikl.code);
        this.name = artiklRec.getStr(eArtikl.name);
        this.waste = artiklRec.getDbl(eArtikl.otx_norm);
        this.unit = artiklRec.getInt(eArtikl.unit);
        this.artiklRec = artiklRec;
    }
    
    public void constructive(Record variantRec, Record detailRec) {
        this.variantRec = variantRec;
        this.detailRec = detailRec;        
    }

    public void color(int colorID1, int colorID2, int colorID3) {
        this.colorID1 = colorID1;
        this.colorID2 = colorID2;
        this.colorID3 = colorID3;
    }

    public void copy(TRecord spec) {
        this.id = spec.id;
        this.place = spec.place;
        this.code = spec.code;
        this.artiklRec = spec.artiklRec;
        this.detailRec = spec.detailRec;
        this.name = spec.name;
        this.colorID1 = spec.colorID1;
        this.colorID2 = spec.colorID2;
        this.colorID3 = spec.colorID3;
        this.width = spec.width;
        this.height = spec.height;
        this.weight = spec.weight;
        this.anglCut0 = spec.anglCut0;
        this.anglCut1 = spec.anglCut1;
        this.count = spec.count;
        this.unit = spec.unit;
        this.quant1 = spec.quant1;
        this.waste = spec.waste;
        this.quant2 = spec.quant2;
        this.costprice = spec.costprice;
        this.price = spec.price;
        this.cost1 = spec.cost1;
        this.cost2 = spec.cost2;
        this.anglHoriz = spec.anglHoriz;
        this.mapParam = spec.mapParam;
        this.elem5e = spec.elem5e;
    }

    public List httpRecord() {
        return List.of(id, place, code, name, colorID1, colorID2, colorID3, width, height, weight, anglCut0,
                anglCut1, anglHoriz, count, unit, waste, quant1, quant2, costprice, price, cost1, cost2);
    }
    
    public Vector getVector(int npp) {
        double elemID = (elem5e == null) ? 0 : elem5e.id;
        double height2 = (elem5e != null && elem5e.h() != null && artiklRec != null && artiklRec.getInt(eArtikl.level1) == 1 && artiklRec.getInt(eArtikl.level2) == 1)
                ? (Math.pow(elem5e.winc.width() / 2, 2) + Math.pow(elem5e.h(), 2)) / (2 * elem5e.h()) : height;

        return new Vector(List.of(npp, id, elemID, place, code, name, eColor.find(colorID1).getStr(eColor.name), eColor.find(colorID2).getStr(eColor.name),
                eColor.find(colorID3).getStr(eColor.name), width, height2, weight, anglCut0, anglCut1, anglHoriz,
                count, UseUnit.getName(unit), waste, quant2, costprice, price, cost1, cost2));
    }

    public void setAnglCut(double angl0, double angl1) {
        this.anglCut0 = angl0;
        this.anglCut1 = angl1;
    }

    public String getParam(Object def, int... p) {
        return UPar.getParam(def, mapParam, p);
    }

    public static void write_csv(ArrayList<TRecord> spcList) {
        //См. историю
    }

    public static void write_txt(ArrayList<TRecord> specList) {
        //См. историю
    }

    public boolean equals(Object obj) {
        if (obj instanceof TRecord) {
            return this.id == ((TRecord) obj).id;
        } else {
            return super.equals(obj);
        }
    }

//    public String toString() {
//        return code + " - " + name;
//    }
}
