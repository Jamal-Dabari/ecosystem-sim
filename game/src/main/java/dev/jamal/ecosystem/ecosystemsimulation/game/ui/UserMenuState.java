package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.simsilica.lemur.*;
import com.simsilica.lemur.component.QuadBackgroundComponent;
import com.simsilica.lemur.style.BaseStyles;
import com.simsilica.lemur.text.DefaultDocumentModel;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.GeoCoordinate;
import dev.jamal.ecosystem.ecosystemsimulation.game.model.User;
import dev.jamal.ecosystem.ecosystemsimulation.game.services.MarkerService;

public class UserMenuState extends BaseAppState {

    private static boolean lemurInitialized = false;
    private Container menu;
    private final User user;
    private final MarkerService ms;

    public UserMenuState(User user, MarkerService ms) {
        this.user = user;
        this.ms = ms;
    }

    @Override
    protected void initialize(Application app) {
        if(!lemurInitialized){
            GuiGlobals.initialize(app);
            BaseStyles.loadGlassStyle();
            GuiGlobals.getInstance().getStyles().setDefaultStyle(BaseStyles.GLASS);
            lemurInitialized = true;
        }

        menu = new Container();
        menu.setBackground(new QuadBackgroundComponent(new com.jme3.math.ColorRGBA(1f, 2f, 0f, 0.6f)));
        menu.setInsets(new Insets3f(10, 10, 10, 10));
        menu.addChild(new Label(user.getName(), new com.simsilica.lemur.style.ElementId("title")));
        menu.addChild(new Label(user.getAddress(), new com.simsilica.lemur.style.ElementId("title")));

        Button createMarker = menu.addChild(new Button("Add Marker"));
        GeoCoordinate gs = new GeoCoordinate(21f, 22f, 5400f);
        createMarker.addClickCommands(new Command<Button>() {
            @Override
            public void execute(Button source) {

               ms.createMarker(gs);
               Container cs  = new Container();
               cs.setBackground(new QuadBackgroundComponent(new com.jme3.math.ColorRGBA(1f, 2f, 0f, 0.6f)));
               cs.setInsets(new Insets3f(101, 101, 101, 101));
               cs.addChild(new Label("test"));
               cs.addChild(new TextField(new DefaultDocumentModel()));
               guiNode().attachChild(cs);
               cs.setLocalTranslation(400,300, 0);
            }
        });





        int margin = 20;
        float screenHeight = app.getCamera().getHeight();
        menu.setLocalTranslation(margin, screenHeight - margin, 0);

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


    private Node guiNode() {
        return ((SimpleApplication) getApplication()).getGuiNode();
    }
}
