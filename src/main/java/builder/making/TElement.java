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
import java.util.HashSet;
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

    public Set<Record> variantNuni = new HashSet<Record>();
    public Set<Record> variantWinc = new HashSet<Record>();
    public Set<Record> variantFilter = new HashSet<Record>();
    public Set<Record> elempar1Nuni = null;

    private ElementVar elementVar = null;
    private ElementDet elementDet = null;

    public TElement(Wincalc winc) {
        super(winc);
        elementVar = new ElementVar(winc);
        elementDet = new ElementDet(winc);
        prepare();
    }

    public TElement(Wincalc winc, boolean shortPass) {
        super(winc);
        this.shortPass = shortPass;      
        elementVar = new ElementVar(winc);
        elementDet = new ElementDet(winc);
        prepare(); 
    }

    //Только список профилей системы и аналогов
    public void prepare() {
        variantNuni.clear();
        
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
        variantNuni.addAll(elementLstMain);

        //Серии профилей
        final Set<Integer> serKeys = variantNuni.stream().filter(rec
                -> rec.get(eElement.groups1_id) != null).map(rec -> rec.getInt(eElement.groups1_id)).collect(Collectors.toSet());
        if (serKeys.isEmpty() == false) {
            final List<Record> elementLstSer = eElement.data().stream().filter(rec -> serKeys.contains(rec.getInt(eElement.groups1_id))).toList();
            variantNuni.addAll(elementLstSer);
        }

        final Set<Integer> fkKeys = variantNuni.stream().map(rec -> rec.getInt(eElement.id)).collect(Collectors.toSet());
        elempar1Nuni = eElempar1.data().stream().filter(rec -> fkKeys.contains(rec.getInt(eElempar1.element_id))).collect(Collectors.toSet());
    }

    //Идем по списку элементов
    public void variant() {
        try {
            ArrayList<ElemSimple> listElem = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE,
                    Type.IMPOST, Type.SHTULP, Type.STOIKA, Type.GLASS, Type.MOSQUIT); //список элементов конструкции

            //Цикл по списку элементов конструкции
            for (ElemSimple elem5e : listElem) {
                variant(elem5e);
            }
        } catch (Exception e) {
            System.err.println("Error: TElement.variant() " + e);
        }
    }

    //Идем по списку профилей
    public void variant(ElemSimple elem5e) {
        try {
            variantWinc.clear();
            List<Record> variantList = new ArrayList<Record>();

            //Москидка
            if (elem5e.type == Type.MOSQUIT) {
                ElemMosquit elemMosq = (ElemMosquit) elem5e;                
                variantList = List.of(eElement.find(elemMosq.sysprofRec.getInt(eElement.id))); //по id - профиля
                //Цикл по списку элементов сторон маскитки
                for (int side : List.of(0, 90, 180, 270)) {
                    elemMosq.anglHoriz = side; //устан. угол. проверяемой стороны
                    variantWinc.addAll(variantList);
                }
            } else {
                //Артикулы (основные или аналоги) профилей - artikl_id
                final int artiklID = elem5e.artiklRecAn.getInt(eArtikl.id);
                variantList = variantNuni.stream().filter(rec -> artiklID == rec.getInt(eElement.artikl_id)).toList();
                variantWinc.addAll(variantList);

                //Серии профилей - groups1_id
                int artID = elem5e.artiklRecAn.getInt(eArtikl.id);
                int serID = elem5e.artiklRecAn.getInt(eArtikl.groups4_id);
                variantList = variantNuni.stream().filter(rec -> serID == rec.getInt(groups1_id)
                        && artID != rec.getInt(artikl_id) && rec.getInt(todef) > 0).collect(Collectors.toList());
                variantWinc.addAll(variantList);
            }

            //Фильтр вариантам
            variantFilter.clear();
            for (Record variantRec : variantWinc) {

                //ФИЛЬТР вариантов, параметры накапливаются в спецификации элемента
                if (elementVar.filter(elem5e, variantRec) == true) {

                    //Выполним установочные параметры (не успользую)
                    elementVar.listenerFire();

                    UColor.colorRuleFromParam(elem5e); //правило подбора текстур по параметру

                    variantFilter.add(variantRec);
                }
            }

            //Группы составов  
            if (variantFilter.size() > 1) {
                List<Record> groupList = variantFilter.stream().filter(rec -> rec.get(eElement.groups2_id) != null).toList();
                if (groupList.isEmpty() == false) {
                    variantFilter.removeAll(groupList);

                    Record tosetRec = groupList.stream().filter(rec -> rec.getInt(eElement.toset) == 1).findFirst().orElse(null);
                    if (tosetRec != null) {
                        variantFilter.add(tosetRec);
                    } else {
                        Record todefRec = groupList.stream().filter(rec -> rec.getInt(eElement.todef) == 1).findFirst().orElse(null);
                        if (todefRec != null) {
                            variantFilter.add(todefRec);
                        }
                    }
                }
            }

            variantFilter.forEach(variantRec -> details(variantRec, elem5e));

        } catch (Exception e) {
            System.err.println("Error: TElement.variant(elem5e)" + e);
        }
    }

    protected void details(Record variantRec, ElemSimple elem5e) {
        try {
            if (shortPass == false) {

                List<Record> detailList = eElemdet.find(variantRec.getInt(eElement.id)); //список элем. детализации

                //Цикл по детализации
                for (Record detailRec : detailList) {
                    HashMap<Integer, String> mapParam = new HashMap<Integer, String>(); //тут накапливаются параметры детализации

                    //ФИЛЬТР детализации, параметры накапливаются в mapParam
                    if (elementDet.filter(mapParam, elem5e, detailRec) == true) {
                        Record artiklRec = eArtikl.find(detailRec.getInt(eElemdet.artikl_id));

                        TRecord spcAdd = new TRecord("ВСТ", variantRec, detailRec, artiklRec, elem5e, mapParam);

                        //Подбор текстуры
                        if (UColor.choiceFromArtOrSeri(spcAdd)) {

                            //Если в списке детализации элем.контейнер, 
                            //например профиль с префиксом @ в осн. специф.
                            if (TypeArt.isType(artiklRec, TypeArt.X101, TypeArt.X102,
                                    TypeArt.X103, TypeArt.X104, TypeArt.X105)) {

                                elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                elem5e.spcRec.color(spcAdd.colorID1, spcAdd.colorID2, spcAdd.colorID3);
                                elem5e.addSpecific(elem5e.spcRec); //в спецификацию 

                                //Контейнер маскитка не учавствует в цикле сторон
                            } else if (TypeArt.isType(artiklRec, TypeArt.X520)) {
                                ElemMosquit alemMosq = (ElemMosquit) elem5e;
                                if (alemMosq.anglHoriz == 0) {
                                    elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                    elem5e.spcRec.color(spcAdd.colorID1, spcAdd.colorID2, spcAdd.colorID3);
                                    elem5e.addSpecific(elem5e.spcRec); //в спецификацию     
                                }
                            } else {
                                elem5e.addSpecific(spcAdd); //в спецификацию
                            }
                        }
                    }
                }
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
            System.err.println("Error: TElement.variant(elem5e, elementRec) " + e);
            return false;
        }
    }
}
