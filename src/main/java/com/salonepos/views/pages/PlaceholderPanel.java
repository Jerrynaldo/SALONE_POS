package com.salonepos.views.pages;
import com.salonepos.components.BasePanel;
import javax.swing.*;
import java.awt.*;
public final class PlaceholderPanel extends BasePanel {
    private final String title;
    public PlaceholderPanel(String title,String message){this.title=title;add(heading(title),BorderLayout.NORTH);JLabel l=new JLabel("<html><div style='width:420px'>"+message+"</div></html>");add(l,BorderLayout.CENTER);}
    public String pageTitle(){return title;}
}
