package builder.making;

import dataset.Record;
import metadb.domain.eJoining;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.AreaSimple;
import builder.model.Com5t;
import static builder.model.Com5t.gf;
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
import org.locationtech.jts.geom.Coordinates;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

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

        //Основной список ключей артикулов системы
        final Set<Integer> pkKeys = eSysprof.data().stream().filter(rec
                -> rec.getInt(eSysprof.systree_id) == winc.nuni).toList()
                .stream().map(rec -> rec.getInt(eSysprof.artikl_id)).collect(Collectors.toSet());

        if (pkKeys.isEmpty() == false) {
            final List<Record> joiningLstMain = eJoining.data().stream().filter(rec
                    -> pkKeys.contains(rec.getInt(eJoining.artikl_id1))
                    && pkKeys.contains(rec.getInt(eJoining.artikl_id2))).toList();
            joiningLst.addAll(joiningLstMain);

            //Аналоги профиля
            final Set<Integer> anKeys = eArtikl.data().stream().filter(rec
                    -> rec.get(eArtikl.analog_id) != null && pkKeys.contains(rec.getInt(eArtikl.id)))
                    .map(rec -> rec.getInt(eArtikl.analog_id)).collect(Collectors.toSet());
            pkKeys.addAll(anKeys);

            if (anKeys.isEmpty() == false) {
                final List<Record> joiningLstAn = eJoining.data().stream().filter(rec
                        -> pkKeys.contains(rec.getInt(eJoining.artikl_id1))
                        && pkKeys.contains(rec.getInt(eJoining.artikl_id2))).toList();
                joiningLst.addAll(joiningLstAn);
            }

            //Аналог соединения
            final List<String> ctKeys = joiningLst.stream().filter(rec -> rec.get(eJoining.is_main) != null
                    && rec.get(eJoining.analog) != null && rec.getInt(eJoining.is_main) >>> 8 == 1)
                    .map(rec -> rec.getStr(eJoining.analog)).toList();

            if (ctKeys.isEmpty() == false) {
                final List<Record> joiningLstConn = eJoining.data().stream().filter(rec
                        -> ctKeys.contains(rec.getInt(eJoining.analog))).toList();
                joiningLst.addAll(joiningLstConn);
            }

            final List<Integer> fkKeys = joiningLst.stream().map(rec -> rec.getInt(eJoining.id)).toList();
            joinvarLst = eJoinvar.data().stream().filter(rec -> fkKeys.contains(rec.getInt(eJoinvar.joining_id))).collect(Collectors.toList());
            Collections.sort(joinvarLst, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

            final List<Integer> pkVar = joinvarLst.stream().map(rec -> rec.getInt(eJoinvar.id)).toList();
            joinparLst = eJoinpar1.data().stream().filter(rec -> pkVar.contains(rec.getInt(eJoinpar1.joinvar_id))).collect(Collectors.toList());
        }
    }

    //false -полный расчёт., true -без детализации
    public void variant() {
        try {

            //Цикл по списку соединений
            for (ElemJoining elemJoin : winc.listJoin) {

                ElemSimple joinElem1 = elemJoin.elem1;
                ElemSimple joinElem2 = elemJoin.elem2;

                int id1 = joinElem1.artiklRecAn.getInt(eArtikl.id);
                int id2 = joinElem2.artiklRecAn.getInt(eArtikl.id);
                Record joiningRec1 = eJoining.find(id1, id2);
                Record joiningRec2 = null;

                //Список вариантов соединения для артикула1 и артикула2
                List<Record> joinvarList = eJoinvar.filter(joiningRec1.getInt(eJoining.id));

                //Если неудача, ищем в аналоге соединения
                if (joinvarList.isEmpty() == true && joiningRec1.getStr(eJoining.analog).isEmpty() == false) {
                    joiningRec2 = eJoining.find2(joiningRec1.getStr(eJoining.analog));
                    joinvarList = eJoinvar.filter(joiningRec2.getInt(eJoining.id));
                }
                //Если неудача то ищем зеркальность
                if (joinvarList.isEmpty()) {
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
                            elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), joinvarRec.getInt(eJoinvar.mirr) == 1);
                            elemJoin.joiningRec = joiningRec1;
                            elemJoin.joinvarRec = joinvarRec;

                            break; //если текущий вариант совпал
                        }
                    }
                }
            }

            //Детализация
            if (shortPass == false) {
                detals();
            }

        } catch (Exception e) {
            System.err.println("Error: Joining.join(geom) " + e);
        }
    }

    protected void detals() {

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
    public void joiningL() {
        try {
            List<AreaSimple> areaList = UCom.filterNo(winc.listArea, Type.AREA);
            HashMap<Double, ElemSimple> hmElem = new HashMap<Double, ElemSimple>();
            winc.listElem.forEach(el -> hmElem.put(el.id, el));

            for (int i = 0; i < areaList.size(); ++i) {

                Coordinate[] coo = areaList.get(i).area.getGeometryN(0).getCoordinates();
                if (coo.length > Com5t.MAXPOINT) { //Arch to Polygon

                    List<Coordinate> ls = new ArrayList<Coordinate>();
                    Set<Double> hs = new HashSet<Double>();
                    for (int k = 0; k < coo.length; ++k) {
                        if (hs.add(coo[k].z)) {
                            ls.add(coo[k]);
                        }
                    }
                    ls.add(ls.get(0));
                    coo = gf.createPolygon(ls.toArray(new Coordinate[0])).getCoordinates();
                }

                //Цыкл по точкам вершин геометрии
                for (int k = 1; k < coo.length; ++k) {
                    ElemSimple elem1 = hmElem.get(coo[k - 1].z);
                    ElemSimple elem2 = hmElem.get(coo[k].z);

                    joinDispatcDB(new ElemJoining(TypeJoin.ANGL, elem1, elem2, coo[k].x, coo[k].y));
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joiningL() " + e);
        }
    }

    //T - т.образное
    public void joiningT() {
        try {
            ArrayList<ElemSimple> crosList = UCom.filter(winc.listElem, Type.IMPOST);
            HashMap<Double, ElemSimple> hmElem = new HashMap<Double, ElemSimple>();
            winc.listElem.forEach(el -> hmElem.put(el.id, el));

            //Цикл по импостам
            for (ElemSimple imp : crosList) {

                Point p1 = imp.poin1();
                Point p2 = imp.poin2();
                Coordinate[] coo = imp.owner.area.getGeometryN(0).getCoordinates();

                if (coo.length > Com5t.MAXPOINT) {   //Arch to Polygon                 
                    List<Coordinate> ls = new ArrayList<Coordinate>();
                    Set<Double> hs = new HashSet<Double>();
                    for (int k = 0; k < coo.length; ++k) {
                        if (hs.add(coo[k].z)) {
                            ls.add(coo[k]);
                        }
                    }
                    ls.add(ls.get(0));
                    coo = gf.createPolygon(ls.toArray(new Coordinate[0])).getCoordinates();
                }
                for (int i = 0; i < coo.length - 1; ++i) {
                    ElemSimple frm = hmElem.get(coo[i].z);
                    Geometry line = frm.line();

                    if (line.distance(p1) <= 1e-6) { //левая сторона
                        joinDispatcDB(new ElemJoining(TypeJoin.TIMP, imp, frm, imp.x1(), imp.y1()));
                    }
                    if (line.distance(p2) <= 1e-6) { //правая сторона
                        joinDispatcDB(new ElemJoining(TypeJoin.TIMP, imp, frm, imp.x2(), imp.y2()));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joiningT() " + e);
        }
    }

    //F - прилегащее
    public void joiningF() {
        try {
            ArrayList<AreaSimple> areaList = UCom.filter(winc.listArea, Type.STVORKA);
            HashMap<Double, ElemSimple> hmElem = new HashMap<Double, ElemSimple>();
            winc.listElem.forEach(el -> hmElem.put(el.id, el));

            for (AreaSimple areaStv : areaList) {

                Coordinate coo1[] = areaStv.area.getGeometryN(0).getCoordinates(); //полигон векторов сторон створки
                Coordinate coo2[] = areaStv.area.getGeometryN(3).getCoordinates(); //полигон векторов сторон рамы

                for (int j = 0; j < coo1.length - 1; j++) {
                    ElemSimple elemStv = hmElem.get(coo1[j].z);
                    ElemSimple elemFrm = hmElem.get(coo2[j].z);;
                    Coordinate c = elemStv.segm().pointAlong(0.5);

                    joinDispatcDB(new ElemJoining(TypeJoin.FLAT, elemStv, elemFrm, c.x, c.y));
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joiningF() " + e);
        }
    }

    //Диспедчер соед.
    public void joinDispatcDB(ElemJoining elemJoining) {

        winc.listJoin.add(elemJoining);

        //Выбираем основной или аналог профиля
        int ID1 = (elemJoining.elem1.artiklRec.get(eArtikl.analog_id) == null)
                ? elemJoining.elem1.artiklRec.getInt(eArtikl.id) : elemJoining.elem1.artiklRecAn.getInt(eArtikl.id);
        int ID2 = (elemJoining.elem2.artiklRec.get(eArtikl.analog_id) == null)
                ? elemJoining.elem2.artiklRec.getInt(eArtikl.id) : elemJoining.elem2.artiklRecAn.getInt(eArtikl.id);

        //Ишем в основном профиле
        if (!joinDirectDB(elemJoining, ID1, ID2)) {
            //Зеркальное соед.
            if (!joinReflectDB(elemJoining, ID2, ID1)) {
                //Аналог соед.
                if (!joinDirectAN(elemJoining, ID1, ID2)) {
                    //Зеркальное аналога
                    joinReflectAN(elemJoining, ID2, ID1);
                }
            }
        }
    }

    //Прямое соед.
    public boolean joinDirectDB(ElemJoining elemJoin, int artID1, int artID2) {
        try {
            boolean b = true;
            //Цыкл по соединениям
            for (Record joiningRec : joiningLst) {
                if (artID1 == joiningRec.getInt(eJoining.artikl_id1) && artID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarLst) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                            //Цыкл по параметрам
                            for (Record joinparRec : joinparLst) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    b = joiningVar.filter(elemJoin, joinvarRec);
                                    if (b == false) {
                                        break out;
                                    }
                                }
                            }
                            if (b == true) {
                                elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), false);
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinDirectDB() " + e);
        }
        return false;
    }

    //Зеркальное соед.
    public boolean joinReflectDB(ElemJoining elemJoin, int artID1, int artID2) {
        try {
            boolean b = true;
            //Цыкл по соединениям
            for (Record joiningRec : joiningLst) {
                if (artID1 == joiningRec.getInt(eJoining.artikl_id1) && artID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarLst) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                            //Цыкл по параметрам
                            for (Record joinparRec : joinparLst) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    b = joiningVar.filter(elemJoin, joinvarRec);
                                    if (b == false) {
                                        break out;
                                    }
                                }
                            }
                            if (b == true) {
                                elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), true);
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinReflectDB() " + e);
        }
        return false;
    }

    //Аналог соед.
    public boolean joinDirectAN(ElemJoining elemJoin, int artID1, int artID2) {
        try {
            String analogStr = joiningLst.stream().filter(rec -> artID1 == rec.getInt(eJoining.artikl_id1)
                    && artID2 == rec.getInt(eJoining.artikl_id2) && rec.get(eJoining.analog) != null)
                    .findFirst().orElse(eJoining.up.newRecord("SEL")).getStr(eJoining.analog);

            if (!analogStr.isEmpty()) {
                boolean b = true;
                //Цыкл по соединениям
                for (Record joiningRec : joiningLst) {
                    if (analogStr.equals(joiningRec.getStr(eJoining.analog))) {
                        out:
                        //Цыкл по вариантам
                        for (Record joinvarRec : joinvarLst) {
                            if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                                //Цыкл по параметрам
                                for (Record joinparRec : joinparLst) {
                                    //Фильтр вариантов
                                    if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                        b = joiningVar.filter(elemJoin, joinvarRec);
                                        if (b == false) {
                                            break out;
                                        }
                                    }
                                }
                                if (b == true) {
                                    elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), false);
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinDirectAN() " + e);
        }
        return false;
    }

    public boolean joinReflectAN(ElemJoining elemJoin, int artID1, int artID2) {
        try {
            String analogStr = joiningLst.stream().filter(rec -> artID1 == rec.getInt(eJoining.artikl_id1)
                    && artID2 == rec.getInt(eJoining.artikl_id2) && rec.get(eJoining.analog) != null)
                    .findFirst().orElse(eJoining.up.newRecord("SEL")).getStr(eJoining.analog);
            boolean b = true;
            //Цыкл по соединениям
            for (Record joiningRec : joiningLst) {
                if (analogStr.equals(joiningRec.getStr(eJoining.analog))) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarLst) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                            //Цыкл по параметрам
                            for (Record joinparRec : joinparLst) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    b = joiningVar.filter(elemJoin, joinvarRec);
                                    if (b == false) {
                                        break out;
                                    }
                                }
                            }
                            if (b == true) {
                                elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), true);
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinReflectAN() " + e);
        }
        return false;
    }

    /**
     * Получить элемент соединения профилей по координатам точки соединения
     */
    public static ElemJoining findJoin(List<ElemJoining> listJoin, double x, double y) {

        for (ElemJoining join : listJoin) {
            double p[] = join.getXY();
            if (p[0] == x && p[1] == y) {
                return join;
            }
        }
        return null;
    }

    //Получить элемент соединения профилей.
    //0-пред.артикул, 1-след.артикл,2-прилег.артикл
    public static ElemJoining findJoin(ElemSimple elem, int side) {
        try {
            elem.winc.listJoin.forEach(el -> System.out.println(el.elem1.id));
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
                } else if (imp == true && side == 0 && elem.id == join.elem1.id) {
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

    //Получить элемент соединения профилей.
    //0-пред.артикул, 1-след.артикл,2-прилег.артикл
    public static ElemSimple findElem(ElemSimple elem, int side) {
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

//<editor-fold defaultstate="collapsed" desc="XLAM"> 
    //Назначение типа из конструктива DB
    public void joinFromDB(ElemJoining elemJoin) {
        try {
            //if (elemJoin.type() == TypeJoin.TIMP)  System.out.println(elemJoin.type() + " id1=" + elemJoin.elem1.id + "  id2=" + elemJoin.elem2.id);
            winc.listJoin.add(elemJoin);

            int artiklID1 = elemJoin.elem1.artiklRec.getInt(eArtikl.id);
            int artiklID2 = elemJoin.elem2.artiklRec.getInt(eArtikl.id);
            int countJoin = winc.listJoin.size();

            boolean b = true;
            //Цыкл по соединениям
            for (Record joiningRec : joiningLst) {
                if (artiklID1 == joiningRec.getInt(eJoining.artikl_id1) && artiklID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out1:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarLst) {
                        if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                            //Цыкл по параметрам
                            for (Record joinparRec : joinparLst) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    b = joiningVar.filter(elemJoin, joinvarRec);
                                    if (b == false) {
                                        break out1;
                                    }
                                }
                            }
                            if (b == true) {
                                elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), false);
                            }
                        }
                    }
                }
            }
            //Если неудача ищем зеркальное использование
            if (countJoin == winc.listJoin.size()) {
                b = true;
                //Цыкл по соединениям
                for (Record joiningRec : joiningLst) {
                    if (artiklID2 == joiningRec.getInt(eJoining.artikl_id1) && artiklID1 == joiningRec.getInt(eJoining.artikl_id2)) {
                        out2:
                        //Цыкл по вариантам
                        for (Record joinvarRec : joinvarLst) {
                            if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                    && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                                //Цыкл по параметрам
                                for (Record joinparRec : joinparLst) {
                                    //Фильтр вариантов
                                    if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                        b = joiningVar.filter(elemJoin, joinvarRec);
                                        if (b == false) {
                                            break out2;
                                        }
                                    }
                                }
                                if (b == true) {
                                    elemJoin.property(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)), true);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joinL() " + e);
        }
    }
//</editor-fold>  
}
