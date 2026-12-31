package builder.making;

import dataset.Record;
import metadb.domain.eJoining;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.AreaSimple;
import builder.model.Com5t;
import static builder.model.Com5t.gf;
import builder.model.ElemJoin;
import builder.model.ElemSimple;
import builder.model.UGeo;
import builder.param.JoiningDet;
import builder.param.JoiningVar;
import common.UCom;
import dataset.Query;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import metadb.domain.eArtikl;
import metadb.domain.eJoindet;
import static metadb.domain.eJoining.artikl_id1;
import static metadb.domain.eJoining.artikl_id2;
import static metadb.domain.eJoining.data;
import static metadb.domain.eJoining.up;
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

    public List<Record> joinvarNuni = null;
    public JoiningVar joiningVar = null;
    public JoiningDet joiningDet = null;

    public TJoining(Wincalc winc) {
        super(winc);
        joiningVar = new JoiningVar(winc);
        joiningDet = new JoiningDet(winc);
        prepare();
    }

    public TJoining(Wincalc winc, boolean shortPass) {
        super(winc);
        joiningVar = new JoiningVar(winc);
        joiningDet = new JoiningDet(winc);
        this.shortPass = shortPass;
        prepare();
    }

    //Список профилей системы и аналогов
    public void prepare() {
        super.prepare();

        //Основной список ключей артикулов системы
        final Set<Integer> pkKeys = eSysprof.data().stream().filter(rec
                -> rec.getInt(eSysprof.systree_id) == winc.nuni).toList()
                .stream().map(rec -> rec.getInt(eSysprof.artikl_id)).collect(Collectors.toSet());

        if (pkKeys.isEmpty() == false) {
            final List<Record> joiningLstMain = eJoining.data().stream().filter(rec
                    -> pkKeys.contains(rec.getInt(eJoining.artikl_id1))
                    && pkKeys.contains(rec.getInt(eJoining.artikl_id2))).toList();
            variantNuni.addAll(joiningLstMain);

            //Аналоги профиля
            final Set<Integer> anKeys = eArtikl.data().stream().filter(rec
                    -> rec.get(eArtikl.analog_id) != null && pkKeys.contains(rec.getInt(eArtikl.id)))
                    .map(rec -> rec.getInt(eArtikl.analog_id)).collect(Collectors.toSet());
            pkKeys.addAll(anKeys);

            if (anKeys.isEmpty() == false) {
                final List<Record> joiningLstAn = eJoining.data().stream().filter(rec
                        -> pkKeys.contains(rec.getInt(eJoining.artikl_id1))
                        && pkKeys.contains(rec.getInt(eJoining.artikl_id2))).toList();
                variantNuni.addAll(joiningLstAn);
            }

            //Аналог соединения
            final Set<String> ctKeys = variantNuni.stream().filter(rec
                    -> rec.get(eJoining.analog) != null).map(rec -> rec.getStr(eJoining.analog)).collect(Collectors.toSet());

            if (ctKeys.isEmpty() == false) {
                final List<Record> joiningLstConn = eJoining.data().stream().filter(rec
                        -> ctKeys.contains(rec.getStr(eJoining.analog)) && rec.getInt(eJoining.is_main) == 1).toList();
                variantNuni.addAll(joiningLstConn);
            }

            final Set<Integer> fkKeys = variantNuni.stream().map(rec -> rec.getInt(eJoining.id)).collect(Collectors.toSet());
            joinvarNuni = eJoinvar.data().stream().filter(rec -> fkKeys.contains(rec.getInt(eJoinvar.joining_id))).collect(Collectors.toList());
            Collections.sort(joinvarNuni, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

            final Set<Integer> pkVar = joinvarNuni.stream().map(rec -> rec.getInt(eJoinvar.id)).collect(Collectors.toSet());
            paramNuni = eJoinpar1.data().stream().filter(rec -> pkVar.contains(rec.getInt(eJoinpar1.joinvar_id))).collect(Collectors.toSet());
        }
    }

    //Идем по списку соединений
    public void variant() {
        try {
            //Цикл по списку соединений
            for (ElemJoin elemJoin : winc.listJoin) {
                variant(elemJoin);
            }
        } catch (Exception e) {
            System.err.println("Error: Joining.variant() " + e);
        }
    }

    //Поиск соединения
    public void variant(ElemJoin elemJoin) {
        try {
            variantElems.clear();
            variantFilter.clear();
            int id1 = elemJoin.elem1.artiklRecAn.getInt(eArtikl.id);
            int id2 = elemJoin.elem2.artiklRecAn.getInt(eArtikl.id);

            //Cоединения для артикула1 и артикула2
            Record variantRec = variantNuni.stream().filter(rec -> id1 == rec.getInt(artikl_id1)
                    && id2 == rec.getInt(artikl_id2)).findFirst().orElse(up.newRecord(Query.SEL));
            List<Record> variantList = eJoinvar.filter(variantRec.getInt(eJoining.id));
            variantElems.addAll(variantList);
            boolean go = variant(elemJoin, variantList);
            if (go) {
                variantFilter.add(variantRec);
            }

            //Если неудача, ищем в аналоге соединения
            if (go == false && variantRec.getStr(eJoining.analog).isEmpty() == false) {
                variantRec = eJoining.find2(variantRec.getStr(eJoining.analog));
                variantList = eJoinvar.filter(variantRec.getInt(eJoining.id));
                variantElems.addAll(variantList);
                go = variant(elemJoin, variantList);
                if (go) {
                    variantFilter.add(variantRec);
                }
            }

            //Если неудача то ищем зеркальность
            if (go == false) {
                variantRec = eJoining.find(id2, id1);
                variantList = eJoinvar.filter2(variantRec.getInt(eJoining.id));
                variantElems.addAll(variantList);
                go = variant(elemJoin, variantList);
                if (go) {
                    variantFilter.add(variantRec);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Joining.variant(elemJoin) " + e);
        }
    }

    //Варианты соединения
    public boolean variant(ElemJoin elemJoin, List<Record> variantList) {
        try {
            HashMap<ElemJoin, Integer> mapJoinvar = new HashMap<ElemJoin, Integer>();
            Collections.sort(variantList, (connvar1, connvar2) -> Integer.compare(connvar1.getInt(eJoinvar.prio), connvar2.getInt(eJoinvar.prio)));

            //Цикл по вариантам соединения
            for (Record variantRec : variantList) {

                //ФИЛЬТР вариантов  
                if (joiningVar.filter(elemJoin, variantRec) == true) {
                    joiningVar.listenerFire(); //выполним установочные параметры
                    mapJoinvar.put(elemJoin, variantRec.getInt(eJoinvar.id));
                }
            }
            //Детализация
            if (shortPass == false) {
                return detals(mapJoinvar);
            }

        } catch (Exception e) {
            System.err.println("Error: Joining.variant(elemJoin, variantLis) " + e);
        }
        return false;
    }

    protected boolean detals(HashMap<ElemJoin, Integer> mapJoinvar) {

        for (Map.Entry<ElemJoin, Integer> entry : mapJoinvar.entrySet()) {

            ElemJoin elemJoin = entry.getKey();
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
                        return true;
                    }
                }
            }
        }
        return false;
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

                    joinDispatcDB(new ElemJoin(TypeJoin.ANGL, elem1, elem2, coo[k].x, coo[k].y));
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
                        joinDispatcDB(new ElemJoin(TypeJoin.TIMP, imp, frm, imp.x1(), imp.y1()));
                    }
                    if (line.distance(p2) <= 1e-6) { //правая сторона
                        joinDispatcDB(new ElemJoin(TypeJoin.TIMP, imp, frm, imp.x2(), imp.y2()));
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

                    joinDispatcDB(new ElemJoin(TypeJoin.FLAT, elemStv, elemFrm, c.x, c.y));
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TJoining.joiningF() " + e);
        }
    }

    //Диспедчер соед.
    public void joinDispatcDB(ElemJoin elemJoining) {

        winc.listJoin.add(elemJoining);

        //Выбираем основной или если есть, аналог профиля
        int ID1 = elemJoining.elem1.artiklRecAn.getInt(eArtikl.id);
        int ID2 = elemJoining.elem2.artiklRecAn.getInt(eArtikl.id);

        //Прилегающ. нет зеркала
        if (elemJoining.elem1.type == Type.STV_SIDE) {
            //Ишем в основном профиле
            if (!joinDirectFA(elemJoining, ID1, ID2)) {
                //Аналог соед.
                if (!joinDirectAN(elemJoining, ID1, ID2)) {
                    return;
                }
            }
        } else {
            //Ишем в основном профиле
            if (!joinDirectFA(elemJoining, ID1, ID2)) {
                //Зеркальное соед.
                if (!joinReflectFA(elemJoining, ID2, ID1)) {
                    //Аналог соед.
                    if (!joinDirectAN(elemJoining, ID1, ID2)) {
                        //Зеркальное аналога
                        if (joinReflectAN(elemJoining, ID2, ID1)) {
                            return;
                        }
                    }
                }
            }
        }
    }

    //Прямое соед.
    public boolean joinDirectFA(ElemJoin elemJoin, int artID1, int artID2) {
        try {
            boolean go = true;
            //Цыкл по соединениям
            for (Record joiningRec : variantNuni) {
                if (artID1 == joiningRec.getInt(eJoining.artikl_id1) && artID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarNuni) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                            //Цыкл по параметрам
                            for (Record joinparRec : paramNuni) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    go = joiningVar.filter(elemJoin, joinvarRec);
                                    if (go == false) {
                                        break out;
                                    }
                                }
                            }
                            if (go == true) {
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
    public boolean joinReflectFA(ElemJoin elemJoin, int artID1, int artID2) {
        try {
            boolean go = true;
            //Цыкл по соединениям
            for (Record joiningRec : variantNuni) {
                if (artID1 == joiningRec.getInt(eJoining.artikl_id1) && artID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarNuni) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                            //Цыкл по параметрам
                            for (Record joinparRec : paramNuni) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    go = joiningVar.filter(elemJoin, joinvarRec);
                                    if (go == false) {
                                        break out;
                                    }
                                }
                            }
                            if (go == true) {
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
    public boolean joinDirectAN(ElemJoin elemJoin, int artID1, int artID2) {
        try {
            String analogStr = variantNuni.stream().filter(rec -> artID1 == rec.getInt(eJoining.artikl_id1)
                    && artID2 == rec.getInt(eJoining.artikl_id2) && rec.get(eJoining.analog) != null)
                    .findFirst().orElse(eJoining.up.newRecord("SEL")).getStr(eJoining.analog);

            if (!analogStr.isEmpty()) {
                boolean go = true;
                //Цыкл по соединениям
                for (Record joiningRec : variantNuni) {
                    if (analogStr.equals(joiningRec.getStr(eJoining.analog)) && joiningRec.getInt(eJoining.is_main) == 1) {
                        out:
                        //Цыкл по вариантам
                        for (Record joinvarRec : joinvarNuni) {
                            if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                                //Цыкл по параметрам
                                for (Record joinparRec : paramNuni) {
                                    //Фильтр вариантов
                                    if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                        go = joiningVar.filter(elemJoin, joinvarRec);
                                        if (go == false) {
                                            break out;
                                        }
                                    }
                                }
                                if (go == true) {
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

    public boolean joinReflectAN(ElemJoin elemJoin, int artID1, int artID2) {
        try {
            String analogStr = variantNuni.stream().filter(rec -> artID1 == rec.getInt(eJoining.artikl_id1)
                    && artID2 == rec.getInt(eJoining.artikl_id2) && rec.get(eJoining.analog) != null)
                    .findFirst().orElse(eJoining.up.newRecord("SEL")).getStr(eJoining.analog);
            boolean go = true;
            //Цыкл по соединениям
            for (Record joiningRec : variantNuni) {
                if (analogStr.equals(joiningRec.getStr(eJoining.analog))) {
                    out:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarNuni) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                            //Цыкл по параметрам
                            for (Record joinparRec : paramNuni) {
                                //Фильтр вариантов
                                if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                    go = joiningVar.filter(elemJoin, joinvarRec);
                                    if (go == false) {
                                        break out;
                                    }
                                }
                            }
                            if (go == true) {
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
    public static ElemJoin findJoin(List<ElemJoin> listJoin, double x, double y) {

        for (ElemJoin join : listJoin) {
            double p[] = join.getXY();
            if (p[0] == x && p[1] == y) {
                return join;
            }
        }
        return null;
    }

    //Получить элемент соединения профилей.
    //0-пред.артикул, 1-след.артикл,2-прилег.артикл
    public static ElemJoin findJoin(ElemSimple elem, int side) {
        try {
            boolean imp = Type.isCross(elem.type);
            for (ElemJoin join : elem.winc.listJoin) {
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
            for (ElemJoin join : elem.winc.listJoin) {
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

    public void print() {
        for (ElemJoin join : winc.listJoin) {
            System.out.println("ElemJoin.type=" + join.type() + "  elem1.id=" + join.elem1.id + "  elem2.id=" + join.elem2.id);
        }
    }
//<editor-fold defaultstate="collapsed" desc="XLAM"> 
    //Назначение типа из конструктива DB

    public void joinFromDB(ElemJoin elemJoin) {
        try {
            winc.listJoin.add(elemJoin);

            int artiklID1 = elemJoin.elem1.artiklRec.getInt(eArtikl.id);
            int artiklID2 = elemJoin.elem2.artiklRec.getInt(eArtikl.id);
            int countJoin = winc.listJoin.size();

            boolean b = true;
            //Цыкл по соединениям
            for (Record joiningRec : variantNuni) {
                if (artiklID1 == joiningRec.getInt(eJoining.artikl_id1) && artiklID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    out1:
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarNuni) {
                        if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                            //Цыкл по параметрам
                            for (Record joinparRec : paramNuni) {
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
                for (Record joiningRec : variantNuni) {
                    if (artiklID2 == joiningRec.getInt(eJoining.artikl_id1) && artiklID1 == joiningRec.getInt(eJoining.artikl_id2)) {
                        out2:
                        //Цыкл по вариантам
                        for (Record joinvarRec : joinvarNuni) {
                            if (countJoin == winc.listJoin.size() && joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)
                                    && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                                //Цыкл по параметрам
                                for (Record joinparRec : paramNuni) {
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
