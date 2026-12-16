package builder.model;

import builder.Wincalc;
import builder.making.TJoining;
import builder.making.TRecord;
import builder.script.GsonElem;
import common.UCom;
import metadb.domain.eArtikl;
import metadb.domain.eSysprof;
import metadb.domain.eSyssize;
import metadb.enums.PKjson;
import metadb.enums.Type;
import metadb.enums.TypeArt;
import metadb.enums.TypeJoin;
import metadb.enums.UseSide;
import java.awt.Shape;
import java.util.List;
import org.locationtech.jts.awt.ShapeWriter;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineSegment;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.linearref.LinearLocation;
import org.locationtech.jts.linearref.LocationIndexedLine;
import startup.Test;

public class ElemCross extends ElemSimple {

    public ElemCross(Wincalc winc, GsonElem gson, AreaSimple owner) {
        super(winc, gson, owner);
        this.addListener();
    }

    @Override
    public void initArtikle() {

        colorID1 = (UPar.isFinite(gson.param, PKjson.colorID1)) ? gson.param.get(PKjson.colorID1).getAsInt() : owner.colorID1;
        colorID2 = (UPar.isFinite(gson.param, PKjson.colorID2)) ? gson.param.get(PKjson.colorID2).getAsInt() : owner.colorID2;
        colorID3 = (UPar.isFinite(gson.param, PKjson.colorID3)) ? gson.param.get(PKjson.colorID3).getAsInt() : owner.colorID3;

        if (UPar.isFinite(gson.param, PKjson.sysprofID)) { //профили через параметр
            sysprofRec = eSysprof.find3(gson.param.get(PKjson.sysprofID).getAsInt());
        } else {
            sysprofRec = eSysprof.find4(winc.nuni, type.id2, UseSide.ANY);
        }
        artiklRec = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), false);
        artiklRecAn = eArtikl.find(sysprofRec.getInt(eSysprof.artikl_id), true);

        //Сделано для коррекции ширины импостов
        if (artiklRecAn.getDbl(eArtikl.id) == -3) {
            artiklRec.setNo(eArtikl.height, artiklRec.getDbl(eArtikl.height) + 16);
            artiklRecAn.setNo(eArtikl.height, artiklRec.getDbl(eArtikl.height) + 16);
        }

        //Если импост виртуальный
        if (artiklRec.getInt(1) == -3) {
            artiklRec.setNo(eArtikl.size_centr, 40);
            artiklRecAn.setNo(eArtikl.size_centr, 40);
        }
    }

    @Override
    public void setLocation() {
        try {
            Geometry geoShell = owner.area.getGeometryN(0);
            Geometry geoFalz = owner.area.getGeometryN(2);

            //Пилим полигон импостом или штульпом
            LineSegment segmImp = new LineSegment(new Coordinate(this.x1(), this.y1(), this.id), new Coordinate(this.x2(), this.y2(), this.id));
            List<Geometry> geoSplit = UGeo.splitPolygon((Polygon) geoShell.copy(), segmImp);

            owner.childs.get(0).area = (Polygon) geoSplit.get(0);
            owner.childs.get(2).area = (Polygon) geoSplit.get(2);

            //Если изменились координаты
            LineString lineImp = (LineString) geoSplit.get(1);
            if (segmImp.toGeometry(gf).equals(lineImp) == false) {
                this.x1(lineImp.getCoordinateN(0).x);
                this.y1(lineImp.getCoordinateN(0).y);
                this.x2(lineImp.getCoordinateN(1).x);
                this.y2(lineImp.getCoordinateN(1).y);
            }

            //Левый и правый сегмент вдоль импоста
            double delta = this.artiklRec.getDbl(eArtikl.height) - this.artiklRec.getDbl(eArtikl.size_centr); //ширина
            LineSegment offsetSegment[] = {segmImp.offset(+delta), segmImp.offset(-delta)};

            //Точки пересечения канвы сегментами импоста
            Polygon areaCanvas = UGeo.newPolygon(0, 0, 0, 10000, 10000, 10000, 10000, 0);
            Coordinate C1[] = UGeo.crossGeoOfLine(areaCanvas, offsetSegment[0]);
            Coordinate C2[] = UGeo.crossGeoOfLine(areaCanvas, offsetSegment[1]);

            Polygon areaEnvelope = UGeo.newPolygon(C2[0].x, C2[0].y, C1[0].x, C1[0].y, C1[1].x, C1[1].y, C2[1].x, C2[1].y);
            this.area = (Polygon) areaEnvelope.intersection(geoFalz); //полигон элемента конструкции 

            //Test.init(geoShell, Com5t.gf.createLineString(coo));
        } catch (Exception e) {
            System.err.println("Error: ElemCross.setLocation " + e);
        }
    }
    @Override
    public void setJoining() {
        try {
            Geometry geoShell = owner.area.getGeometryN(0);
            Geometry geoFalz = owner.area.getGeometryN(2);

            //Пилим полигон импостом или штульпом
            LineSegment segmImp = new LineSegment(new Coordinate(this.x1(), this.y1(), this.id), new Coordinate(this.x2(), this.y2(), this.id));
            List<Geometry> geoSplit = UGeo.splitPolygon((Polygon) geoShell.copy(), segmImp);

            owner.childs.get(0).area = (Polygon) geoSplit.get(0);
            owner.childs.get(2).area = (Polygon) geoSplit.get(2);

            //Если изменились координаты
            LineString lineImp = (LineString) geoSplit.get(1);
            if (segmImp.toGeometry(gf).equals(lineImp) == false) {
                this.x1(lineImp.getCoordinateN(0).x);
                this.y1(lineImp.getCoordinateN(0).y);
                this.x2(lineImp.getCoordinateN(1).x);
                this.y2(lineImp.getCoordinateN(1).y);
            }

            //Левый и правый сегмент вдоль импоста
            double delta = this.artiklRec.getDbl(eArtikl.height) - this.artiklRec.getDbl(eArtikl.size_centr); //ширина
            LineSegment offsetSegment[] = {segmImp.offset(+delta), segmImp.offset(-delta)};

            //Точки пересечения канвы сегментами импоста
            Polygon areaCanvas = UGeo.newPolygon(0, 0, 0, 10000, 10000, 10000, 10000, 0);
            Coordinate C1[] = UGeo.crossGeoOfLine(areaCanvas, offsetSegment[0]);
            Coordinate C2[] = UGeo.crossGeoOfLine(areaCanvas, offsetSegment[1]);

            ElemJoining elemJoin1 = TJoining.findJoin(winc.listJoin, lineImp.getCoordinateN(0).x, lineImp.getCoordinateN(0).y);
            ElemJoining elemJoin2 = TJoining.findJoin(winc.listJoin, lineImp.getCoordinateN(1).x, lineImp.getCoordinateN(1).y);

            if (this.type == Type.IMPOST) {
                if (elemJoin1.type() == TypeJoin.TIMP && elemJoin2.type() == TypeJoin.TIMP) {//Т-образное
                    Polygon areaEnvelope = UGeo.newPolygon(C1[1], C1[0], C2[0], C2[1], C1[1]);
                    this.area = (Polygon) areaEnvelope.intersection(geoFalz); //полигон элемента конструкции

                } else {  //Т-на конус 
                    Polygon areaEnvelope = UGeo.newPolygon(C1[1], C1[0], C2[0], C2[1], C1[1]);
                    Polygon envPolygon = (Polygon) areaEnvelope.intersection(geoFalz); //полигон элемента конструкции 
                    envPolygon.normalize();
                    Coordinate[] c = envPolygon.getCoordinates();
                    if (envPolygon.getEnvelopeInternal().getWidth() < envPolygon.getEnvelopeInternal().getHeight()) {
                        Coordinate c0 = new LineSegment(c[0], c[1]).pointAlong(0.96);
                        Coordinate c1 = new LineSegment(c[2], c[3]).pointAlong(0.04);
                        Coordinate c2 = new LineSegment(c[0], c[1]).pointAlong(0.04);
                        Coordinate c3 = new LineSegment(c[2], c[3]).pointAlong(0.96);
                        Coordinate p1 = lineImp.getPointN(0).getCoordinate();
                        Coordinate p2 = lineImp.getPointN(1).getCoordinate();
                        this.area = UGeo.newPolygon(c2, c0, p1, c1, c3, p2, c2);
                    } else {
                        Coordinate c0 = new LineSegment(c[1], c[2]).pointAlong(0.96);
                        Coordinate c1 = new LineSegment(c[3], c[0]).pointAlong(0.04);
                        Coordinate c2 = new LineSegment(c[1], c[2]).pointAlong(0.04);
                        Coordinate c3 = new LineSegment(c[3], c[0]).pointAlong(0.96);
                        Coordinate p1 = lineImp.getPointN(0).getCoordinate();
                        Coordinate p2 = lineImp.getPointN(1).getCoordinate();
                        this.area = UGeo.newPolygon(c0, p2, c1, c3, p1, c2, c0);
                    }
                    //new Test().mpol(this.area);
                }
            } else {
                Polygon areaEnvelope = UGeo.newPolygon(C2[0].x, C2[0].y, C1[0].x, C1[0].y, C1[1].x, C1[1].y, C2[1].x, C2[1].y);
                this.area = (Polygon) areaEnvelope.intersection(geoFalz); //полигон элемента конструкции 
            }
            //Test.init(geoShell, Com5t.gf.createLineString(coo));
        } catch (Exception e) {
            System.err.println("Error: ElemCross.setLocation " + e);
        }
    }
    
    //Главная спецификация 
    @Override
    public void setSpecific() {
        try {
            spcRec.place = "ВСТ." + layout().name.substring(0, 1).toLowerCase();
            spcRec.artiklRec(artiklRec);
            spcRec.color(colorID1, colorID2, colorID3);
            spcRec.setAnglCut(90, 90);
            spcRec.anglHoriz = UGeo.anglHor(x1(), y1(), x2(), y2());
            spcRec.height = artiklRec.getDbl(eArtikl.height);

            Coordinate cooImp[] = this.area.getGeometryN(0).getCoordinates();
            spcRec.anglCut0 = UGeo.anglCut(cooImp[cooImp.length - 2], cooImp[0], cooImp[1]);
            spcRec.anglCut1 = UGeo.anglCut(cooImp[0], cooImp[1], cooImp[2]);

            if (type == Type.IMPOST) {
                LineSegment ls = new LineSegment();

                //Длина импоста - самый длинный сегмент
                for (int i = 1; i < cooImp.length; i++) {
                    ls.setCoordinates(cooImp[i - 1], cooImp[i]);
                    spcRec.width = (spcRec.width < ls.getLength()) ? ls.getLength() : spcRec.width;
                }
                double zax = winc.syssizRec.getDbl(eSyssize.zax, 0);
                spcRec.width = spcRec.width + 2 * zax;

            } else if (type == Type.SHTULP || type == Type.STOIKA) {
                //Geometry geoShell = owner.area.getGeometryN(0);
                //Coordinate coo[] = this.area.getGeometryN(0).getCoordinates();

                spcRec.width = length();
            }

            //Test.init(this.area);
        } catch (Exception e) {
            System.err.println("Error: ElemCross.setSpecific() " + e);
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
            }
            if (List.of(1, 3, 5).contains(spcAdd.artiklRec.getInt(eArtikl.level1)) && spcRec.id != spcAdd.id) {
                spcAdd.width += spcRec.width;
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
            System.err.println("Error: ElemCross.addSpecific() " + e);
        }
    }

    //Линии размерности
    @Override
    public void paint() {
        try {
            if (this.area != null && winc.sceleton == false) {
                winc.gc2d.setColor(this.color());
                Shape shape = new ShapeWriter().toShape(this.area.getGeometryN(0));
                //UGeo.PRINT(this.area.getGeometryN(0));
                winc.gc2d.fill(shape);
                winc.gc2d.setColor(new java.awt.Color(000, 000, 000));
                winc.gc2d.draw(shape);

            } else if (this.area != null) {
                winc.gc2d.setColor(new java.awt.Color(000, 000, 255));
                Shape shape = new ShapeWriter().toShape(this.area.getGeometryN(0));
                winc.gc2d.draw(shape);
            }
        } catch (Exception e) {
            System.err.println("Error: AreaCross.paint() " + e);
        }
    }

    // <editor-fold defaultstate="collapsed" desc="GET-SET">
    public static Polygon addVertexOnNearestSegment(Polygon polygon, Coordinate newPoint) {
        GeometryFactory gf = polygon.getFactory();
        LineString exterior = polygon.getExteriorRing();

        // Находим ближайшую точку на внешнем кольце и сегмент
        LocationIndexedLine indexedLine = new LocationIndexedLine(exterior);
        LinearLocation loc = indexedLine.indexOf(newPoint);
        int insertIndex = loc.getSegmentIndex() + 1;

        Coordinate[] oldCoords = exterior.getCoordinates();
        Coordinate[] newCoords = new Coordinate[oldCoords.length + 1];

        // Копируем точки до места вставки
        System.arraycopy(oldCoords, 0, newCoords, 0, insertIndex);
        // Вставляем новую вершину
        newCoords[insertIndex] = new Coordinate(newPoint);
        // Копируем оставшиеся точки (включая замыкающую)
        System.arraycopy(oldCoords, insertIndex, newCoords, insertIndex + 1, oldCoords.length - insertIndex);

        // Гарантируем замыкание кольца
        newCoords[newCoords.length - 1] = new Coordinate(newCoords[0]);

        LinearRing newShell = gf.createLinearRing(newCoords);

        // Сохраняем дыры (holes), если они были
        LinearRing[] holes = new LinearRing[polygon.getNumInteriorRing()];
        for (int i = 0; i < polygon.getNumInteriorRing(); i++) {
            holes[i] = polygon.getInteriorRingN(i);
        }

        return gf.createPolygon(newShell, holes);
    }
    // </editor-fold>       
}
