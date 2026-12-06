package builder.model;

import builder.Wincalc;
import builder.making.TRecord;
import builder.making.UColor;
import builder.script.GsonElem;
import common.UCom;
import metadb.domain.eArtikl;
import metadb.domain.eSysprof;
import metadb.domain.eSyssize;
import metadb.enums.Layout;
import metadb.enums.PKjson;
import metadb.enums.TypeArt;
import metadb.enums.UseSide;
import java.awt.Shape;
import java.util.List;
import java.util.stream.IntStream;
import org.locationtech.jts.awt.ShapeWriter;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import dataset.Record;
import metadb.enums.TypeJoin;
import org.locationtech.jts.geom.LineSegment;

public class ElemFrame extends ElemSimple {

    public double radiusArc = 0; //радиус арки
    public double lengthArc = 0; //длина арки  

    public ElemFrame(Wincalc winc, double id, GsonElem gson, AreaSimple owner) {
        super(winc, id, gson, owner);
        addListener();
    }

    //Test
    public ElemFrame(double id, GsonElem gson) {
        super(id, gson);
        addListener();
    }

    /**
     * Профиль через параметр или первая запись в системе см. табл. sysprof Цвет
     * если нет параметра то берём winc.color.
     */
    @Override
    public void initArtikle() {
        try {
            colorID1 = (UPar.isFinite(gson.param, PKjson.colorID1)) ? gson.param.get(PKjson.colorID1).getAsInt() : owner.colorID1;
            colorID2 = (UPar.isFinite(gson.param, PKjson.colorID2)) ? gson.param.get(PKjson.colorID2).getAsInt() : owner.colorID2;
            colorID3 = (UPar.isFinite(gson.param, PKjson.colorID3)) ? gson.param.get(PKjson.colorID3).getAsInt() : owner.colorID3;

            if (UPar.isFinite(gson.param, PKjson.sysprofID)) { //профили через параметр
                sysprofRec = eSysprof.find3(gson.param.get(PKjson.sysprofID).getAsInt());

            } else if (owner.sysprofRec != null) { //профили через параметр рамы, створки
                sysprofRec = owner.sysprofRec;
            } else {
                if (Layout.BOT.equals(layout())) {
                    sysprofRec = eSysprof.find5(winc.nuni, type.id2, UseSide.BOT, UseSide.HORIZ);
                } else if (Layout.RIG.equals(layout())) {
                    sysprofRec = eSysprof.find5(winc.nuni, type.id2, UseSide.RIGHT, UseSide.VERT);
                } else if (Layout.TOP.equals(layout())) {
                    sysprofRec = eSysprof.find5(winc.nuni, type.id2, UseSide.TOP, UseSide.HORIZ);
                } else if (Layout.LEF.equals(layout())) {
                    sysprofRec = eSysprof.find5(winc.nuni, type.id2, UseSide.LEFT, UseSide.VERT);
                } else {
                    sysprofRec = eSysprof.find5(winc.nuni, type.id2, UseSide.ANY, UseSide.ANY);
                }
            }

            artiklRec = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), false); //артикул
            artiklRecAn = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), true); //аналог 

        } catch (Exception e) {
            System.err.println("Error: ElemFrame.initArtikle() " + e);
        }
    }

    //Рассчёт полигона стороны рамы
    @Override
    public void setLocation() {
        try {
            Geometry geoShell = owner.area.getGeometryN(0), geoInner = owner.area.getGeometryN(1); //внешн. и внутр. ареа
            Coordinate cooSh[] = geoShell.getCoordinates(), cooIn[] = geoInner.getCoordinates();

            for (int i = 0; i < cooSh.length; i++) {
                if (cooSh[i].z == this.id) {
                    ElemJoining elemJoin1 = UCom.joinObj(winc.listJoin, cooSh[i].x, cooSh[i].y);
                    ElemJoining elemJoin2 = UCom.joinObj(winc.listJoin, cooSh[i + 1].x, cooSh[i + 1].y);
                    ElemJoining elemJoin2a = UCom.joinObj(winc.listJoin, this.x2(), this.y2());
                    TypeJoin typeJoin1 = elemJoin1.type();
                    TypeJoin typeJoin2 = elemJoin2.type();
                    TypeJoin typeJoin2a = elemJoin2a.type();

                    if (this.h() != null) { //полигон арки
                        this.area = UGeo.polyCurve(geoShell, geoInner, this.id);

                    } else { //полигон рамы
                        double[] xy0 = {0, 0}, xy1 = {0, 0}, xy2 = {0, 0}, xy3 = {0, 0};
                        if (elemJoin2 != null && (elemJoin2.type() == TypeJoin.ANG1 || elemJoin2.type() == TypeJoin.ANG2)) {
                            LineSegment seg = new LineSegment(this.x1(), this.y1(), this.x2(), this.y2()).offset(-this.artiklRec.getDbl(eArtikl.height));
                            if (i == 0) {
                                xy0[0] = cooSh[i].x;
                                xy0[1] = (elemJoin1.type() == TypeJoin.ANGL) ? cooSh[i].y : cooIn[i].y;

                                xy1[0] = cooSh[i + 1].x;
                                xy1[1] = (elemJoin2.type() == TypeJoin.ANGL) ? cooSh[i + 1].y : cooIn[i + 1].y;

                                xy2[0] = cooIn[i + 1].x;
                                xy2[1] = cooIn[i + 1].y;

                                xy3[0] = cooIn[i].x;
                                xy3[1] = cooIn[i].y;

                            } else if (i == 1) {
                                xy0[0] = cooSh[i].x;
                                xy0[1] = cooSh[i].y;

                                xy1[0] = cooSh[i + 1].x;
                                xy1[1] = cooSh[i + 1].y;

                                xy2[0] = (elemJoin2.type() == TypeJoin.ANGL) ? cooSh[i + 1].x : cooIn[i + 1].x;
                                xy2[1] = cooIn[i + 1].y;

                                xy3[0] = (elemJoin1.type() == TypeJoin.ANGL) ? cooSh[i].x : cooIn[i].x;
                                xy3[0] = cooSh[i].y;

                            } else if (i == 2) {
                                xy0[0] = cooSh[i].x;
                                xy0[1] = (elemJoin1.type() == TypeJoin.ANGL) ? cooSh[i].y : cooIn[i].y;

                                xy1[0] = cooSh[i + 1].x;
                                xy1[1] = (elemJoin2.type() == TypeJoin.ANGL) ? cooSh[i + 1].y : cooIn[i + 1].y;

                                xy2[0] = cooIn[i + 1].x;
                                xy2[1] = cooIn[i + 1].y;

                                xy3[0] = cooIn[i].x;
                                xy3[1] = cooIn[i].y;

                            } else if (i == 3) {
                                xy0[0] = cooSh[i].x;
                                xy0[1] = cooSh[i].y;

                                xy1[0] = cooSh[i + 1].x;
                                xy1[1] = cooSh[i + 1].y;

                                xy2[0] = (elemJoin2.type() == TypeJoin.ANGL) ? cooSh[i + 1].x : cooIn[i + 1].x;
                                xy2[1] = cooIn[i + 1].y;

                                xy3[0] = (elemJoin1.type() == TypeJoin.ANGL) ? cooSh[i].x : cooIn[i].x;
                                xy3[1] = cooIn[i].y;

                            }
                            this.area = UGeo.newPolygon(xy0[0], xy0[1], xy1[0], xy1[1], xy2[0], xy2[1], xy3[0], xy3[1]);

                        } else {
                            this.area = UGeo.newPolygon(this.x1(), this.y1(), this.x2(), this.y2(), cooIn[i + 1].x, cooIn[i + 1].y, cooIn[i].x, cooIn[i].y);
                        }
                    }
                    break;
                }
            }

            //Test.init(owner.area.getGeometryN(0), owner.area.getGeometryN(1));
        } catch (Exception e) {
            System.err.println("Error: ElemFrame.setLocation " + e);
        }
    }

    //Главная спецификация
    @Override
    public void setSpecific() {  //добавление основной спецификации
        try {
            this.spcRec.place = "ВСТ." + layout().name.substring(0, 1).toLowerCase();
            spcRec.artiklRec(artiklRec);
            spcRec.color(colorID1, colorID2, colorID3);
            Coordinate coo[] = this.area.getCoordinates();

            //Углы реза (у элем. рамы всегда 4 вершины)
            if (this.h() != null) {
                double h = this.artiklRecAn.getDbl(eArtikl.height);
                int index = IntStream.range(1, coo.length).filter(j -> coo[j - 1].distance(coo[j]) > h).findFirst().getAsInt();
                spcRec.anglCut0 = UGeo.anglCut(coo[coo.length - 2], coo[0], coo[1]);
                spcRec.anglCut1 = UGeo.anglCut(coo[index - 2], coo[index - 1], coo[index]);

            } else {
                spcRec.anglCut0 = UGeo.anglCut(coo[coo.length - 2], coo[0], coo[1]);
                spcRec.anglCut1 = UGeo.anglCut(coo[coo.length - 5], coo[coo.length - 4], coo[coo.length - 3]);
            }
            Record artiklRec1 = UCom.joinEl(this, 0).artiklRec;
            Record artiklRec2 = UCom.joinEl(this, 1).artiklRec;
            Record syssizRec1 = eSyssize.find(artiklRec1);
            Record syssizRec2 = eSyssize.find(artiklRec2);
            double prip1 = (syssizRec1.getDbl(eSyssize.prip) == 0) ? 0 : syssizRec1.getDbl(eSyssize.prip);
            double prip2 = (syssizRec2.getDbl(eSyssize.prip) == 0) ? 0 : syssizRec2.getDbl(eSyssize.prip);
            spcRec.width = (winc.syssizRec == null) ? length() : length() + prip1 + prip2;
            spcRec.height = artiklRec.getDbl(eArtikl.height);

            //ElemJoin elemJoin = winc.listJoin.stream().filter(join -> join.type() == TypeJoin.ANG1 && join.elem1)
            //Object param = Par5s.joiningFind(rascRec.getInt(eArtikl.id), owner.artiklRec.getInt(eArtikl.id), 40, "4044");
            //double paramDw = (param != null && param instanceof Double) ? Double.parseDouble(param.toString()) : 0.0;
            //Test.init(this.area);
        } catch (Exception e) {
            System.err.println("Error: ElemFrame.setSpecific() " + e);
        }
    }

    //Вложеная спецификация
    @Override
    public void addSpecific(TRecord spcAdd) { //добавление спесификаций зависимых элементов
        try {
            if (spcAdd.artiklRec.getStr(eArtikl.code).substring(0, 1).equals("@")) {
                return;
            }
            spcAdd.count = UPar.to_11030_12060_14030_15040_25060_33030_34060_38030_39060(spcAdd); //кол. ед. с учётом парам. 
            spcAdd.count += UPar.to_14050_24050_33050_38050(spcRec, spcAdd); //кол. ед. с шагом
            spcAdd.width += UPar.to_12050_15050_34051_39020(spcAdd); //поправка мм
            //Армирование
            if (TypeArt.isType(spcAdd.artiklRec, TypeArt.X107)) {
                spcAdd.place = "ВСТ." + layout().name.substring(0, 1).toLowerCase();
                spcAdd.setAnglCut(90, 90);
                spcRec.anglHoriz = UGeo.anglHor(x1(), y1(), x2(), y2());

                spcAdd.width += length();

                if ("от внутреннего угла".equals(spcAdd.getParam(null, 34010))) {
                    double dw1 = artiklRec.getDbl(eArtikl.height) / Math.tan(Math.toRadians(spcRec.anglCut0));
                    double dw2 = artiklRec.getDbl(eArtikl.height) / Math.tan(Math.toRadians(spcRec.anglCut1));
                    spcAdd.width = spcAdd.width + 2 * winc.syssizRec.getDbl(eSyssize.prip) - dw1 - dw2;

                } else if ("от внутреннего фальца".equals(spcAdd.getParam(null, 34010))) {
                    Double dw1 = (artiklRec.getDbl(eArtikl.height) - artiklRec.getDbl(eArtikl.size_falz)) / Math.tan(Math.toRadians(spcRec.anglCut0));
                    Double dw2 = (artiklRec.getDbl(eArtikl.height) - artiklRec.getDbl(eArtikl.size_falz)) / Math.tan(Math.toRadians(spcRec.anglCut1));
                    spcAdd.width = spcAdd.width + 2 * winc.syssizRec.getDbl(eSyssize.prip) - dw1 - dw2;
                }

            } else {
                //Выбран авто расчет подвеса
                if (spcAdd.getParam("null", 24013).equals("null") == false) {
                    if (spcAdd.getParam("null", 24013).equals("Да")) {
                        int color = root.colorID1;
                        if (root.colorID1 != spcAdd.colorID1) {
                            return;
                        }
                    }
                }
                //Установить текстуру
                if (spcAdd.getParam("null", 24006).equals("null") == false) {
                    int colorID = -1;
                    AreaStvorka elemStv = ((AreaStvorka) owner);
                    AreaSimple areaStv = ((AreaSimple) owner);
                    if ("по текстуре ручки".equals(spcAdd.getParam("null", 24006))) {
                        colorID = UColor.findColorFromArtdet(spcAdd.artiklRec.getInt(eArtikl.id), 1, elemStv.handColor[0]);

                    } else if ("по текстуре подвеса".equals(spcAdd.getParam("null", 24006))) {
                        for (ElemSimple elem : areaStv.frames) {
                            for (TRecord spc : elem.spcRec.spcList) {
                                if (spc.artiklRec.getInt(eArtikl.level1) == 2 && spc.artiklRec.getInt(eArtikl.level2) == 12) {
                                    colorID = UColor.findColorFromArtdet(spcAdd.artiklRec.getInt(eArtikl.id), 1, spc.colorID1);
                                }
                            }
                        }

                    } else if ("по текстуре замка".equals(spcAdd.getParam("null", 24006))) {
                        for (ElemSimple elem : areaStv.frames) {
                            for (TRecord spc : elem.spcRec.spcList) {
                                if (spc.artiklRec.getInt(eArtikl.level1) == 2 && spc.artiklRec.getInt(eArtikl.level2) == 9) {
                                    colorID = UColor.findColorFromArtdet(spcAdd.artiklRec.getInt(eArtikl.id), 1, spc.colorID1);
                                }
                            }
                        }
                    }
                    if (colorID != -1) {
                        spcAdd.colorID1 = colorID;
                        spcAdd.colorID2 = colorID;
                        spcAdd.colorID3 = colorID;
                    }
                }
                //Ручка от низа створки, мм 
                if (spcAdd.getParam("null", 24072, 25072).equals("null") == false) {
                    if (builder.making.TFurniture.determOfSide(owner) == this) {
                        AreaStvorka stv = (AreaStvorka) owner;
                        stv.handHeight = UCom.getDbl(spcAdd.getParam(stv.handHeight, 24072, 25072));
                    }
                }
                //Укорочение от
                if (spcAdd.getParam("null", 25013).equals("null") == false) {
                    if ("длины стороны".equals(spcAdd.getParam("null", 25013))) {
                        spcAdd.width = length() - UCom.getDbl(spcAdd.getParam(0, 25030)); //укорочение, мм

                    } else if ("высоты ручки".equals(spcAdd.getParam("null", 25013))) {
                        AreaStvorka stv = (AreaStvorka) owner;
                        spcAdd.width = stv.handHeight - UCom.getDbl(spcAdd.getParam(0, 25030)); //укорочение, мм

                    } else if ("сторона - выс. ручки".equals(spcAdd.getParam("null", 25013))) {
                        AreaStvorka stv = (AreaStvorka) owner;
                        spcAdd.width = lengthArc - stv.handHeight - UCom.getDbl(spcAdd.getParam(0, 25030)); //укорочение, мм                        

                    } else if ("половины стороны".equals(spcAdd.getParam("null", 25013))) {
                        spcAdd.width = (lengthArc / 2) - UCom.getDbl(spcAdd.getParam(0, 25030)); //укорочение, мм 
                    }
                }
                //Фурнитура
                if (TypeArt.isType(spcAdd.artiklRec, TypeArt.X109)) {
                    if (layout().id == Integer.valueOf(spcAdd.getParam("0", 24010, 25010, 38010, 39002))) {  //"номер стороны"   
                        if ("null".equals(spcAdd.getParam("null", 25013)) == false //"укорочение от"
                                && spcAdd.getParam(0, 25030).equals(0) == false) { //"укорочение, мм"  
                            spcAdd.width = UPar.to_25013(spcRec, spcAdd); //укорочение от высоты ручки
                        }
                    } else {
                        spcAdd.width += width() + winc.syssizRec.getDbl(eSyssize.prip) * 2;
                    }

                } else if (List.of(1, 3, 5).contains(spcAdd.artiklRec.getInt(eArtikl.level1)) && spcRec.id != spcAdd.id) {
                    spcAdd.width += spcRec.width;
                }
            }
            UPar.to_12075_34075_39075(this, spcAdd); //углы реза
            UPar.to_34077_39077(spcAdd); //задать Угол_реза_1/Угол_реза_2
            spcAdd.height = UCom.getDbl(spcAdd.getParam(spcAdd.height, 40006)); //высота заполнения, мм 
            spcAdd.width = UPar.to_12065_15045_25040_34070_39070(spcAdd); //длина мм
            spcAdd.width = UCom.getDbl(spcAdd.getParam(spcAdd.width, 40004)); //ширина заполнения, мм        
            spcAdd.width = spcAdd.width * UPar.to_12030_15030_25035_34030_39030(spcAdd);//"[ * коэф-т ]"
            spcAdd.width = spcAdd.width / UPar.to_12040_15031_25036_34040_39040(spcAdd);//"[ / коэф-т ]"
            UPar.to_40005_40010(spcAdd); //Поправка на стороны четные/нечетные (ширины/высоты), мм
            UPar.to_40007(spcAdd); //высоту сделать длиной
            spcAdd.count = UPar.to_11070_12070_33078_34078(spcAdd); //ставить однократно
            spcAdd.count = UPar.to_39063(spcAdd); //округлять количество до ближайшего

            if (spcRec.id != spcAdd.id) {
                spcRec.spcList.add(spcAdd);
            }

        } catch (Exception e) {
            System.err.println("Error: ElemFrame.addSpecific() " + e);
        }
    }

    //Линии размерности
    @Override
    public void paint() {
        try {
            if (this.area != null && winc.sceleton == false) {

                super.paint();
                winc.gc2d.setColor(this.color());
                Shape shape = new ShapeWriter().toShape(this.area.getGeometryN(0));
                winc.gc2d.fill(shape);

                winc.gc2d.setColor(new java.awt.Color(000, 000, 000));
                winc.gc2d.draw(shape);

            } else if (this.area != null) {
                winc.gc2d.setColor(new java.awt.Color(000, 000, 255));
                Shape shape = new ShapeWriter().toShape(this.area.getGeometryN(0));
                winc.gc2d.draw(shape);
            }
        } catch (Exception e) {
            System.err.println("Error: ElemFrame.paint() " + e);
        }
    }

    // <editor-fold defaultstate="collapsed" desc="GET-SET">
    @Override
    public Double x2() {
        for (int i = 0; i < owner.frames.size(); i++) {
            if (owner.frames.get(i).x1() == this.x1() && owner.frames.get(i).y1() == this.y1()) {
                return owner.frames.get((i == owner.frames.size() - 1) ? 0 : i + 1).x1();
            }
        }
        return null;
    }

    @Override
    public Double y2() {
        for (int i = 0; i < owner.frames.size(); i++) {
            if (owner.frames.get(i).x1() == this.x1() && owner.frames.get(i).y1() == this.y1()) {
                return owner.frames.get((i == owner.frames.size() - 1) ? 0 : i + 1).y1();
            }
        }
        return null;
    }

    @Override
    public void x2(double v) {
        for (int i = 0; i < owner.frames.size(); i++) {
            if (owner.frames.get(i).x1() == this.x1() && owner.frames.get(i).y1() == this.y1()) {
                owner.frames.get((i == owner.frames.size() - 1) ? 0 : i + 1).x1(v);
                return;
            }
        }
    }

    @Override
    public void y2(double v) {
        for (int i = 0; i < owner.frames.size(); i++) {
            if (owner.frames.get(i).x1() == this.x1() && owner.frames.get(i).y1() == this.y1()) {
                owner.frames.get((i == owner.frames.size() - 1) ? 0 : i + 1).y1(v);
                return;
            }
        }
    }
    // </editor-fold>     
}
