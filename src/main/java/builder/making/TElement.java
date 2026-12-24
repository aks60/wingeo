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
import java.util.stream.Collectors;

//TODO Сделать составы для заполнений
/**
 * Составы.
 */
public class TElement extends Cal5e {

    public List<Record> elementLst = new ArrayList<Record>();
    public List<Record> elemvarLst = null;
    public List<Record> elemparLst = null;
    
    private ElementVar elementVar = null;
    private ElementDet elementDet = null;

    public TElement(Wincalc winc) {
        super(winc);
        elementVar = new ElementVar(winc);
        elementDet = new ElementDet(winc);
    }

    //Только список профилей системы и аналогов
    public void prepare() {
        
    }
            
    //Идем по списку профилей, смотрим, есть аналог, работаем с ним.
    public void variant() {
        ArrayList<ElemSimple> listElem = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE,
                Type.IMPOST, Type.SHTULP, Type.STOIKA, Type.GLASS, Type.MOSQUIT); //список элементов конструкции
        try {
            //Цикл по списку элементов конструкции
            for (ElemSimple elem5e : listElem) {

                if (elem5e.type == Type.MOSQUIT) {
                    ElemMosquit elemMosq = (ElemMosquit) elem5e;
                    //По id - профиля
                    List<Record> elementList4 = List.of(eElement.find(elemMosq.sysprofRec.getInt(eElement.id)));
                    //Цикл по списку элементов сторон маскитки
                    for (int side : List.of(0, 90, 180, 270)) {
                        elemMosq.anglHoriz = side; //устан. угол. проверяемой стороны
                        details(elementList4, elemMosq);
                    }
                } else {
                    //По artikl_id - артикула профилей
                    int artiklID = elem5e.artiklRecAn.getInt(eArtikl.id);
                    List<Record> elementList3 = filterCheckMark(artiklID);
                    details(elementList3, elem5e);

                    //По groups1_id - серии профилей
                    List<Record> elementList2 = eElement.filter4(elem5e.artiklRecAn); //список элементов в серии
                    details(elementList2, elem5e);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TElement.variant() " + e);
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

    protected void details(List<Record> elementList, ElemSimple elem5e) {
        try {
            //Цикл по вариантам
            for (Record elementRec : elementList) {

                //ФИЛЬТР вариантов, параметры накапливаются в спецификации элемента
                if (elementVar.filter(elem5e, elementRec) == true) {

                    //Выполним установочные параметры (не успользую)
                    elementVar.listenerFire();

                    UColor.colorRuleFromParam(elem5e); //правило подбора текстур по параметру
                    List<Record> elemdetList = eElemdet.find(elementRec.getInt(eElement.id)); //список элем. детализации

                    //Цикл по детализации
                    for (Record elemdetRec : elemdetList) {
                        HashMap<Integer, String> mapParam = new HashMap<Integer, String>(); //тут накапливаются параметры детализации

                        //ФИЛЬТР детализации, параметры накапливаются в mapParam
                        if (elementDet.filter(mapParam, elem5e, elemdetRec) == true) {

                            Record artiklRec = eArtikl.find(elemdetRec.getInt(eElemdet.artikl_id));
                            TRecord spcAdd = new TRecord("ВСТ", elemdetRec, artiklRec, elem5e, mapParam);

                            //Подбор текстуры
                            if (UColor.choiceFromArtOrSeri(spcAdd)) {

                                //Если в списке детализации элем.контейнер, 
                                //например профиль с префиксом @ в осн. специф.
                                if (TypeArt.isType(artiklRec, TypeArt.X101, TypeArt.X102,
                                        TypeArt.X103, TypeArt.X104, TypeArt.X105)) {
                                    elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                    elem5e.spcRec.colorID1 = spcAdd.colorID1;
                                    elem5e.spcRec.colorID2 = spcAdd.colorID2;
                                    elem5e.spcRec.colorID3 = spcAdd.colorID3;
                                    elem5e.addSpecific(elem5e.spcRec); //в спецификацию 

                                    //Контейнер маскитка не учавствует в цикле сторон
                                } else if (TypeArt.isType(artiklRec, TypeArt.X520)) {
                                    ElemMosquit alemMosq = (ElemMosquit) elem5e;
                                    if (alemMosq.anglHoriz == 0) {
                                        elem5e.spcRec.artiklRec(spcAdd.artiklRec); //подмена артикула в осн.спец.
                                        elem5e.spcRec.colorID1 = spcAdd.colorID1;
                                        elem5e.spcRec.colorID2 = spcAdd.colorID2;
                                        elem5e.spcRec.colorID3 = spcAdd.colorID3;
                                        elem5e.addSpecific(elem5e.spcRec); //в спецификацию     
                                    }
                                } else {
                                    elem5e.addSpecific(spcAdd); //в спецификацию
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: TElement.details() " + e);
        }
    }

    //Галочки по умолчанию, обязательно, состав
    public List<Record> filterCheckMark(int artiklID) {
        List<Record> list = eElement.data().stream().filter(rec -> artiklID == rec.getInt(eElement.artikl_id)
                && rec.getInt(eElement.todef) > 0).collect(Collectors.toList());

        return list;
    }
}
