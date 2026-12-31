package builder.making;

import dataset.Record;
import metadb.domain.eArtikl;
import metadb.domain.eGlasdet;
import metadb.domain.eGlasgrp;
import metadb.domain.eGlasprof;
import java.util.HashMap;
import java.util.List;
import builder.Wincalc;
import builder.model.ElemGlass;
import builder.param.FillingDet;
import builder.param.FillingVar;
import builder.model.ElemSimple;
import common.UCom;
import metadb.enums.Type;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;

/**
 * Заполнения
 */
public class TFilling extends Cal5e {

    private FillingVar fillingVar = null;
    private FillingDet fillingDet = null;

    public TFilling(Wincalc winc) {
        super(winc);
        fillingVar = new FillingVar(winc);
        fillingDet = new FillingDet(winc);
        prepare();
    }

    public TFilling(Wincalc winc, boolean shortPass) {
        super(winc);
        fillingVar = new FillingVar(winc);
        fillingDet = new FillingDet(winc);
        this.shortPass = shortPass;
        prepare();
    }

    //Только список заполнений системы
    public void prepare() {
        super.prepare();
    }

    public void variant() {
        try {
            ArrayList<ElemSimple> elemGlassList = UCom.filter(winc.listElem, Type.GLASS);
            //Цикл по списку заполнений
            for (ElemSimple elemGlass : elemGlassList) {
                variant((ElemSimple) elemGlass);
            }
        } catch (Exception e) {
            System.err.println("Error: TFilling.variant() " + e);
        }
    }

    public void variant(ElemSimple elem5e) {
        try {
            variantElems.clear();
            variantFilter.clear();
            ElemGlass elemGlass = (ElemGlass) elem5e;
            Double depth = elemGlass.artiklRec.getDbl(eArtikl.depth); //толщина стекда           
            ArrayList<ElemSimple> listFrame = UCom.filter(winc.listElem, Type.BOX_SIDE, Type.STV_SIDE, Type.IMPOST, Type.SHTULP, Type.STOIKA);
            Coordinate[] coo = elemGlass.owner.area.getGeometryN(2).getCoordinates();

            //Цикл по сторонам стеклопакета
            for (int indexSegm = 0; indexSegm < coo.length - 1; indexSegm++) {

                double ID = coo[indexSegm].z;
                elemGlass.side_index = indexSegm; //индекс стороны стеклопакета                
                elemGlass.side_frame = listFrame.stream().filter(e -> e.id == ID).findFirst().orElse(null);

                //Цикл по группам заполнений
                for (Record glasgrpRec : eGlasgrp.filter()) {
                    if (UCom.containsNumbJust(glasgrpRec.getStr(eGlasgrp.depth), depth) == true) { //доступные толщины 

                        //Цикл по профилям в группах заполнений
                        List<Record> glasprofList = eGlasprof.filter2(glasgrpRec.getInt(eGlasgrp.id)); //список профилей в группе заполнений
                        for (Record glasprofRec : glasprofList) {

                            if (elemGlass.side_frame.artiklRecAn.getInt(eArtikl.id) == glasprofRec.getInt(eGlasprof.artikl_id)) { //если артикулы совпали
                                if (List.of(1, 2, 3, 4).contains(glasprofRec.getInt(eGlasprof.inside))) {  //внутреннее заполнение допустимо

                                    variantElems.add(glasgrpRec);
                                    //ФИЛЬТР вариантов, параметры накапливаются в спецификации элемента
                                    if (fillingVar.filter(elemGlass, glasgrpRec) == true) {

                                        elemGlass.gzazo = glasgrpRec.getDbl(eGlasgrp.gap); //зазор между фальцем и стеклопакетом
                                        elemGlass.axisMap.put(indexSegm, glasprofRec.getDbl(eGlasprof.gsize)); //размер от оси до стеклопакета
                                        variantFilter.add(glasgrpRec);

                                        if (shortPass == false) {
                                            List<Record> glasdetList = eGlasdet.filter(glasgrpRec.getInt(eGlasgrp.id), elemGlass.artiklRec.getDbl(eArtikl.depth));
                                            details(elemGlass, glasgrpRec, glasdetList);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Filling.variant(elem5e) " + e);
        }
    }

    protected void details(ElemGlass elemGlass, Record glasgrpRec, List<Record> glasdetList) {
        try {
            //Цикл по списку детализации
            for (Record glasdetRec : glasdetList) {

                HashMap<Integer, String> mapParam = new HashMap<Integer, String>(); //тут накапливаются параметры element и specific                        

                //ФИЛЬТР детализации, параметры накапливаются в mapParam
                if (fillingDet.filter(mapParam, elemGlass, glasdetRec) == true) {
                    Record artiklRec = eArtikl.find(glasdetRec.getInt(eGlasdet.artikl_id), false);
                    TRecord spcAdd = new TRecord("ЗАП", glasdetRec, artiklRec, elemGlass, mapParam);
                    spcAdd.variantRec = glasgrpRec;
                    //Подбор текстуры
                    if (UColor.choiceFromArtOrSeri(spcAdd)) {
                        elemGlass.addSpecific(spcAdd);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Filling.details() " + e);
        }
    }
}
