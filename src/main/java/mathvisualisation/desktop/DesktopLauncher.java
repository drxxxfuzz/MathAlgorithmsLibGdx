package mathvisualisation.desktop;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import mathvisualisation.MathVisualisation;

public final class DesktopLauncher {
    private DesktopLauncher() {}

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        new Lwjgl3Application(new Game() {
            private final MathVisualisation visualisation = new MathVisualisation();

            @Override
            public void create() {
                setScreen(visualisation);
            }

            @Override
            public void dispose() {
                setScreen(null);
                visualisation.dispose();
            }
        }, configuration());
    }

    static Lwjgl3ApplicationConfiguration configuration() {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("");
        config.setWindowedMode(MathVisualisation.WIDTH, MathVisualisation.HEIGHT);
        config.setWindowSizeLimits(860, 435, -1, -1);
        config.setBackBufferConfig(8, 8, 8, 8, 0, 0, 4);
        config.setForegroundFPS(60);
        config.useVsync(true);
        config.disableAudio(true);
        return config;
    }
}
