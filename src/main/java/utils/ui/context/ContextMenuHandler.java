package utils.ui.context;


import javafx.scene.control.ContextMenu;


public final class ContextMenuHandler 
{
    private ContextMenu menu;
    private IContextMenuConfig config;

    public ContextMenuHandler(IContextMenuConfig config)
    {
        menu = ContextMenuHelper.loadContextMenuLayout(config.getLayoutFilename());
        this.config = config;
    }

    public ContextMenu getMenu() 
    { 
        ContextMenuHelper.configureContextMenu(menu, config);
        return menu; 
    }
}
