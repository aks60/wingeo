package builder.model;

import builder.Wincalc;
import static builder.model.Com5t.gf;
import builder.script.GsonElem;
import metadb.enums.TypeJoin;
import java.util.ArrayList;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Polygon;

public class AreaTrapeze extends AreaSimple {

    public AreaTrapeze(Wincalc winc, GsonElem gson) {
        super(winc, gson, null);
    }

    //Полигон рамы. Функ. выпоняется после создания рам конструкции
    @Override
    public void setLocation() {
        try {
            //Вершины рамы
            ArrayList<Coordinate> coo = new ArrayList<Coordinate>();
            this.frames.forEach(line -> coo.add(new Coordinate(line.x1(), line.y1(), line.id)));
            coo.add(new Coordinate(this.frames.get(0).x1(), this.frames.get(0).y1(), this.frames.get(0).id));

            //Аrea рамы
            Polygon geoShell = gf.createPolygon(coo.toArray(new Coordinate[0]));
            Polygon geoInner = UGeo.bufferGeometry(geoShell, winc.listElem, 0, 0);
            Polygon geoFalz = UGeo.bufferGeometry(geoShell, winc.listElem, 0, 1);
            this.area = gf.createMultiPolygon(new Polygon[]{geoShell, geoInner, geoFalz});  

            //Test.init(this.area);
        } catch (Exception e) {
            System.err.println("Error: AreaRectangl.setLocation" + toString() + e);
        }
    }

    //Линии размерности
    @Override
    public void paint() {
        super.paint();
    }

    // <editor-fold defaultstate="collapsed" desc="GET-SET">
    // </editor-fold>      
}
