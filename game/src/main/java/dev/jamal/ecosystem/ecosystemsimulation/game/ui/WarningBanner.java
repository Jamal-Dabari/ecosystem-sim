package dev.jamal.ecosystem.ecosystemsimulation.game.ui;

import com.jme3.app.Application;
import com.simsilica.lemur.Container;

public class WarningBanner extends InputMenu {

    private String warningMessage;

    public WarningBanner(String warning) {
        super("Warning");
        this.warningMessage = warning;

    }


    @Override
    protected void buildContent(Container menu, Application app) {
        addLabel(warningMessage);
        addButton("OK", source -> {
            getStateManager().detach(this);
        });
        adjustPosition((float) app.getCamera().getWidth() / 2, (float) app.getCamera().getHeight() / 2 );
    }
}
