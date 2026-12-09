package builder.making;

import dataset.Record;
import metadb.domain.eJoining;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.AreaStvorka;
import builder.model.ElemCross;
import builder.model.ElemJoining;
import builder.model.ElemSimple;
import builder.model.UGeo;
import builder.param.JoiningDet;
import builder.param.JoiningVar;
import common.UCom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import metadb.domain.eArtikl;
import metadb.domain.eJoindet;
import metadb.domain.eJoinpar1;
import metadb.domain.eJoinvar;
import metadb.domain.eSysprof;
import metadb.enums.Type;
import metadb.enums.TypeJoin;
import org.locationtech.jts.algorithm.PointLocation;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineSegment;
import org.locationtech.jts.geom.LineString;

//Соединения
public class TJoining extends Cal5e {

    public List<Record> joiningLst = new ArrayList<Record>();
    public List<Record> joinvarLst = null;
    public List<Record> joinparLst = null;

    public JoiningVar joiningVar = null;
    public JoiningDet joiningDet = null;
    private HashMap<String, Object> mapProfile = new HashMap<String, Object>();
    private HashMap<ElemJoining, Integer> mapJoinvar = new HashMap<ElemJoining, Integer>();

    public TJoining(Wincalc winc, boolean shortPass) {
        super(winc);
        joiningVar = new JoiningVar(winc);
        joiningDet = new JoiningDet(winc);
        this.shortPass = shortPass;
    }

    //Только список профилей системы и аналогов
    public void prepare() {

        final List<Integer> pkKeys = eSysprof.data().stream().filter(rec
                -> rec.getInt(eSysprof.systree_id) == winc.nuni).toList()
                .stream().map(rec -> rec.getInt(eSysprof.artikl_id)).toList();
        if (pkKeys.isEmpty() == false) {

            final List<Record> joiningLst1 = eJoining.data().stream().filter(rec
                    -> pkKeys.contains(rec.getInt(eJoining.artikl_id1))
                    && pkKeys.contains(rec.getInt(eJoining.artikl_id2))).toList();
            joiningLst.addAll(joiningLst1);

            final List<String> stKeys = joiningLst.stream().filter(rec -> rec.get(eJoining.is_main) != null
                    && rec.get(eJoining.analog) != null && rec.getInt(eJoining.is_main) >>> 8 == 1)
                    .map(rec -> rec.getStr(eJoining.analog)).toList();
            if (stKeys.isEmpty() == false) {
                final List<Record> joiningLst2 = eJoining.data().stream().filter(rec
                        -> stKeys.contains(rec.getInt(eJoining.analog))).toList();
                joiningLst.addAll(joiningLst2);
            }

            final List<Integer> fkKeys = joiningLst.stream().map(rec -> rec.getInt(eJoining.id)).toList();
            joinvarLst = eJoinvar.data().stream().filter(rec -> fkKeys.contains(rec.getInt(eJoinvar.joining_id))).collect(Collectors.toList());
            Collections.sort(joinvarLst, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

            final List<Integer> pkVar = joinvarLst.stream().map(rec -> rec.getInt(eJoinvar.id)).toList();
            joinparLst = eJoinpar1.data().stream().filter(rec -> pkVar.contains(rec.getInt(eJoinpar1.joinvar_id))).collect(Collectors.toList());
        }
    }

    //false -полный расчёт., true -без детализации
    public void join() {
        try {

            //Цикл по списку соединений
            for (ElemJoining elemJoin : winc.listJoin) {

                ElemSimple joinElem1 = elemJoin.elem1;
                ElemSimple joinElem2 = elemJoin.elem2;
                //if (shortPass == 2 && (joinElem1.type != Type.STV_SIDE && joinElem2.type != Type.STV_SIDE)) {
                //    continue;
                //}

                int id1 = joinElem1.artiklRecAn.getInt(eArtikl.id);
                int id2 = joinElem2.artiklRecAn.getInt(eArtikl.id);
                Record joiningRec1 = eJoining.find(id1, id2);
                Record joiningRec2 = null;

                //Список вариантов соединения для артикула1 и артикула2
                //final int ID = joiningRec1.getInt(eJoining.id);
                //List<Record> joinvar2List = joinvarList.stream().filter(rec -> ID == rec.getInt(eJoining.id)).toList();
                List<Record> joinvarList = eJoinvar.filter(joiningRec1.getInt(eJoining.id));

                //Если неудача, ищем в аналоге соединения
                if (joinvarList.isEmpty() == true && joiningRec1.getStr(eJoining.analog).isEmpty() == false) {
                    joiningRec2 = eJoining.find2(joiningRec1.getStr(eJoining.analog));
                    joinvarList = eJoinvar.filter(joiningRec2.getInt(eJoining.id));
                }
                //Если неудача то ищем зеркальность (только для дверей)
                if (winc.root.type == Type.DOOR && joinvarList.isEmpty()) {
                    joiningRec1 = eJoining.find(id2, id1);
                    joinvarList = eJoinvar.filter(joiningRec1.getInt(eJoining.id));
                }
                Collections.sort(joinvarList, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

                //Цикл по вариантам соединения
                for (Record joinvarRec : joinvarList) {
                    boolean go = false;
                    int typeID = joinvarRec.getInt(eJoinvar.types);

                    if (elemJoin.type().id == typeID) { //если варианты соединения совпали
                        go = true;
                    } else if (joinvarRec.getInt(eJoinvar.mirr) == 1) { //когда включена зеркальность
                        if (winc.root.type == Type.DOOR && (typeID == 30 || typeID == 31)
                                && (elemJoin.type().id == 30 || elemJoin.type().id == 31)) {
                            go = true;
                        }
                    }
                    if (go == true) {
                        //ФИЛЬТР вариантов  
                        if (joiningVar.filter(elemJoin, joinvarRec) == true) {

                            //Если в проверочных парам. успех,
                            //выполним установочные параметры
                            joiningVar.listenerFire();

                            //Накопление данных для запуска детализации
                            if (shortPass == false) {
                                mapJoinvar.put(elemJoin, joinvarRec.getInt(eJoinvar.id));
                            }

                            //Сохраним подхоящий вариант соединения из таблиц bd                           
                            elemJoin.type(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)));
                            elemJoin.joiningRec = joiningRec1;
                            elemJoin.joinvarRec = joinvarRec;

                            break; //если текущий вариант совпал
                        }
                    }
                }
            }

            //Детализация
            if (shortPass == false) {
                detal();
            }

        } catch (Exception e) {
            System.err.println("Error: Joining.join(geom) " + e);
        }
    }

    public void detal() {

        for (Map.Entry<ElemJoining, Integer> entry : mapJoinvar.entrySet()) {

            ElemJoining elemJoin = entry.getKey();
            Integer key = entry.getValue();
            List<Record> joindetList = eJoindet.filter(key);

            //Цикл по детализации соединений
            for (Record joindetRec : joindetList) {
                HashMap<Integer, String> mapParam = new HashMap<Integer, String>(); //тут накапливаются параметры

                //ФИЛЬТР детализации 
                if (joiningDet.filter(mapParam, elemJoin, joindetRec) == true) {
                    Record artiklRec = eArtikl.find(joindetRec.getInt(eJoindet.artikl_id), false);
                    TRecord spcAdd = new TRecord("СОЕД", joindetRec, artiklRec, elemJoin.elem1, mapParam);

                    //Подбор текстуры
                    if (UColor.choiceFromArtOrSeri(spcAdd)) {
                        elemJoin.addSpecific(spcAdd);
                    }
                }
            }
        }
    }

    //L - угловое
    public void joinL(Geometry geom) {
        try {
            {
                Set<Double> hs = new HashSet<Double>();
                Coordinate[] coo = geom.getCoordinates();

                //Цыкл по точкам вершин геометрии
                for (int index = 1; index < coo.length; ++index) {
                    if (hs.add(coo[index].z)) {

                        boolean b = true;
                        double elemID1 = coo[index - 1].z;
                        double elemID2 = coo[index].z;
                        ElemSimple elem1 = winc.listElem.stream().filter(el -> elemID1 == el.id).findFirst().get();
                        ElemSimple elem2 = winc.listElem.stream().filter(el -> elemID2 == el.id).findFirst().get();
                        int artiklID1 = elem1.artiklRec.getInt(eArtikl.id);
                        int artiklID2 = elem2.artiklRec.getInt(eArtikl.id);
                        int countJoin = winc.listJoin.size();
                        ElemJoining elemJoin = new ElemJoining(TypeJoin.ANGL, elem1, elem2);

                        //Цыкл по соединениям
                        for (Record joiningRec : joiningLst) {
                            if (artiklID1 == joiningRec.getInt(eJoining.artikl_id1) && artiklID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                                //Цыкл по вариантам
                                for (Record joinvarRec : joinvarLst) {
                                    if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                                        //Цыкл по параметрам
                                        for (Record joinparRec : joinparLst) {
                                            //Фильтр вариантов
                                            if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                                b = joiningVar.filter(elemJoin, joinvarRec);
                                                if (b == false) {
                                                    break;
                                                }
                                            }
                                        }
                                        if (b == true) {
                                            elemJoin.type(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)));
                                        }
                                    }
                                }
                            }
                        }
                        //Если неудача ищем зеркальное использование
                        if (countJoin == winc.listJoin.size()) {
                            //Цыкл по соединениям
                            for (Record joiningRec : joiningLst) {
                                if (artiklID2 == joiningRec.getInt(eJoining.artikl_id1) && artiklID1 == joiningRec.getInt(eJoining.artikl_id2)) {
                                    //Цыкл по вариантам
                                    for (Record joinvarRec : joinvarLst) {
                                        if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id) && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                                            //Цыкл по параметрам
                                            for (Record joinparRec : joinparLst) {
                                                //Фильтр вариантов
                                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                                    b = joiningVar.filter(elemJoin, joinvarRec);
                                                    if (b == false) {
                                                        break;
                                                    }
                                                }
                                            }
                                            if (b == true) {
                                                elemJoin.type(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)));
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        winc.listJoin.add(elemJoin);
                    }
                }
            }
            {

            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinL() " + e);
        }
    }

    //T - т.образное
    public void joinT(boolean stv) {
        try {
            List<ElemSimple> crosList = null;
            ArrayList<ElemSimple> elemList = null;

            if (stv == false) { //импосты вне створке
                elemList = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.IMPOST);
                crosList = winc.listElem.stream().filter(el
                        -> el instanceof ElemCross && el.owner instanceof AreaStvorka == false).toList();
            } else { //импосты в створке
                elemList = UCom.filter(winc.listElem, Type.STV_SIDE, Type.IMPOST);
                crosList = winc.listElem.stream().filter(el
                        -> el instanceof ElemCross && el.owner instanceof AreaStvorka).toList();
            }
            ArrayList<ElemJoining> listTJoin = new ArrayList<ElemJoining>(); //список соед.

            //Цикл по импостам
            for (ElemSimple imp : crosList) {
                Geometry p1 = UGeo.newPoint(imp.x1(), imp.y1()).buffer(.0001);
                Geometry p2 = UGeo.newPoint(imp.x2(), imp.y2()).buffer(.0001);

                //Цикл по импостам и рамам
                for (ElemSimple frm : elemList) {
                    if (imp.id != frm.id) {
                        Geometry line = UGeo.newLineString(frm.x1(), frm.y1(), frm.x2(), frm.y2());

                        if (frm.type == metadb.enums.Type.BOX_SIDE) {
                            if (line.intersects(p1)) { //левая сторона
                                winc.listJoin.add(new ElemJoining(TypeJoin.TIMP, frm, imp));
                            }
                            if (line.intersects(p2)) { //правая сторона
                                winc.listJoin.add(new ElemJoining(TypeJoin.TIMP, imp, frm));;
                            }

                        } else if (frm.type == metadb.enums.Type.IMPOST && imp.owner.area.buffer(.0001).contains(line)) {
                            if (line.intersects(p1)) { //левая сторона
                                winc.listJoin.add(new ElemJoining(TypeJoin.TIMP, frm, imp));
                            }
                            if (line.intersects(p2)) { //правая сторона
                                winc.listJoin.add(new ElemJoining(TypeJoin.TIMP, imp, frm));;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinT() " + e);
        }
    }

    //F - прилегащее
    public void joinF(Geometry frameBox) {
        try {
            ArrayList<ElemSimple> elemList = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE, Type.IMPOST, Type.STOIKA, Type.SHTULP);
            LineSegment segm = new LineSegment();
            Coordinate coo1[] = frameBox.getGeometryN(0).getCoordinates(); //полигон векторов сторон створки
            Coordinate coo2[] = frameBox.getGeometryN(0).getCoordinates(); //полигон векторов сторон рамы

            for (int j = 0; j < coo1.length - 1; j++) {
                final double id1 = coo1[j].z;
                ElemSimple elemStv = elemList.stream().filter(e -> e.id == id1).findFirst().get();
                final double id2 = coo2[j].z;
                ElemSimple elemFrm = elemList.stream().filter(e -> e.id == id2).findFirst().get();
                if (elemStv != null && elemFrm != null) {
                    winc.listJoin.add(new ElemJoining(TypeJoin.FLAT, elemStv, elemFrm));
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinF() " + e);
        }
    }


    /**
     * Получить элемент соединения профилей по координатам точки соединения
     */
    public static ElemJoining joinObj(ArrayList<ElemJoining> listJoin, double x, double y) {
        
        for (ElemJoining join : listJoin) {
            double p[] = join.getXY();
            if (p[0] == x && p[1] == y) {
                return join;
            }
        }
        return null;
    }
    
    /**
     * Получить элемент соединения профилей.
     *
     * @param elem - элемент соединения,
     * @param side - сторона соединения 0-пред.артикул, 1-след.артикл,
     * 2-прилег.артикл
     * @return - элемент соединения
     */
    public static ElemSimple joinEl(ElemSimple elem, int side) {
        try {
            boolean imp = Type.isCross(elem.type);
            for (ElemJoining join : elem.winc.listJoin) {
                //Угл.соединение
                if (imp == false && (side == 0 || side == 1)) {
                    if (side == 0 && elem.x1() == join.elem1.x2() && elem.y1() == join.elem1.y2()) { //0-пред.артикул
                        return join.elem1;

                    } else if (side == 1 && elem.x2() == join.elem2.x1() && elem.y2() == join.elem2.y1()) { //1-след.артикл
                        return join.elem2;
                    }
                    //T- соединение левое
                } else if (imp == true && side == 0 && elem.id == join.elem2.id) {
                    Coordinate[] line = UGeo.arrCoord(join.elem1.x1(), join.elem1.y1(), join.elem1.x2(), join.elem1.y2());
                    Coordinate point = new Coordinate(elem.x1(), elem.y1());
                    if (PointLocation.isOnLine(point, line)) {
                        return join.elem1;
                    }
                    //T- соединение правое
                } else if (imp == true && side == 1 && elem.id == join.elem1.id) {
                    Coordinate[] line = UGeo.arrCoord(join.elem2.x1(), join.elem2.y1(), join.elem2.x2(), join.elem2.y2());
                    Coordinate point = new Coordinate(elem.x2(), elem.y2());
                    if (PointLocation.isOnLine(point, line)) {
                        return join.elem2;
                    }
                    //Прил.соединение
                } else if (side == 2 && join.type() == TypeJoin.FLAT) {
                    if (elem.type == Type.STV_SIDE && elem.equals(join.elem1)) {
                        return join.elem2;
                    } else if (elem.equals(join.elem2)) {
                        return join.elem1;
                    }
                }
            }
        } catch (Exception e) {
            String message = "Соединение не найдено для elem.id=" + elem.id + ", side=" + side;
            System.err.println("Error: ArrayJoin.elem() " + message + " " + e);
        }
        if (side != 2) {
            String message = "Соединение не найдено для elem.id=" + elem.id + ", side=" + side;
            System.err.println("Неудача:ArrayJoin.elem() " + message);
        }
        return null;
    }
    

    /**
     * Получить элемент соединения профилей.
     *
     * @param elem - элемент соединения,
     * @param side - сторона соединения 0-пред.артикул, 1-след.артикл,
     * 2-прилег.артикл
     * @return - класс описатель соединения
     */
    public static ElemJoining joinObj(ElemSimple elem, int side) {
        try {
            boolean imp = Type.isCross(elem.type);
            for (ElemJoining join : elem.winc.listJoin) {
                //Угл.соединение
                if (imp == false && (side == 0 || side == 1)) {
                    if (side == 0 && elem.x1() == join.elem1.x2() && elem.y1() == join.elem1.y2()) { //0-пред.артикул
                        return join;

                    } else if (side == 1 && elem.x2() == join.elem2.x1() && elem.y2() == join.elem2.y1()) { //1-след.артикл
                        return join;
                    }
                    //T- соединение левое
                } else if (imp == true && side == 0 && elem.id == join.elem2.id) {
                    Coordinate[] line = UGeo.arrCoord(join.elem1.x1(), join.elem1.y1(), join.elem1.x2(), join.elem1.y2());
                    Coordinate point = new Coordinate(elem.x1(), elem.y1());
                    if (PointLocation.isOnLine(point, line)) {
                        return join;
                    }
                    //T- соединение правое
                } else if (imp == true && side == 1 && elem.id == join.elem1.id) {
                    Coordinate[] line = UGeo.arrCoord(join.elem2.x1(), join.elem2.y1(), join.elem2.x2(), join.elem2.y2());
                    Coordinate point = new Coordinate(elem.x2(), elem.y2());
                    if (PointLocation.isOnLine(point, line)) {
                        return join;
                    }
                    //Прил.соединение
                } else if (side == 2 && join.type() == TypeJoin.FLAT) {
                    if (elem.type == Type.STV_SIDE && elem.equals(join.elem1)) {
                        return join;
                    } else if (elem.equals(join.elem2)) {
                        return join;
                    }
                }
            }
        } catch (Exception e) {
            String message = "Соединение не найдено для elem.id=" + elem.id + ", side=" + side;
            System.err.println("Error: UCom.join() " + message + " " + e);
        }
        if (side != 2) {
            String message = "Соединение не найдено для elem.id=" + elem.id + ", side=" + side;
            System.err.println("Неудача:ArrayJoin.join() " + message);
        }
        return null;
    }
    
}
// <editor-fold defaultstate="collapsed" desc="XLAM"> 
/*public List<Record> varList(ElemJoining elemJoin) {
        List<Record> list = new ArrayList<Record>();

        //Record joiningRec = eJoining.find(elemJoin.elem1.artiklRecAn, elemJoin.elem2.artiklRecAn);
        int id1 = elemJoin.elem1.artiklRecAn.getInt(eArtikl.id);
        int id2 = elemJoin.elem2.artiklRecAn.getInt(eArtikl.id);
        Record joiningRec = eJoining.find(id1, id2);
        //Список вариантов соединения для артикула1 и артикула2
        List<Record> joinvarList = eJoinvar.filter(joiningRec.getInt(eJoining.id));
        //Если неудача, ищем в аналоге соединения
        if (joinvarList.isEmpty() == true && joiningRec.getStr(eJoining.analog).isEmpty() == false) {
            joiningRec = eJoining.find2(joiningRec.getStr(eJoining.analog));
            joinvarList = eJoinvar.filter(joiningRec.getInt(eJoining.id));
        }
        Collections.sort(joinvarList, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

        //Цикл по вариантам соединения
        for (Record joinvarRec : joinvarList) {
            //Если варианты соединения совпали
            if (elemJoin.type().id == joinvarRec.getInt(eJoinvar.types)) {
                //ФИЛЬТР вариантов  
                if (joiningVar.filter(elemJoin, joinvarRec) == true) {
                    joinvarRec.setNo(eJoinvar.name, joinvarRec.getStr(eJoinvar.name) + " (" + joiningRec.getStr(eJoining.name) + ")");
                    list.add(joinvarRec);
                }
            }
        }
        return list;
    }*/
    // </editor-fold>  
