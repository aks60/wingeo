package frames;

import builder.Wincalc;
import builder.model.AreaSimple;
import builder.model.Com5t;
import builder.model.ElemFrame;
import builder.model.ElemSimple;
import builder.script.GsonElem;
import common.UCom;
import metadb.enums.Layout;
import metadb.enums.Type;
import metadb.enums.TypeArt;
import frames.swing.component.DefMutableTreeNode;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

public class UTree {

    private static Wincalc winc = null;
    private static DefMutableTreeNode root = null;
    private static DefMutableTreeNode frm = null;

    //Загрузка tree модели
    public static DefMutableTreeNode loadModTree(Wincalc winc) {
        try {
            root = new DefMutableTreeNode(new Com5t());
            //Рама
            frm = root.add(new DefMutableTreeNode(winc.root));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.LEF)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.BOT)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.RIG)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.TOP)));
            loadModTree(winc.root.childs);

        } catch (Exception e) {
            System.err.println("Error: UTree.loadWinTree() " + e);
        }
        return root;
    }

    //Функция рекурсии модели
    public static void loadModTree(ArrayList<Com5t> childs) {
        try {
            for (Com5t com : childs) {
                //Если это не створка
                if (com.type != Type.STVORKA) {
                    //Если это элемент
                    if (com instanceof ElemSimple) {
                        frm.add(new DefMutableTreeNode(com));
                        //Если это ареа                   
                    } else {
                        loadModTree(((AreaSimple) com).childs);
                    }
                } else {
                    loadModStvorka(com); //створка
                }
            }
        } catch (Exception e) {
            System.err.println("Error: UTree.loadWinTree(2) " + e);
        }
    }

    //Створка модели
    public static void loadModStvorka(Com5t com) {
        try {
            DefMutableTreeNode nodeStv = root.add(new DefMutableTreeNode(com)); //створка всегда на верху, нет створки в створке
            AreaSimple stv = (AreaSimple) com;

            //Цыкл по стор. створки
            for (int i = 0; i < stv.frames.size(); i++) {
                ElemFrame frame = (ElemFrame) stv.frames.get(i);
                nodeStv.add(new DefMutableTreeNode(frame));
            }

            //Цикл по детям створки
            for (Com5t com2 : ((AreaSimple) com).childs) {
                //Если это элемент
                if (com2 instanceof ElemSimple) {
                    nodeStv.add(new DefMutableTreeNode(com2));
                    //Это ареа
                } else {
                    for (Com5t com3 : ((AreaSimple) com2).childs) {
                        if (com3 instanceof ElemSimple) {
                            nodeStv.add(new DefMutableTreeNode(com3));
                        } else {
                            for (Com5t com4 : ((AreaSimple) com3).childs) {
                                if (com4 instanceof ElemSimple) {
                                    nodeStv.add(new DefMutableTreeNode(com4));
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: UTree.loadStvorka() " + e);
        }
    }

    //Загрузка tree конструкции
    public static DefMutableTreeNode loadWinTree(Wincalc winc) {
        try {
            root = new DefMutableTreeNode(new Com5t());
            root.add(new DefMutableTreeNode(new Com5t(Type.PARAM)));
            //Рама
            frm = root.add(new DefMutableTreeNode(winc.root));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.LEF)));
            frm.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.BOT)));
            frm.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.RIG)));
            frm.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
            frm.add(new DefMutableTreeNode(UCom.layout(winc.root.frames, Layout.TOP)));
            frm.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
            loadWinTree(winc.root.childs);

        } catch (Exception e) {
            System.err.println("Error: UTree.loadWinTree() " + e);
        }
        return root;
    }

    //Функция рекурсии
    public static void loadWinTree(ArrayList<Com5t> childs) {
        try {
            for (Com5t com : childs) {
                //Если это не створка
                if (com.type != Type.STVORKA) {
                    //Если это элемент
                    if (com instanceof ElemSimple) {
                        frm.add(new DefMutableTreeNode(com));
                        if (com.type != Type.GLASS) {
                            frm.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING) {
                            }));
                        }
                        //Если это ареа                   
                    } else {
                        loadWinTree(((AreaSimple) com).childs);
                    }
                } else {
                    loadWinStvorka(com); //створка
                }
            }
        } catch (Exception e) {
            System.err.println("Error: UTree.loadWinTree(2) " + e);
        }
    }

    //Створка
    public static void loadWinStvorka(Com5t com) {
        try {
            DefMutableTreeNode nodeStv = root.add(new DefMutableTreeNode(com)); //створка всегда на верху, нет створки в створке
            AreaSimple stv = (AreaSimple) com;

            //Цыкл по стор. створки
            for (int i = 0; i < stv.frames.size(); i++) {
                ElemFrame frame = (ElemFrame) stv.frames.get(i);
                nodeStv.add(new DefMutableTreeNode(frame));
                nodeStv.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
            }

            //Цикл по детям створки
            for (Com5t com2 : ((AreaSimple) com).childs) {
                //Если это элемент
                if (com2 instanceof ElemSimple) {
                    nodeStv.add(new DefMutableTreeNode(com2));
                    if (com2.type != Type.GLASS && com2.type != Type.MOSQUIT) { //В стекле нет соединений
                        nodeStv.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
                    }
                    //Это ареа
                } else {
                    for (Com5t com3 : ((AreaSimple) com2).childs) {
                        if (com3 instanceof ElemSimple) {
                            nodeStv.add(new DefMutableTreeNode(com3));
                            if (com3.type != Type.GLASS && com3.type != Type.MOSQUIT) {
                                nodeStv.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
                            }
                        } else {
                            for (Com5t com4 : ((AreaSimple) com3).childs) {
                                if (com4 instanceof ElemSimple) {
                                    nodeStv.add(new DefMutableTreeNode(com4));
                                    if (com4.type != Type.GLASS && com4.type != Type.MOSQUIT) {
                                        nodeStv.getLastChild().add(new DefMutableTreeNode(new Com5t(Type.JOINING)));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error: UTree.loadStvorka() " + e);
        }
    }

    //Меню tree
    public static void changeModPpmTree(JPopupMenu ppm, Com5t com5t) {
        try {
            // 0-addStvorka 1-removeStvorka 2-addImpost 3-removeImpost 4-addMosquit 5-removeMosquit 6-elemnts
            List<Boolean> viewList = new ArrayList<Boolean>();
            List<Integer> elemList = List.of(0, 1, 2, 3);

            //КОРОБКА
            if (List.of(Type.RECTANGL, Type.TRIANGL, Type.TRAPEZE, Type.ARCH, Type.DOOR).contains(com5t.type)) {
                viewList.addAll(List.of(false, false, false, false));

                //СТВОРКА
            } else if (Type.STVORKA == com5t.type) {
                if (Type.DOOR == com5t.winc.gson.type) {
                    viewList.addAll(List.of(false, true, true, false));
                } else {
                    viewList.addAll(List.of(false, true, false, false));
                }

                //ЗАПОЛНЕНИЕ
            } else if (Type.GLASS == com5t.type) {
                if (Type.STVORKA == com5t.owner.type) {
                    if (Type.DOOR == com5t.winc.gson.type) {
                        viewList.addAll(List.of(false, false, true, false));
                    } else {
                        viewList.addAll(List.of(false, false, false, false));
                    }
                } else {
                    viewList.addAll(List.of(true, false, true, false));
                }

                //ПРОФИЛЬ
            } else if (metadb.enums.Type.BOX_SIDE == com5t.type || metadb.enums.Type.STV_SIDE == com5t.type) {
                viewList.addAll(List.of(false, false, false, false));

                //ИМПОСТ
            } else if (metadb.enums.Type.IMPOST == com5t.type) {
                viewList.addAll(List.of(false, false, false, true));

                //МОСКИТКА
            } else if (metadb.enums.Type.MOSQUIT == com5t.type) {
                viewList.addAll(List.of(false, false, false, false));

            } else {
                viewList.addAll(List.of(false, false, false, false));
            }

            elemList.forEach(i -> ppm.getComponent(i).setVisible(viewList.get(i)));

        } catch (Exception e) {
            System.err.println("Error: UGui.changePpmTree() " + e);
        }
    }

    //Меню tree
    public static void changePpmTree(JPopupMenu ppm, Com5t com5t) {
        try {
            // 0-addStvorka 1-removeStvorka 2-addImpost 3-removeImpost 4-addMosquit 5-removeMosquit 6-elemnts
            List<Boolean> viewList = new ArrayList<Boolean>();
            List<Integer> elemList = List.of(0, 1, 2, 3, 4, 5, 6);

            //КОРОБКА
            if (List.of(Type.RECTANGL, Type.TRIANGL, Type.TRAPEZE, Type.ARCH, Type.DOOR).contains(com5t.type)) {
                viewList.addAll(List.of(false, false, false, false, true, false, false));

                //СТВОРКА
            } else if (Type.STVORKA == com5t.type) {
                if (Type.DOOR == com5t.winc.gson.type) {
                    viewList.addAll(List.of(false, true, true, false, true, false, false));
                } else {
                    viewList.addAll(List.of(false, true, false, false, true, false, false));
                }

                //ЗАПОЛНЕНИЕ
            } else if (Type.GLASS == com5t.type) {
                if (Type.STVORKA == com5t.owner.type) {
                    if (Type.DOOR == com5t.winc.gson.type) {
                        viewList.addAll(List.of(false, false, true, false, true, false, false));
                    } else {
                        viewList.addAll(List.of(false, false, false, false, true, false, false));
                    }
                } else {
                    viewList.addAll(List.of(true, false, true, false, true, false, false));
                }

                //ПРОФИЛЬ
            } else if (metadb.enums.Type.BOX_SIDE == com5t.type || metadb.enums.Type.STV_SIDE == com5t.type) {
                viewList.addAll(List.of(false, false, false, false, false, false, true));

                //ИМПОСТ
            } else if (metadb.enums.Type.IMPOST == com5t.type || metadb.enums.Type.SHTULP== com5t.type) {
                viewList.addAll(List.of(false, false, false, true, false, false, true));

                //МОСКИТКА
            } else if (metadb.enums.Type.MOSQUIT == com5t.type) {
                viewList.addAll(List.of(false, false, false, false, false, true, false));

            } else {
                viewList.addAll(List.of(false, false, false, false, false, false, false));
            }

            elemList.forEach(i -> ppm.getComponent(i).setVisible(viewList.get(i)));

        } catch (Exception e) {
            System.err.println("Error: UGui.changePpmTree() " + e);
        }
    }

    //Загрузка tree артикулов
    public static void loadArtTree(DefaultMutableTreeNode root) {
        DefaultMutableTreeNode node = null;

        for (TypeArt it : TypeArt.values()) {
            if (it.id1 == 1 && it.id2 == 0) {
                node = new DefaultMutableTreeNode(TypeArt.X100); //"Профили"

            } else if (it.id1 == 2 && it.id2 == 0) {
                root.add(node);
                node = new DefaultMutableTreeNode(TypeArt.X200); //"Аксессуары"

            } else if (it.id1 == 3 && it.id2 == 0) {
                root.add(node);
                node = new DefaultMutableTreeNode(TypeArt.X300); //"Погонаж"

            } else if (it.id1 == 4 && it.id2 == 0) {
                root.add(node);
                node = new DefaultMutableTreeNode(TypeArt.X400); //"Инструмент"

            } else if (it.id1 == 5 && it.id2 == 0) {
                root.add(node);
                node = new DefaultMutableTreeNode(TypeArt.X500); //"Заполнения"

//            } else if (it.id1 == 6 && it.id2 == 0) {
//                root.add(node);
//                node = new DefaultMutableTreeNode(TypeArt.X600); //"Наборы"                
            } else if (it.id2 > 0) {   //остальное       
                root.add(node);
                node.add(new javax.swing.tree.DefaultMutableTreeNode(it));
            }
        }
        root.add(node);
    }

    //Поиск в дереве GsonElem по ID
    public static GsonElem findTreeID(GsonElem gs, double ID) {
        for (GsonElem gson : gs.childs) {
            System.out.println("gson.id = " + gson.id);
            if (ID == gson.id) {
                return gson;
            } else {
                findTreeID(gson, ID);
            }
        }
        return null;
    }

    public static void selectionPathWin(double id, JTree tree) {
        if (id != -1) {
            DefaultMutableTreeNode curNode = (DefaultMutableTreeNode) tree.getModel().getRoot();
            //curNode.getNextNode();
            do {
                if (id == ((DefMutableTreeNode) curNode).com5t().id) {
                    TreePath path = new TreePath(curNode.getPath());
                    tree.setSelectionPath(path);
                    tree.scrollPathToVisible(path);
                    return;
                }
                curNode = curNode.getNextNode();
            } while (curNode != null);
        }
    }

    public static void expandTree(JTree tree, TreePath path, boolean expand) {
        TreeNode node = (TreeNode) path.getLastPathComponent();

        if (node.getChildCount() >= 0) {
            Enumeration enumeration = node.children();
            while (enumeration.hasMoreElements()) {
                TreeNode n = (TreeNode) enumeration.nextElement();
                TreePath p = path.pathByAddingChild(n);

                expandTree(tree, p, expand);
            }
        }

        if (expand) {
            tree.expandPath(path);
        } else {
            tree.collapsePath(path);
        }
    }
}
