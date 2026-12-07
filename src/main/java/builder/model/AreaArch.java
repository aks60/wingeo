package builder.model;

import builder.Wincalc;
import static builder.model.Com5t.aff;
import static builder.model.Com5t.gf;
import builder.script.GsonElem;
import dataset.Record;
import metadb.domain.eArtikl;
import metadb.enums.TypeJoin;
import java.util.ArrayList;
import java.util.List;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineSegment;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Polygon;

public class AreaArch extends AreaSimple {

    public AreaArch(Wincalc winc, GsonElem gson) {
        super(winc, gson, null);
        this.owner = this;
    }

    //Полигон рамы. Функ. выпоняется после создания рам конструкции
    @Override
    public void setLocation() {
        Record artiklRec = (this.frames.get(0).artiklRecAn == null) ? eArtikl.virtualRec() : this.frames.get(0).artiklRecAn;
        ArrayList<Coordinate> listShell = new ArrayList<Coordinate>();
        Geometry arcA = null, arcB = null;
        try {
            //Вершины арки
            for (ElemSimple frame : this.frames) {
                if (frame.h() != null) {
                    double dh = artiklRec.getDbl(eArtikl.height);
                    LineSegment segm = UGeo.normalizeSegm(new LineSegment(frame.x1(), frame.y1(), frame.x2(), frame.y2()));
                    double ANG = Math.toDegrees(segm.angle());

                    if (ANG == 0) {
                        arcB = UGeo.newLineArch(segm.p0.x, segm.p1.x, segm.p0.y, frame.h(), frame.id);  //созд. арки на горизонтали 
                    } else {
                        //Поворот на горизонталь
                        aff.setToRotation(Math.toRadians(-ANG), segm.p0.x, segm.p0.y);
                        LineString lineStr = (LineString) aff.transform(segm.toGeometry(gf)); //трансформация линии в горизонт
                        segm = new LineSegment(lineStr.getCoordinateN(0), lineStr.getCoordinateN(1));
                        arcA = UGeo.newLineArch(segm.p0.x, segm.p1.x, segm.p0.y, frame.h(), frame.id);  //созд. арки на горизонтали   

                        //Обратный поворот
                        aff.setToRotation(Math.toRadians(ANG), segm.p0.x, segm.p0.y);
                        arcB = aff.transform(arcA);
                    }
                    List.of(arcB.getCoordinates()).forEach(c -> c.setZ(frame.id));
                    listShell.addAll(List.of(arcB.getCoordinates()));

                } else {
                    listShell.add(new Coordinate(frame.x1(), frame.y1(), frame.id));
                }
            }
            listShell.add(listShell.get(0));

            //Аrea рамы 
            Polygon geoShell = gf.createPolygon(listShell.toArray(new Coordinate[0]));
            Polygon geoInner = UGeo.bufferGeometry(geoShell, winc.listElem, 0, 0);
            Polygon geoFalz = UGeo.bufferGeometry(geoShell, winc.listElem, 0, 1);
            this.area = gf.createMultiPolygon(new Polygon[]{geoShell, geoInner, geoFalz});

            //Test.init(this.area.getGeometryN(0));
        } catch (Exception e) {
            System.err.println("Error: AreaArch.setLocation" + toString() + e);
        }
    }


    @Override
    public void paint() {
        super.paint();
    }

    // <editor-fold defaultstate="collapsed" desc="GET-SET">
    // </editor-fold>      
}
