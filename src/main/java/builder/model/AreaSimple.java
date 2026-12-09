package builder.model;

import metadb.enums.PKjson;
import metadb.enums.UseType;
import metadb.enums.TypeJoin;
import metadb.enums.Type;
import builder.Wincalc;
import builder.making.UColor;
import builder.script.GsonElem;
import common.UCom;
import metadb.domain.eArtikl;
import metadb.domain.eSysprof;
import java.awt.Font;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static java.util.stream.Collectors.toList;
import metadb.domain.eJoining;
import metadb.domain.eJoinpar1;
import metadb.domain.eJoinvar;
import org.locationtech.jts.algorithm.PointLocation;
import org.locationtech.jts.awt.ShapeWriter;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineSegment;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Polygon;

public class AreaSimple extends Com5t {

    public ArrayList<ElemSimple> frames = new ArrayList<ElemSimple>(); //список рам
    public ArrayList<Com5t> childs = new ArrayList<Com5t>(); //дети

    public AreaSimple(Wincalc winc, GsonElem gson, AreaSimple owner) {
        super(winc, gson.id, gson, owner);
        winc.listArea.add(this);
        winc.listAll.add(this);
    }

    public void initArtikle() {
        try {
            if (UPar.isFinite(gson.param, PKjson.sysprofID)) {//профили через параметр
                sysprofRec = eSysprof.find3(gson.param.get(PKjson.sysprofID).getAsInt());
                artiklRec = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), false); //первый артикул из сист. профилей
                artiklRecAn = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), true); //аналог
            } else {
                UseType useType = (this instanceof AreaStvorka) ? UseType.STVORKA : UseType.FRAME;
                sysprofRec = eSysprof.find2(winc.nuni, useType); //первая.запись коробки
                artiklRec = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), false); //первый артикул из сист. профилей
                artiklRecAn = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), true); //аналог                
            }
            if (this instanceof AreaStvorka) {
                colorID1 = (UPar.isFinite(gson.param, PKjson.colorID1))
                        ? gson.param.get(PKjson.colorID1).getAsInt() : owner.colorID1;
                colorID2 = (UPar.isFinite(gson.param, PKjson.colorID2))
                        ? gson.param.get(PKjson.colorID2).getAsInt() : owner.colorID2;
                colorID3 = (UPar.isFinite(gson.param, PKjson.colorID3))
                        ? gson.param.get(PKjson.colorID3).getAsInt() : owner.colorID3;
            } else {
                colorID1 = (UPar.isFinite(gson.param, PKjson.colorID1))
                        ? gson.param.get(PKjson.colorID1).getAsInt() : (winc.gson.color1 == -3)
                        ? UColor.findColorFromArtdet(sysprofRec.getInt(eSysprof.artikl_id)) : winc.gson.color1; //базовый
                colorID2 = (UPar.isFinite(gson.param, PKjson.colorID2))
                        ? gson.param.get(PKjson.colorID2).getAsInt() : (winc.gson.color2 == -3)
                        ? UColor.findColorFromArtdet(sysprofRec.getInt(eSysprof.artikl_id)) : winc.gson.color2; //внутр
                colorID3 = (UPar.isFinite(gson.param, PKjson.colorID3))
                        ? gson.param.get(PKjson.colorID3).getAsInt() : (winc.gson.color3 == -3)
                        ? UColor.findColorFromArtdet(sysprofRec.getInt(eSysprof.artikl_id)) : winc.gson.color3; //внещний
            }

        } catch (Exception e) {
            System.err.println("Error: AreaSimple.initArtikle() " + e);
        }
    }

    public void setLocation() {
    }

    //L - угловое
    public void setJoining() {
        try {
            if (owner == root) {

            }
            Set<Double> hs = new HashSet<Double>();
            Coordinate[] cooOwn = this.owner.area.getGeometryN(0).getCoordinates();
            Coordinate[] coo = this.area.getGeometryN(0).getCoordinates();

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

                    out1:
                    //Цыкл по соединениям
                    for (dataset.Record joiningRec : winc.connect.joiningLst) {
                        if (artiklID1 == joiningRec.getInt(eJoining.artikl_id1) && artiklID2 == joiningRec.getInt(eJoining.artikl_id2)) {
                            //Цыкл по вариантам
                            for (dataset.Record joinvarRec : winc.connect.joinvarLst) {
                                if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id)) {
                                    //Цыкл по параметрам
                                    for (dataset.Record joinparRec : winc.connect.joinparLst) {
                                        //Фильтр вариантов
                                        if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                            b = winc.connect.joiningVar.filter(elemJoin, joinvarRec);
                                            if (b == false) {
                                                break;
                                            }
                                        }
                                    }
                                    if (b == true) {
                                        elemJoin.type(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)));
                                        break out1;
                                    }
                                }
                            }
                        }
                    }
                    out2:
                    //Если неудача ищем зеркальное использование
                    if (countJoin == winc.listJoin.size()) {
                        //Цыкл по соединениям
                        for (dataset.Record joiningRec : winc.connect.joiningLst) {
                            if (artiklID2 == joiningRec.getInt(eJoining.artikl_id1) && artiklID1 == joiningRec.getInt(eJoining.artikl_id2)) {
                                //Цыкл по вариантам
                                for (dataset.Record joinvarRec : winc.connect.joinvarLst) {
                                    if (joiningRec.getInt(eJoining.id) == joinvarRec.getInt(eJoinvar.joining_id) && joinvarRec.getInt(eJoinvar.mirr) == 1) {
                                        //Цыкл по параметрам
                                        for (dataset.Record joinparRec : winc.connect.joinparLst) {
                                            //Фильтр вариантов
                                            if (joinvarRec.getInt(eJoinvar.id) == joinparRec.getInt(eJoinpar1.joinvar_id)) {
                                                b = winc.connect.joiningVar.filter(elemJoin, joinvarRec);
                                                if (b == false) {
                                                    break;
                                                }
                                            }
                                        }
                                        if (b == true) {
                                            elemJoin.type(TypeJoin.get(joinvarRec.getInt(eJoinvar.types)));
                                            break out2;
                                        }
                                    }
                                }
                            }
                        }
                    }
                    winc.listJoin.add(elemJoin);
                }
            }
        } catch (Exception e) {
            System.err.println("Error: Joining.fast() " + e);
        }
    }

    //Прорисовка размерных линий и точек движения сегментов
    @Override
    public void paint() {
        try {
            if (winc.sceleton == false) {
                if (this.type != Type.STVORKA) {
                    ArrayList<ElemSimple> elems = UCom.filter(winc.listElem,
                            Type.BOX_SIDE, Type.IMPOST, Type.SHTULP, Type.STOIKA);
                    for (ElemSimple el : elems) { //Точки движения сегментов
                        if (el.passMask[1] > 0) {

                            double SIZE = 20;
                            winc.gc2d.setColor(new java.awt.Color(255, 000, 000));

                            //Хвост вектора, точка круг
                            if (el.passMask[0] == 0) {
                                Arc2D arc = new Arc2D.Double(el.x1() - SIZE / 2, el.y1() - SIZE / 2, SIZE, SIZE, 0, 360, Arc2D.OPEN);
                                winc.gc2d.draw(arc);

                                //Начало вектора. точка круг
                            } else if (el.passMask[0] == 1) {
                                Arc2D arc = new Arc2D.Double(el.x2() - SIZE / 2, el.y2() - SIZE / 2, SIZE, SIZE, 0, 360, Arc2D.OPEN);
                                winc.gc2d.draw(arc);

                                //Середина вектора. точка квадрат
                            } else if (el.passMask[0] == 2) {
                                if (el.h() != null) { //арка
                                    List<Coordinate> list = Arrays.asList(owner.area.getGeometryN(0).getCoordinates())
                                            .stream().filter(c -> c.z == el.id).collect(toList());
                                    int i = list.size() / 2; //index середины дуги
                                    Coordinate c1 = list.get(i), c2 = list.get(i + 1);
                                    Coordinate smid = new LineSegment(c1.x, c1.y, c2.x, c2.y).midPoint();
                                    Rectangle2D rec = new Rectangle2D.Double(smid.x - SIZE / 2, smid.y - SIZE / 2, SIZE, SIZE);
                                    winc.gc2d.draw(rec);

                                } else {
                                    Coordinate smid = new LineSegment(el.x1(), el.y1(), el.x2(), el.y2()).midPoint();
                                    Rectangle2D rec = new Rectangle2D.Double(smid.x - SIZE / 2, smid.y - SIZE / 2, SIZE, SIZE);
                                    winc.gc2d.draw(rec);
                                }
                            }
                        }
                    }

                    {   //Размерные линии
                        winc.gc2d.setColor(new java.awt.Color(0, 0, 0));
                        Envelope frameEnvelope = winc.root.area.getGeometryN(0).getEnvelopeInternal();
                        HashSet<Double> hsHor = new HashSet<Double>(), hsVer = new HashSet<Double>();
                        if (this.type != Type.DOOR) {

                            for (AreaSimple area5e : winc.listArea) {
                                Geometry frameBox = (area5e.type == Type.STVORKA) ? area5e.area.getGeometryN(3) : area5e.area.getGeometryN(0);
                                Coordinate coo[] = frameBox.getCoordinates();

                                if (this instanceof AreaArch) {
                                    Geometry geo1 = this.area.getGeometryN(0);
                                    Envelope env = geo1.getEnvelopeInternal();
                                    hsVer.add(env.getMinY());
                                }
                                for (int i = 1; i < coo.length; i++) {
                                    Coordinate c1 = coo[i - 1], c2 = coo[i];

                                    if (c2.z != c1.z && Math.abs(c2.x - c1.x) > 0.09) {
                                        hsHor.add(c2.x);
                                    }
                                    if (c2.z != c1.z && Math.abs(c2.y - c1.y) > 0.09) {
                                        hsVer.add(c2.y);
                                    }
                                }
                            }
                        } else {
                            Geometry geoShell = this.area.getGeometryN(0);
                            Coordinate cooShell[] = geoShell.getCoordinates();
                            for (int i = 1; i < cooShell.length; i++) {
                                Coordinate c1 = cooShell[i - 1], c2 = cooShell[i];

                                if (c2.z != c1.z && Math.abs(c2.x - c1.x) > 0.09) {
                                    hsHor.add(c2.x);
                                }
                                if (c2.z != c1.z && Math.abs(c2.y - c1.y) > 0.09) {
                                    hsVer.add(c2.y);
                                }
                            }
                            for (ElemSimple elem5e : UCom.filter(winc.listElem, Type.IMPOST)) {
                                hsVer.add(elem5e.y1());
                            }
                        }
                        List<Double> listHor = new ArrayList<Double>(hsHor);
                        List<Double> listVer = new ArrayList<Double>(hsVer);
                        Collections.sort(listHor);
                        Collections.sort(listVer);

                        Font font = new Font("Dialog", 0, UCom.scaleFont(winc.scale)); //размер шрифта (см. canvas)
                        winc.gc2d.setFont(font);
                        AffineTransform matrix = winc.gc2d.getTransform();
                        Rectangle2D metricTxt = font.getStringBounds("999.99", winc.gc2d.getFontRenderContext());

                        //По горизонтали
                        for (int i = 1; i < listHor.size(); ++i) {
                            double dx = listHor.get(i) - listHor.get(i - 1);
                            if (Math.abs(dx) > 0.04) {

                                String txt = UCom.format(dx, -1); //текст разм.линии
                                Rectangle2D metricNumb = font.getStringBounds(txt, winc.gc2d.getFontRenderContext()); //логические границы строки
                                double tail[] = {listHor.get(i - 1), listHor.get(i)}; //x1, x2 хвост вращения вектора
                                int len = (int) Math.ceil(((dx) - (metricNumb.getWidth() + 10)) / 2); //длина до начала(конца) текста
                                double length = Math.round(dx); //длина вектора

                                //Размерные линии
                                Geometry lineTip1 = UGeo.lineTip((i == 1), tail[0], frameEnvelope.getMaxY() + metricNumb.getHeight() / 2, 180, len);
                                Shape shape = new ShapeWriter().toShape(lineTip1);
                                winc.gc2d.draw(shape);
                                Geometry lineTip2 = UGeo.lineTip((i == (listHor.size() - 1)), tail[1], frameEnvelope.getMaxY() + metricNumb.getHeight() / 2, 0, len);
                                shape = new ShapeWriter().toShape(lineTip2);
                                winc.gc2d.draw(shape);

                                //Текст на линии
                                double pxy[] = {listHor.get(i - 1) + len + 8, frameEnvelope.getMaxY() + metricTxt.getHeight() * .86}; //точка начала текста
                                if (length < metricTxt.getWidth()) {
                                    pxy[1] = pxy[1] + metricTxt.getHeight() / 2;
                                    winc.gc2d.drawString(txt, (int) pxy[0], (int) (pxy[1]));
                                } else {
                                    winc.gc2d.drawString(txt, (int) pxy[0], (int) pxy[1]);
                                }
                                winc.gc2d.setTransform(matrix);
                            }
                        }

                        //По вертикали
                        for (int i = 1; i < listVer.size(); ++i) {
                            double dy = listVer.get(i) - listVer.get(i - 1);
                            if (Math.abs(dy) > 0.04) {

                                String txt = UCom.format(dy, -1); //текст разм.линии
                                Rectangle2D metricNumb = font.getStringBounds(txt, winc.gc2d.getFontRenderContext()); //логические границы строки
                                int tail[] = {(int) Math.ceil(listVer.get(i - 1)), (int) Math.ceil(listVer.get(i))};  //y1, y2 хвост вращения вектора
                                int len = (int) Math.round((dy - metricNumb.getWidth() - 10) / 2); //длина до начала(конца) текста
                                double length = Math.round(dy); //длина вектора

                                //Размерные линии
                                Geometry lineTip1 = UGeo.lineTip((i == 1), frameEnvelope.getMaxX() + metricNumb.getHeight() / 2, tail[0], -90, len);
                                Shape shape = new ShapeWriter().toShape(lineTip1);
                                winc.gc2d.draw(shape);
                                Geometry lineTip2 = UGeo.lineTip((i == (listVer.size() - 1)), frameEnvelope.getMaxX() + metricNumb.getHeight() / 2, tail[1], 90, len);
                                shape = new ShapeWriter().toShape(lineTip2);
                                winc.gc2d.draw(shape);

                                //Текст на линии
                                double pxy[] = {frameEnvelope.getMaxX() + metricTxt.getHeight() - 6, listVer.get(i) - len}; //точка врашения и начала текста                    
                                if (length < (metricTxt.getWidth())) {
                                    winc.gc2d.drawString(txt, (int) (pxy[0] + 4), (int) (pxy[1] - metricTxt.getHeight() / 2));
                                } else {
                                    winc.gc2d.rotate(Math.toRadians(-90), pxy[0], pxy[1]);
                                    winc.gc2d.drawString(txt, (int) pxy[0], (int) pxy[1]);
                                }
                                winc.gc2d.setTransform(matrix);
                            }
                        }
                    }
                } else if (this.area != null) {
                    winc.gc2d.setColor(new java.awt.Color(000, 000, 255));
                    for (int i = 0; i < 3; ++i) {
                        Shape shape = new ShapeWriter().toShape(this.area.getGeometryN(i));
                        winc.gc2d.draw(shape);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: AreaSimple.paint() " + e);
        }
    }
}
