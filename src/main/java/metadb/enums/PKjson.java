package metadb.enums;

public class PKjson {

    public final static String ioknaParam = "ioknaParam"; //Параметры iokna
    public final static String artiklID = "artiklID"; //ID артикула
    public final static String sysprofID = "sysprofID"; //ID профиля
    public final static String sysfurnID = "sysfurnID"; //ID Фурнитуры
    public final static String elementID = "elementID"; //ID составов
    public final static String parentID = "parentID"; //ID родителя

    public final static String artiklHand = "artiklHand"; //Ручка на створке
    public final static String artiklLoop = "artiklLoop"; //Подвес на створке
    public final static String artiklLock = "artiklLock"; //Замок на створке
    public final static String artiklRasc = "artiklRasc"; //Раскладка
    
    public final static String colorHand = "colorHand"; //Цвет ручки створки 
    public final static String colorLoop = "colorLoop"; //Цвет подвеса
    public final static String colorLock = "colorLock"; //Цвет замка
    public final static String colorRasc = "colorRasc"; //Цвет раскладки

    public final static String colorID1 = "colorID1"; //Текстура
    public final static String colorID2 = "colorID2"; //Текстура
    public final static String colorID3 = "colorID3"; //Текстура   
    
    public final static String typeOpen = "typeOpen"; //Тип открывания    
    public final static String positionHand = "positionHand"; //Положение ручки на створке      
    public final static String heightHand = "heightHand"; //Высота ручки на створке 
    
    public final static String stvorkaBot = "stvorkaBot"; //Элемент    
    public final static String stvorkaRig = "stvorkaRig"; //Элемент    
    public final static String stvorkaTop = "stvorkaTop"; //Элемент    
    public final static String stvorkaLef = "stvorkaLef"; //Элемент 
    public final static String stvorkaSide[] = {PKjson.stvorkaLef, PKjson.stvorkaBot, PKjson.stvorkaRig, PKjson.stvorkaTop};

    public final static String elementList = "elementList"; //элементы составов
    public final static String joiningList = "joiningList"; //элементы сщудинения
    public final static String fillingList = "fillingList"; //элементы заполнения
    public final static String furnitureList = "furnitureList"; //элементы фурнитуры
    
    
    public final static String horRasc = "horRasc"; //количество проёмов раскладки
    public final static String verRasc = "verRasc"; //количество проёмов раскладки
}
