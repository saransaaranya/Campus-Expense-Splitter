package splitter.gui.widgets;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

public class TopFitLayout implements LayoutManager {

    @Override
    public void addLayoutComponent(String name, Component comp) {
    }

    @Override
    public void removeLayoutComponent(Component comp) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        if (parent.getComponentCount() == 0) {
            return new Dimension(0, 0);
        }
        return parent.getComponent(0).getPreferredSize();
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(0, 0);
    }

    @Override
    public void layoutContainer(Container parent) {
        if (parent.getComponentCount() == 0) {
            return;
        }
        Insets in = parent.getInsets();
        int width = parent.getWidth() - in.left - in.right;
        int available = parent.getHeight() - in.top - in.bottom;
        Component child = parent.getComponent(0);
        int height = Math.min(child.getPreferredSize().height, available);
        child.setBounds(in.left, in.top, width, height);
    }
}
