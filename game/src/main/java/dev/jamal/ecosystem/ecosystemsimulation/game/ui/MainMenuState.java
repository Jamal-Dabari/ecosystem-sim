package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Command;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.DefaultRangedValueModel;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.Insets3f;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.RangedValueModel;
import com.simsilica.lemur.Slider;
import com.simsilica.lemur.component.QuadBackgroundComponent;
import com.simsilica.lemur.core.VersionedReference;
import com.simsilica.lemur.style.BaseStyles;

/**
 * A BASIC MENU BUILT WITH LEMUR — read top to bottom as a learning reference.
 *
 * <p>Why Lemur and not "imgui"? This project is a jMonkeyEngine game, and Lemur
 * ({@code com.simsilica:lemur}) is the UI toolkit built for jMonkeyEngine. It is
 * already a dependency of the {@code game} module, needs no OpenGL/context hacks,
 * and — like Dear ImGui — is a lightweight, code-first way to throw a menu on the
 * screen. So the *ideas* you'd learn from imgui (build UI in code, wire buttons to
 * callbacks, read widget values each frame) all transfer directly.
 *
 * <p>THE BIG PICTURE — three concepts to take away:
 * <ol>
 *   <li><b>AppState</b> = a self-contained, attachable chunk of game behaviour.
 *       jMonkeyEngine calls its lifecycle methods for you (see the @Override's
 *       below). This whole menu is one AppState, so turning it on/off is a single
 *       {@code stateManager.attach(...)} / {@code detach(...)} call.</li>
 *   <li><b>Lemur GUI</b> = you create widgets (Label, Button, Checkbox, Slider),
 *       put them in a Container (which lays them out), and add that Container to
 *       the app's {@code guiNode} — a special 2D overlay drawn on top of the 3D
 *       scene in screen pixels.</li>
 *   <li><b>Commands & VersionedReference</b> = two ways to react to the user.
 *       A Command is a click callback (push model). A VersionedReference lets you
 *       poll a value each frame and notice when it changed (pull model) — used
 *       here for the slider.</li>
 * </ol>
 *
 * <p>To use it, attach it once during app startup:
 * {@code stateManager.attach(new MainMenuState());}
 */
public class MainMenuState extends BaseAppState {

    /**
     * Guards the one-time Lemur setup so it is safe even if several AppStates
     * want to use Lemur. {@link GuiGlobals#initialize} may only run once per app.
     */
    private static boolean lemurInitialized = false;

    /** The root panel that holds every widget. We add/remove THIS to show/hide the menu. */
    private Container menu;

    /** Live in-memory state the widgets drive. In a real game you'd read these elsewhere. */
    private boolean rotateEarth = true;
    private float rotationSpeed = 1.0f;

    /**
     * A "versioned reference" to the slider's value. Each frame we ask it
     * "did you change since I last looked?" — that is how we read a Slider.
     * Sliders don't have a click callback the way Buttons do; you poll them.
     */
    private VersionedReference<Double> speedRef;

    // ---------------------------------------------------------------------
    // AppState lifecycle. jMonkeyEngine calls these; you never call them yourself.
    // Order over a lifetime: initialize -> onEnable -> (update each frame) ->
    //                        onDisable -> cleanup.
    // ---------------------------------------------------------------------

    /**
     * Called ONCE, the first frame after this state is attached. This runs on the
     * render thread with the OpenGL context ready, so it's the correct place to
     * build UI. Build everything here; just show/hide it in onEnable/onDisable.
     */
    @Override
    protected void initialize(Application app) {

        // (1) One-time Lemur bootstrap: hook Lemur into the app's input/mouse-picking
        //     and load a ready-made visual theme ("glass"). Without a default style,
        //     widgets render as invisible/unstyled boxes.
        if (!lemurInitialized) {
            GuiGlobals.initialize(app);          // wires Lemur into input + guiNode
            BaseStyles.loadGlassStyle();         // ships inside the lemur jar
            GuiGlobals.getInstance().getStyles().setDefaultStyle(BaseStyles.GLASS);
            lemurInitialized = true;
        }

        // (2) Create the container. By default a Container stacks its children in a
        //     vertical column (a "spring grid" layout), which is exactly what we want
        //     for a simple menu.
        menu = new Container();

        // Give it a semi-transparent dark background and some inner padding so the
        // text isn't jammed against the edges. Insets3f are top,left,bottom,right.
        menu.setBackground(new QuadBackgroundComponent(new com.jme3.math.ColorRGBA(0f, 0f, 0f, 0.6f)));
        menu.setInsets(new Insets3f(10, 10, 10, 10));

        // (3) Add widgets, top to bottom. Each addChild() appends one row.

        // A Label is just non-interactive text. Passing an ElementId "title" lets the
        // style make it look like a heading (bigger font in the glass style).
        menu.addChild(new Label("Ecosystem Simulation", new com.simsilica.lemur.style.ElementId("title")));

        // --- A Button with a click Command (the "push" callback style) ---
        Button play = menu.addChild(new Button("Play"));
        play.addClickCommands(new Command<Button>() {
            @Override
            public void execute(Button source) {
                // This runs on click. In a real game you'd start/resume the sim here.
                System.out.println("[Menu] Play clicked");
            }
        });

        // --- A Checkbox toggles a boolean. It also uses a click Command. ---
        Checkbox rotate = menu.addChild(new Checkbox("Rotate Earth"));
        rotate.setChecked(rotateEarth);          // start in sync with our field
        rotate.addClickCommands(source -> {      // lambda = shorter Command
            // A Checkbox IS-A Button, so its "checked" state has already flipped by
            // the time this fires; we just copy it into our own field.
            rotateEarth = ((Checkbox) source).isChecked();
            System.out.println("[Menu] Rotate Earth = " + rotateEarth);
        });

        // --- A Slider produces a value in a range. Read it by POLLING (see update). ---
        menu.addChild(new Label("Rotation speed"));
        // DefaultRangedValueModel(min, max, initialValue). Axis.X = horizontal slider.
        RangedValueModel speedModel = new DefaultRangedValueModel(0.0, 3.0, rotationSpeed);
        menu.addChild(new Slider(speedModel, Axis.X));
        // Grab a reference we can check each frame to detect changes.
        speedRef = speedModel.createReference();

        // --- Quit button: stops the whole application. ---
        Button quit = menu.addChild(new Button("Quit"));
        quit.addClickCommands(source -> getApplication().stop());

        // (4) Position the container on screen. The guiNode uses PIXELS, with the
        //     ORIGIN AT THE BOTTOM-LEFT and Y growing upward. A GUI element is
        //     anchored by its OWN top-left corner. So to pin the menu near the top
        //     of the window we set y = screenHeight - margin.
        int margin = 20;
        float screenHeight = app.getCamera().getHeight();
        menu.setLocalTranslation(margin, screenHeight - margin, 0);
    }

    /**
     * Called ONCE when the app shuts down (or the state is detached permanently).
     * Undo anything from initialize(). Here there's nothing native to free — Lemur
     * cleans up with the scene graph — so this is intentionally empty.
     */
    @Override
    protected void cleanup(Application app) {
        // nothing to release
    }

    /**
     * Called every time the state becomes ENABLED (including right after initialize).
     * This is our "show the menu" hook: add the container to the guiNode overlay.
     */
    @Override
    protected void onEnable() {
        guiNode().attachChild(menu);
    }

    /**
     * Called every time the state becomes DISABLED. Our "hide the menu" hook: pull
     * the container back out of the guiNode. initialize() already built it, so
     * re-enabling later is instant.
     */
    @Override
    protected void onDisable() {
        menu.removeFromParent();
    }

    /**
     * Called every frame WHILE ENABLED. This is where we poll the slider. Buttons
     * push to us via Commands, but sliders we pull from here.
     *
     * @param tpf "time per frame" — seconds since the last frame.
     */
    @Override
    public void update(float tpf) {
        // update() returns true only when the value changed since we last checked,
        // so we don't spam the console every frame.
        if (speedRef != null && speedRef.update()) {
            rotationSpeed = speedRef.get().floatValue();
            System.out.println("[Menu] Rotation speed = " + rotationSpeed);
        }
    }

    // ---------------------------------------------------------------------
    // Small helper + accessors.
    // ---------------------------------------------------------------------

    /** The 2D overlay node every GUI element lives under. */
    private Node guiNode() {
        return ((SimpleApplication) getApplication()).getGuiNode();
    }

    /** Other game code could read these to actually apply the menu's settings. */
    public boolean isRotateEarth() {
        return rotateEarth;
    }

    public float getRotationSpeed() {
        return rotationSpeed;
    }
}
