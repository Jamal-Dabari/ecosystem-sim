package dev.jamal.ecosystem.ecosystemsimulation.game.ui.Views;

import com.jme3.app.Application;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Container;
import dev.jamal.ecosystem.ecosystemsimulation.game.ui.InputMenu;

import java.util.List;

public class NewsView extends InputMenu implements ActionListener {
    private InputManager inputManager;
    private List<Spatial> currentWorld;
    private Node rootNode;

    private static final String TOGGLE = "News_Toggle";

    public NewsView() {
        super("News");
    }

    @Override
    protected void initialize(Application app) {
        // Let InputMenu build the Lemur menu (this calls buildContent below).
        super.initialize(app);
        this.inputManager = app.getInputManager();
//        this.rootNode = app.getRoot
        if (!inputManager.hasMapping(TOGGLE)) {
            inputManager.addMapping(TOGGLE, new KeyTrigger(KeyInput.KEY_0));
        }
        inputManager.addListener(this, TOGGLE);

        // Start hidden; the toggle key reveals it.
        setEnabled(false);
    }

    @Override
    protected void buildContent(Container menu, Application app) {
        addLabel("GEEEEEEEEEEE");
    }

    @Override
    protected void onEnable() {
        // Attaches the Lemur menu to the GUI viewport.
        super.onEnable();
    }

    @Override
    protected void onDisable() {
        // Detaches the Lemur menu from the GUI viewport.
        super.onDisable();
    }

    @Override
    protected void cleanup(Application app) {
        super.cleanup(app);
        inputManager.removeListener(this);
        if (inputManager.hasMapping(TOGGLE)) {
            inputManager.deleteMapping(TOGGLE);
        }
    }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        // Toggle visibility on key-down only (ignore the key-up event).
        if (TOGGLE.equals(name) && isPressed) {
            setEnabled(!isEnabled());
        }
    }


    private void removeCurrentScreen(){
        for (Spatial spatial : currentWorld) {

        }

    }
}
