package models;

import javafx.scene.input.DataFormat;


public class DataFormats 
{
    public DataFormat panelData;
    public DataFormat tabData;

    public DataFormats()
    {
        panelData = new DataFormat("application/panel");
        tabData = new DataFormat("application/tab");
    }
}
