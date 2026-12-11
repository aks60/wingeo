package builder.model;

import builder.Wincalc;
import dataset.Record;
import metadb.enums.TypeJoin;
import builder.making.TRecord;
import dataset.Query;
import metadb.domain.eArtikl;
import metadb.domain.eJoining;
import metadb.domain.eJoinvar;
import metadb.enums.Layout;
import java.util.List;
import static org.locationtech.jts.algorithm.Angle.angle;
import static org.locationtech.jts.algorithm.Angle.diff;
import org.locationtech.jts.geom.Coordinate;

public class ElemJoining {

    public Record joiningRec = eJoining.up.newRecord(Query.SEL); //для рассчёта тарификации
    public Record joinvarRec = eJoinvar.up.newRecord(Query.SEL); //для рассчёта тарификации    
    private double[] XY = {0, 0}; //точка соединения
    private TypeJoin type = TypeJoin.NONE;      //тип соединения (то что пишет )
    public boolean reflect = false; //зеркальность
    public int vid = 0; //вид соединения ("0-Простое L-обр", "1-Крестовое †-обр") или ("0-Простое T-обр", "1-Крестовое †-обр", "2-Сложное Y-обр)
    public ElemSimple elem1 = null;  //элемент соединения 1
    public ElemSimple elem2 = null;  //элемент соединения 2

    public ElemJoining(ElemSimple elem1, ElemSimple elem2) {
        this.elem1 = elem1;
        this.elem2 = elem2;
        if (this.type != TypeJoin.FLAT) {
            this.XY[0] = elem2.x1();
            this.XY[1] = elem2.y1();
        } else {
            this.XY[0] = elem1.area.getCentroid().getX();
            this.XY[1] = elem1.area.getCentroid().getY();
        }
    }

//    public ElemJoining(boolean reflect, ElemSimple elem1, ElemSimple elem2) {
//        this(elem1, elem2);
//        this.reflect = reflect;
//    }

    public ElemJoining(TypeJoin type, ElemSimple elem1, ElemSimple elem2) {
        this(elem1, elem2);
        this.type = type; //угол варианта вычисл. динамически см. type();         
    }

    public ElemJoining(TypeJoin type, ElemSimple elem1, ElemSimple elem2, double x, double y) {
        this.elem1 = elem1;
        this.elem2 = elem2;
        this.type = type; //угол варианта вычисл. динамически см. type();
        this.XY[0] = x;
        this.XY[1] = y;
    }

    public void addSpecific(TRecord spcAdd) { //добавление спесификаций зависимых элементов
        try {
            if (spcAdd.artiklRec.getStr(eArtikl.code).substring(0, 1).equals("@")) {
                return;
            }
            TRecord spcRec = elem1.spcRec;
            String sideCalc = spcAdd.getParam("null", 11072, 12072);
            if (sideCalc != null && "большей".equals(sideCalc)) {
                spcAdd.width = (elem1.length() > elem2.length()) ? elem1.length() : elem2.length();
            } else if (sideCalc != null && "меньшей".equals(sideCalc)) {
                spcAdd.width = (elem1.length() > elem2.length()) ? elem2.length() : elem1.length();
            } else if (sideCalc != null && "общей".equals(sideCalc)) {
                if (elem1.layout() == Layout.HOR || elem1.layout() == Layout.BOT || elem1.layout() == Layout.TOP) {
                    spcAdd.width = (elem1.x1() > elem2.x1()) ? elem1.x1() - elem2.x2() : elem2.x1() - elem1.x2();
                } else if (elem1.layout() == Layout.VER || elem1.layout() == Layout.RIG || elem1.layout() == Layout.LEF) {
                    spcAdd.width = (elem1.y1() > elem2.y1()) ? elem1.y1() - elem2.y2() : elem2.y1() - elem1.y2();
                }
            }
            spcAdd.count = UPar.to_11030_12060_14030_15040_25060_33030_34060_38030_39060(spcAdd); //кол. ед. с учётом парам. 
            spcAdd.count += UPar.to_11050(spcAdd, this); //кол. ед. с шагом
            spcAdd.width += UPar.to_12050_15050_34051_39020(spcAdd); //поправка мм

            if (List.of(1, 3, 5).contains(spcAdd.artiklRec.getInt(eArtikl.level1))) {
                //spcAdd.width += elem1.length();
                spcAdd.width += spcRec.width;
            }
            UPar.to_12075_34075_39075(elem1, spcAdd); //углы реза
            spcAdd.width = UPar.to_12065_15045_25040_34070_39070(spcAdd); //длина мм       
            spcAdd.width = spcAdd.width * UPar.to_12030_15030_25035_34030_39030(spcAdd);//"[ * коэф-т ]"
            spcAdd.width = spcAdd.width / UPar.to_12040_15031_25036_34040_39040(spcAdd);//"[ / коэф-т ]"
            spcAdd.count = UPar.to_11070_12070_33078_34078(spcAdd); //ставить однократно

            elem1.spcRec.spcList.add(spcAdd);

        } catch (Exception e) {
            System.err.println("Error: ElemJoinning.addSpecific() " + e);
        }
    }

    public String name() {
        if (joiningRec.get(1) != null) {
            String name1 = eArtikl.data().stream().filter(rec -> rec.getInt(eArtikl.id) == elem1.artiklRecAn.getInt(eArtikl.id)).findFirst().orElse(eArtikl.up.newRecord(Query.SEL)).getStr(eArtikl.code);
            String name2 = eArtikl.data().stream().filter(rec -> rec.getInt(eArtikl.id) == elem2.artiklRecAn.getInt(eArtikl.id)).findFirst().orElse(eArtikl.up.newRecord(Query.SEL)).getStr(eArtikl.code);
            return name1 + " ? " + name2;
        }
        return "";
    }

    //Точка соединения
    public void setXY(double x, double y) {
        XY[0] = x;
        XY[1] = y;
    }

    //Точка соединения
    public double[] getXY() {
        return XY;
    }

    //Тип соединения
    public TypeJoin type() {
        if(type == TypeJoin.ANG1 && reflect == true) {
            return TypeJoin.ANG2;
        } else if(type == TypeJoin.ANG2 && reflect == true) {
           return TypeJoin.ANG1; 
        } else {
            return type;
        }
//        if (type == TypeJoin.ANGL) {
//            int lev1 = elem1.artiklRec.getInt(eArtikl.level1);
//            int lev2 = elem2.artiklRec.getInt(eArtikl.level2);
//
//            if ((lev1 == 1 && (lev2 == 1 || lev2 == 2)) == false) {
//                double ang1 = UGeo.anglHor(elem1.x1(), elem1.y1(), elem1.x2(), elem1.y2());
//                double ang2 = UGeo.anglHor(elem2.x1(), elem2.y1(), elem2.x2(), elem2.y2());
//
//                if ((ang1 == -90 && ang2 == 180) || (ang1 == 90 && ang2 == 0)) {
//                    return TypeJoin.ANG1;
//
//                } else if ((ang1 == 0 && ang2 == -90) || (ang1 == 180 && ang2 == 90)) {
//                    return TypeJoin.ANG2;
//                } else {
//                    return TypeJoin.ANGL;
//                }
//            }
//        }
//        return type;
    }

    //Тип соединения
    public void property(TypeJoin v, boolean reflect) {
        this.type = v;
        this.reflect = reflect;
    }

    //Угол неориентированный между профилями
    public Double angleBetween() {
        double c1 = angle(new Coordinate(elem1.x2(), elem1.y2()), new Coordinate(elem1.x1(), elem1.y1()));
        double c2 = angle(new Coordinate(elem2.x2(), elem2.y2()), new Coordinate(elem2.x1(), elem2.y1()));
        return Math.toDegrees(diff(c1, c2));
    }

    public String toString() {
        return "type=" + this.type + " name=" + type.name
                + ",  elem1=(" + elem1.id + " " + elem1.type + " " + elem1.layout() + ")"
                + ",  elem2=(" + elem2.id + " " + elem2.type + " " + elem2.layout() + ")";
    }
}
