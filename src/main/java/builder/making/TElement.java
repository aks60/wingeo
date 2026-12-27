package builder.making;

import dataset.Record;
import metadb.domain.eArtikl;
import metadb.domain.eElemdet;
import metadb.domain.eElement;
import metadb.enums.TypeArt;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.ElemMosquit;
import builder.param.ElementDet;
import builder.param.ElementVar;
import builder.model.ElemSimple;
import common.UCom;
import metadb.enums.Type;
import java.util.ArrayList;
import java.util.Set;
import java.util.stream.Collectors;
import static metadb.domain.eElement.artikl_id;
import static metadb.domain.eElement.groups1_id;
import static metadb.domain.eElement.todef;
import metadb.domain.eElempar1;
import metadb.domain.eSysprof;

//TODO Сделать составы для заполнений
/**
 * Составы.
 */
public class TElement extends Cal5e {

    public List<Record> elementLst = new ArrayList<Record>();
    public List<Record> elempar1Lst = null;

    private ElementVar elementVar = null;
    private ElementDet elementDet = null;
    //private List<Record> variantList = new ArrayList<Record>();
    //private Map<Integer, Integer> vargroupMap = new HashMap<Integer, Integer>();
    private List<TRecord> specificList = new ArrayList<TRecord>();

    public TElement(Wincalc winc) {
        super(winc);
        elementVar = new ElementVar(winc);
        elementDet = new ElementDet(winc);
    }

    //Только список профилей системы и аналогов
    public void prepare() {
        //Основной список ключей
        final Set<Integer> pkKeys = eSysprof.data().stream().filter(rec
                -> rec.getInt(eSysprof.systree_id) == winc.nuni).toList()
                .stream().map(rec -> rec.getInt(eSysprof.artikl_id)).collect(Collectors.toSet());

        //Аналоги профиля
        final Set<Integer> anKeys = eArtikl.data().stream().filter(rec
                -> rec.get(eArtikl.analog_id) != null && pkKeys.contains(rec.getInt(eArtikl.id)))
                .map(rec -> rec.getInt(eArtikl.analog_id)).collect(Collectors.toSet());
        pkKeys.addAll(anKeys);

        //Конструктив системы без серий
        final List<Record> elementLstMain = eElement.data().stream().filter(rec
                -> pkKeys.contains(rec.getInt(eElement.artikl_id))).toList();
        elementLst.addAll(elementLstMain);

        //Серии профилей
        final Set<Integer> serKeys = elementLst.stream().filter(rec
                -> rec.get(eElement.groups1_id) != null).map(rec -> rec.getInt(eElement.groups1_id)).collect(Collectors.toSet());
        if (serKeys.isEmpty() == false) {
            final List<Record> elementLstSer = eElement.data().stream().filter(rec -> serKeys.contains(rec.getInt(eElement.groups1_id))).toList();
            elementLst.addAll(elementLstSer);
        }

        final Set<Integer> fkKeys = elementLst.stream().map(rec -> rec.getInt(eElement.id)).collect(Collectors.toSet());
        elempar1Lst = eElempar1.data().stream().filter(rec -> fkKeys.contains(rec.getInt(eElempar1.element_id))).collect(Collectors.toList());
    }

    //Идем по списку профилей, смотрим, есть аналог, работаем с ним.
    public void variant() {
        ArrayList<ElemSimple> listElem = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE,
                Type.IMPOST, Type.SHTULP, Type.STOIKA, Type.GLASS, Type.MOSQUIT); //список элементов конструкции
        try {
            prepare();

            //Цикл по списку элементов конструкции
            for (ElemSimple elem5e : listElem) {

                //Москидка
                if (elem5e.type == Type.MOSQUIT) {
                    ElemMosquit elemMosq = (ElemMosquit) elem5e;
                    List<Record> elementList4 = List.of(eElement.find(elemMosq.sysprofRec.getInt(eElement.id))); //по id - профиля                    
                    //Цикл по списку элементов сторон маскитки
                    for (int side : List.of(0, 90, 180, 270)) {
                        elemMosq.anglHoriz = side; //устан. угол. проверяемой стороны
                        details(elementList4, elemMosq);
                    }
                } else {

                    //Артикулы (основные или аналоги) профилей - artikl_id
                    int artiklID = elem5e.artiklRecAn.getInt(eArtikl.id);
                    List<Record> elementList3 = elementLst.stream().filter(rec -> 
                            artiklID == rec.getInt(eElement.artikl_id) && rec.getInt(eElement.todef) > 0).collect(Collectors.toList());
                    details(elementList3, elem5e);

                    //Серии профилей - groups1_id
                    Record recordSer = elem5e.artiklRecAn;
                    int artID = recordSer.getInt(eArtikl.id);
                    int serID = recordSer.getInt(eArtikl.groups4_id);
                    List<Record> elementList2 = elementLst.stream().filter(rec -> 
                            serID == rec.getInt(groups1_id) && artID != rec.getInt(artikl_id)).collect(Collectors.toList());
                    details(elementList2, elem5e);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TElement.variant() " + e);
        }
    }

    protected void details(List<Record> variantList, ElemSimple elem5e) {
        try {
            //Цикл по вариантам
            for (Record variantRec : variantList) {

                //ФИЛЬТР вариантов, параметры накапливаются в спецификации элемента
                if (elementVar.filter(elem5e, variantRec) == true) {

                    //Выполним установочные параметры (не успользую)
                    elementVar.listenerFire();

                    UColor.colorRuleFromParam(elem5e); //правило подбора текстур по параметру
                    List<Record> elemdetList = eElemdet.find(variantRec.getInt(eElement.id)); //список элем. детализации

                    //Цикл по детализации
                    for (Record elemdetRec : elemdetList) {
                        HashMap<Integer, String> mapParam = new HashMap<Integer, String>(); //тут накапливаются параметры детализации

                        //ФИЛЬТР детализации, параметры накапливаются в mapParam
                        if (elementDet.filter(mapParam, elem5e, elemdetRec) == true) {

                            Record artiklRec = eArtikl.find(elemdetRec.getInt(eElemdet.artikl_id));
                            TRecord spcAdd = new TRecord("ВСТ", variantRec, elemdetRec, artiklRec, elem5e, mapParam);
                            //TRecord spcAdd = new TRecord("ВСТ", elemdetRec, artiklRec, elem5e, mapParam);

                            //Подбор текстуры
                            if (UColor.choiceFromArtOrSeri(spcAdd)) {

                                //Если в списке детализации элем.контейнер, 
                                //например профиль с префиксом @ в осн. специф.
                                if (TypeArt.isType(artiklRec, TypeArt.X101, TypeArt.X102,
                                        TypeArt.X103, TypeArt.X104, TypeArt.X105)) {
                                    elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                    elem5e.spcRec.color(spcAdd.colorID1, spcAdd.colorID2, spcAdd.colorID3);
                                    specificList.add(spcAdd);
                                    //elem5e.addSpecific(spcAdd);

                                    //Контейнер маскитка не учавствует в цикле сторон
                                } else if (TypeArt.isType(artiklRec, TypeArt.X520)) {
                                    ElemMosquit alemMosq = (ElemMosquit) elem5e;
                                    if (alemMosq.anglHoriz == 0) {
                                        elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                        elem5e.spcRec.color(spcAdd.colorID1, spcAdd.colorID2, spcAdd.colorID3);
                                        specificList.add(spcAdd);
                                        //elem5e.addSpecific(spcAdd);
                                    }
                                } else {
                                    specificList.add(spcAdd);
                                    //elem5e.addSpecific(spcAdd);
                                }
                            }
                        }
                    }
                }
            }
            
            //Группы составов            
            List<TRecord> groupList = specificList.stream().filter(spc -> spc.variantRec.get(eElement.groups2_id) != null).toList();
            
            if (!groupList.isEmpty()) {
                TRecord tosetRec = groupList.stream().filter(spc -> spc.variantRec.getInt(eElement.toset) == 1).findFirst().orElse(null);
                if (tosetRec != null) {
                    elem5e.addSpecific(tosetRec);
                    for (TRecord trec : specificList) {
                        if (groupList.contains(trec) == false) {
                            elem5e.addSpecific(trec);
                        }
                    }
                } else {
                    TRecord todefRec = groupList.stream().filter(spc -> spc.variantRec.getInt(eElement.todef) == 1).findFirst().orElse(null);
                    if (todefRec != null) {
                        elem5e.addSpecific(todefRec);
                        for (TRecord trec : specificList) {
                            if (groupList.contains(trec) == false) {
                                elem5e.addSpecific(trec);
                            }
                        }
                    }
                }
            } else {
                specificList.forEach(spc -> elem5e.addSpecific(spc)); //в спецификацию);
            }

        } catch (Exception e) {
            System.err.println("Error: TElement.details() " + e);
        }
    }

    public boolean variant(ElemSimple elem5e, Record elementRec) {
        try {
            //ФИЛЬТР вариантов
            return elementVar.filter(elem5e, elementRec);

        } catch (Exception e) {
            System.err.println("Error: TElement.variant() " + e);
            return false;
        }
    }
}
