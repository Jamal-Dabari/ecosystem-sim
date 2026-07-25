package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.simsilica.lemur.*;
import com.simsilica.lemur.style.BaseStyles;
import com.simsilica.lemur.style.ElementId;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.utils.PlaceHolderText;


public abstract class InputMenu extends BaseAppState {
    private static boolean lemurInit = false;
    protected Container menu;
    private final String title;
    private WarningBanner banner;

    public InputMenu(String title){
        this.title = title;
    }


    @Override
    protected void initialize(Application app) {
        ensureLemurInit(app);
        menu = new Container();
        menu.setInsets(new Insets3f(10, 10, 10, 10));
        menu.addChild(new Label(title, new ElementId("title")));
        defaultPosition(app);
        buildContent(menu, app);
    }

    @Override
    protected void cleanup(Application app) {

    }

    @Override
    protected void onEnable() {
        guiNode().attachChild(menu);

    }

    @Override
    protected void onDisable() {
        menu.removeFromParent();

    }

    protected abstract void buildContent(Container menu, Application app);

    protected Button addButton(String text, Command<Button> onClick){
        Button b = menu.addChild(new Button(text));
        b.addClickCommands(onClick);
        return b;
    }

    protected Label addLabel(String text){
        return menu.addChild(new Label(text));
    }

    protected TextField addTextField(String text){return menu.addChild(new TextField(text));}

    protected void adjustPosition(float lat, float lon){
        menu.setLocalTranslation(lat, lon, 0);
    }

    protected PlaceHolderText addPlaceHolderText(String text){return menu.addChild(new PlaceHolderText(text));}

    protected void addWarningBanner(String message){getStateManager().attach(new WarningBanner(message));}


    private Node guiNode() {
        return ((SimpleApplication) getApplication()).getGuiNode();
    }

    private void ensureLemurInit(Application app){
        if(!lemurInit){
            GuiGlobals.initialize(app);
            BaseStyles.loadGlassStyle();
            GuiGlobals.getInstance().getStyles().setDefaultStyle(BaseStyles.GLASS);
            lemurInit = true;
        }
    }

    private void defaultPosition(Application app){
        int margin = 20;
        float screenHeight = app.getCamera().getHeight();
        menu.setLocalTranslation(margin, screenHeight - margin, 0);
    }


}

