package frames.swing.element;

import frames.UGui;
import common.eProp;
import dataset.Field;
import dataset.Query;
import dataset.Table;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.GregorianCalendar;
import javax.swing.DefaultCellEditor;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableColumnModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import startup.App;
import common.listener.ListenerFrame;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.event.RowSorterEvent;

public class DefTableModel extends DefaultTableModel implements ListenerFrame {

    private JTable table = null;
    private DefaultTableModel model;
    private Query query = null;
    public Field[] columns = null;
    private Boolean[] editable = null;
    private TableRowSorter<DefTableModel> sorter = null;

    public DefTableModel(JTable table, Query query, Field... columns) {
        this.table = table;
        this.model = (DefaultTableModel) table.getModel();
        this.query = query;

        if (table.getRowHeight() < 30) {
            table.setRowHeight(Integer.valueOf(eProp.row_height.getProp()));
        }
        ((DefaultCellEditor) table.getDefaultEditor(Object.class)).getComponent().setFont(table.getFont());
        Field[] newArray = Arrays.copyOf(columns, columns.length + 1);
        newArray[newArray.length - 1] = query.fields().get(0).fields()[1];
        this.columns = newArray; //последний столбец всегда = ID

        editable = new Boolean[model.getColumnCount()];
        for (int index = 0; index < model.getColumnCount(); index++) {
            editable[index] = model.isCellEditable(0, index);
        }
        ArrayList<Boolean> resizableList = new ArrayList<Boolean>();
        ArrayList<Integer> prefWidthList = new ArrayList<Integer>();
        ArrayList<Integer> maxWidthList = new ArrayList<Integer>();
        ArrayList<Integer> minWidthList = new ArrayList<Integer>();
        DefaultTableColumnModel columnModel = (DefaultTableColumnModel) table.getColumnModel();

        for (int index = 0; index < columnModel.getColumnCount(); index++) {
            resizableList.add(columnModel.getColumn(index).getResizable());
            prefWidthList.add(columnModel.getColumn(index).getPreferredWidth());
            maxWidthList.add(columnModel.getColumn(index).getMaxWidth());
            minWidthList.add(columnModel.getColumn(index).getMinWidth());
        }
        table.setModel(this);
        sorter = new TableRowSorter<DefTableModel>((DefTableModel) table.getModel());
        table.setRowSorter(sorter);
        table.getRowSorter().addRowSorterListener(e -> {
            // Ждем именно завершения сортировки
            if (e.getType() == RowSorterEvent.Type.SORTED) {

                // Оборачиваем в invokeLater, чтобы Swing успел перерисовать 
                // и обновить размеры/координаты ячеек после изменения порядка строк
                SwingUtilities.invokeLater(() -> {
                    int selectedRow = table.getSelectedRow(); // Например, прокручиваем к выделенной строке

                    if (selectedRow != -1) {
                        // Получаем прямоугольник ячейки (0 — первая колонка)
                        Rectangle cellRect = table.getCellRect(selectedRow, 0, true);
                        table.scrollRectToVisible(cellRect);
                    }
                });
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setFont(UGui.getFont(0, 0));

        for (int index = 0; index < columnModel.getColumnCount(); index++) {
            columnModel.getColumn(index).setResizable(resizableList.get(index));
            columnModel.getColumn(index).setPreferredWidth(prefWidthList.get(index));
            columnModel.getColumn(index).setMinWidth(minWidthList.get(index));
            columnModel.getColumn(index).setMaxWidth(maxWidthList.get(index));
        }

        for (int index = 0; index < columnModel.getColumnCount(); index++) {
            if (eProp.typuse.equals("99") == false && "ID".equals(table.getColumnName(index))
                    || "id".equals(table.getColumnName(index))) { //id - Artikles фильтр
                TableColumn col = columnModel.getColumn(index);
                col.setMinWidth(0);
                col.setMaxWidth(0);
            }
        }
        ((DefaultCellEditor) table.getDefaultEditor(Boolean.class)).setClickCountToStart(2);
    }

    public Query getQuery() {
        return query;
    }

    public Query getQuery(Field field) {
        return query.table(field);
    }

    public TableRowSorter<DefTableModel> getSorter() {
        return sorter;
    }

    @Override
    public int getColumnCount() {
        return model.getColumnCount();
    }

    @Override
    public String getColumnName(int columnIndex) {
        return model.getColumnName(columnIndex);
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return model.getColumnClass(columnIndex);
    }

    @Override
    public int getRowCount() {
        return (columns != null) ? query.size() : 0;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return editable[columnIndex];
    }

    public void setCellEditable(boolean edit, Field... field) {
        List list = List.of(field);
        for (int i = 0; i < columns.length; i++) {
            if (list.contains(columns[i])) {
                editable[i] = edit;
            }
        }
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {

        if (columns != null) {
            Table query2 = query.table(columns[columnIndex]);
            Object val = query2.get(rowIndex, columns[columnIndex]);
            Object ret = getValueAt(columnIndex, rowIndex, val); //virtual function
            if (getColumnClass(columnIndex) == Boolean.class) {
                return (ret == null || ret.equals(0) || ret.equals(false)) ? false : true;
            }
            return ret;
        }
        return null;
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        if (table.getColumnModel().getColumn(columnIndex).getCellEditor() instanceof DefCellEditorBtn) {
            if (((DefCellEditorBtn) table.getColumnModel().getColumn(columnIndex)
                    .getCellEditor()).getTextField().isEditable() == false) {
                return; //если DefCellEditor и редактирокание запрещено, всё остальное стандартно
            }
            setValueAt(aValue, rowIndex, columns[columnIndex]);
        } else {
            setValueAt(aValue, rowIndex, columns[columnIndex]);
        }
    }

    //Записать значение элемента от row и field, тут делаются проверки на ввод данных расширенного типа.
    public void setValueAt(Object value, int row, Field field) {
        try {
            if (field.meta().edit() == true) {
                if (value != null && String.valueOf(value).isEmpty() == false) {
                    if (field.meta().type().equals(Field.TYPE.DATE)) {
                        Date d = UGui.convert1Date(value.toString());
                        if (d != null) {
                            GregorianCalendar d1 = new GregorianCalendar(1917, 01, 01);
                            GregorianCalendar d2 = new GregorianCalendar(2040, 01, 01);
                            if (d.after(d2.getTime()) || d.before(d1.getTime())) {
                                return;
                            }
                        }
                        value = d;
                    } else if (field.meta().type().equals(Field.TYPE.INT)) {
                        value = Integer.valueOf(String.valueOf(value));
                    } else if (field.meta().type().equals(Field.TYPE.DBL)) {
                        String str = String.valueOf(value).replace(',', '.');
                        value = Double.valueOf(str);
                    } else if (field.meta().type().equals(Field.TYPE.FLT)) {
                        String str = String.valueOf(value).replace(',', '.');
                        value = Double.valueOf(str);
                    } else if (field.meta().type().equals(Field.TYPE.BOOL)) {
                        value = (Boolean.valueOf(String.valueOf(value))) ? 1 : 0;
                    }
                }
                query.table(field).set(value, row, field);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(App.active, "Неверный формат ввода данных", "Предупреждение", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void eventMouseClick() {
        if (eProp.typuse.equals("99") == true) {
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseClicked(java.awt.event.MouseEvent evt) {
                    if (evt.getButton() == MouseEvent.BUTTON3) {

                        int index = UGui.getIndexRec(table);
                        //System.err.println(query.fields().get(0).tname());
                        for (Field f : query.fields()) {

                            if ("ID".equals(f.name().toUpperCase())) {
                                System.err.println("ID = " + query.get(index, f));

                            } else if (f.name().length() > 4 && "_ID".equals(f.name()
                                    .substring(f.name().length() - 3, f.name().length()).toUpperCase())) {
                                System.err.println(f.name() + " = " + query.get(index, f));
                            }
                        }
                    }
                }
            });
        }
    }
}
