package dev.jamal.ecosystem.ecosystemsimulation.game.ui.utils;

import com.jme3.math.ColorRGBA;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.core.GuiControl;
import com.simsilica.lemur.focus.FocusChangeEvent;
import com.simsilica.lemur.focus.FocusChangeListener;


public class PlaceHolderText extends TextField {
    private final String placeholder;
    private boolean showing = true;

    public PlaceHolderText(String placeholder) {
        super(placeholder);
        this.placeholder = placeholder;
        setColor(ColorRGBA.Gray);

        // TextField itself is not a FocusTarget; focus lives on its GuiControl.
        // Register a listener there instead of overriding focusGained/focusLost.
        getControl(GuiControl.class).addFocusChangeListener(new FocusChangeListener() {
            @Override
            public void focusGained(FocusChangeEvent event) {
                if (showing) {
                    setText("");
                    setColor(ColorRGBA.White);
                    showing = false;
                }
            }

            @Override
            public void focusLost(FocusChangeEvent event) {
                if (getText().isEmpty()) {
                    setText(placeholder);
                    setColor(ColorRGBA.Gray);
                    showing = true;
                }
            }
        });
    }


    public String getValue() {
        return showing ? "" : getText();
    }


}
