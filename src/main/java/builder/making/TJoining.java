package builder.making;

import dataset.Record;
import metadb.domain.eJoining;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.ElemJoining;
import builder.model.ElemSimple;
import builder.param.JoiningDet;
import builder.param.JoiningVar;
import common.UCom;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;
import metadb.domain.eArtikl;
import metadb.domain.eJoindet;
import metadb.domain.eJoinpar1;
import metadb.domain.eJoinvar;
import metadb.enums.Type;
import metadb.enums.TypeJoin;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;

//Соединения
public class TJoining extends Cal5e {

    private List<Record> joiningLst = null;
    private List<Record> joinvarLst = null;
    private List<Record> joinparLst = null;

    private JoiningVar joiningVar = null;
    private JoiningDet joiningDet = null;
    private HashMap<String, Object> mapProfile = new HashMap<String, Object>();
    private HashMap<ElemJoining, Integer> mapJoinvar = new HashMap<ElemJoining, Integer>();

    public TJoining(Wincalc winc, int shortPass) {
        super(winc);
        joiningVar = new JoiningVar(winc);
        joiningDet = new JoiningDet(winc);
        this.shortPass = shortPass;
    }

    public void prepare() {

        final List<Integer> artIdList = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE,
                Type.IMPOST, Type.SHTULP).stream().map(el -> el.artiklRec.getInt(eJoining.id)).toList();

        joiningLst = eJoining.data().stream().filter(rec -> artIdList.contains(rec.getInt(eJoining.artikl_id1))
                && artIdList.contains(rec.getInt(eJoining.artikl_id2))).collect(Collectors.toList());

        final List<Integer> pkJoin = joiningLst.stream().map(rec -> rec.getInt(eJoining.id)).toList();
        joinvarLst = eJoinvar.data().stream().filter(rec -> pkJoin.contains(rec.getInt(eJoinvar.joining_id))).collect(Collectors.toList());
        Collections.sort(joinvarLst, (connvar1, connvar2) -> connvar1.getInt(eJoinvar.prio) - connvar2.getInt(eJoinvar.prio));

        final List<Integer> pkVar = joinvarLst.stream().map(rec -> rec.getInt(eJoinvar.id)).toList();
        joinparLst = eJoinpar1.data().stream().filter(rec -> pkVar.contains(rec.getInt(eJoinpar1.joinvar_id))).collect(Collectors.toList());

    }

    /**
     * 0-полный расчёт. 1-полный без детал. 2-только створки без детализ.
     */
    public void join() {
        try {

            //Цикл по списку соединений
            for (ElemJoining elemJoin : winc.listJoin) {

                ElemSimple joinElem1 = elemJoin.elem1;
                ElemSimple joinElem2 = elemJoin.elem2;
                if (shortPass == 2 && (joinElem1.type != Type.STV_SIDE && joinElem2.type != Type.STV_SIDE)) {
                    continue;
                }

                int id1 = joinElem1.artiklRecAn.getInt(eArtikl.id);
                int id2 = joinElem2.artiklRecAn.getInt(eArtikl.id);
                Record joiningRec1 = eJoining.find(id1, id2);
                Record joiningRec2 = null;

                //Список вариантов соединения для артикула1 и артикула2
                final int ID = joiningRec1.getInt(eJoining.id);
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
                            if (shortPass == 0) {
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
            if (shortPass == 0) {
                detal();
            }

        } catch (Exception e) {
            System.err.println("Error: Joining.join() " + e);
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

    public void fast(Geometry geom) {
        try {
            Coordinate[] coo = geom.getCoordinates();
            for (int index = 1; index < coo.length; ++index) {

                boolean b = true;
                double elemID1 = coo[index - 1].z;
                double elemID2 = coo[index].z;
                ElemSimple elem1 = winc.listElem.stream().filter(el -> elemID1 == el.id).findFirst().get();
                ElemSimple elem2 = winc.listElem.stream().filter(el -> elemID2 == el.id).findFirst().get();
                int artiklID1 = elem1.artiklRec.getInt(eArtikl.id);
                int artiklID2 = elem2.artiklRec.getInt(eArtikl.id);                
                int countJoin = winc.listJoin.size();
                ElemJoining elemJoin = new ElemJoining(elem1, elem2);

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
                                    winc.listJoin.add(elemJoin);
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
                                        winc.listJoin.add(elemJoin);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Joining.fast() " + e);
        }
    }

    public ElemJoining fast(ElemSimple elem1, ElemSimple elem2) {
        ElemJoining elemJoin = new ElemJoining(elem1, elem2);
        try {
            boolean b = true;
            int ID1 = elem1.artiklRec.getInt(eArtikl.id);
            int ID2 = elem2.artiklRec.getInt(eArtikl.id);
            //Цыкл по соединениям
            for (Record joiningRec : joiningLst) {
                if (ID1 == joiningRec.getInt(eJoining.artikl_id1) && ID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                    //Цыкл по вариантам
                    for (Record joinvarRec : joinvarLst) {
                        if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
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
                                return elemJoin;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Joining.fast() " + e);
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
