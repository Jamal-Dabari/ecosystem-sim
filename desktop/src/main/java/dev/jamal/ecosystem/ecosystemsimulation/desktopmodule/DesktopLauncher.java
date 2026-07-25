package dev.jamal.ecosystem.ecosystemsimulation.desktopmodule;

import dev.jamal.ecosystem.ecosystemsimulation.game.EcosystemSimulation;
import com.jme3.system.AppSettings;

/**
 * Used to launch a jme application in desktop environment
 *
 */
public class DesktopLauncher {
  public static void main(String[] args) {
    final EcosystemSimulation game = new EcosystemSimulation();

    final AppSettings appSettings = new AppSettings(true);
    appSettings.setResolution(1000, 600);
    appSettings.setTitle("EcoSim");
    appSettings.setSamples(4);
    appSettings.setGammaCorrection(true);
//    appSettings.setFullscreen(true);
    appSettings.setResizable(true);
    appSettings.setUseJoysticks(true);

    game.setSettings(appSettings);
    game.setShowSettings(false); // Settings dialog not supported on mac
    game.start();
  }
}
