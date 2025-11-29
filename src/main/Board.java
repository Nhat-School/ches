package main;

import java.awt.Color;
import java.awt.Graphics2D;

public class Board {
    final int MAX_COL = 8;
    final int MAX_ROW = 8;
    public static final int SQUARE_SIZE = 100;
    public static final int HALF_SQUARE_SIZE = SQUARE_SIZE / 2;

    public void draw(Graphics2D g2) {
        Color lightColor = new Color(238, 237, 210);
        Color darkColor = new Color(118, 150, 86);

        boolean lightSquare = true;

        for (int row = 0; row < MAX_ROW; row++) {

            lightSquare = !lightSquare;

            for (int col = 0; col < MAX_COL; col++) {

                if (lightSquare) {
                    g2.setColor(lightColor);
                } else {
                    g2.setColor(darkColor);
                }

                g2.fillRect(col * SQUARE_SIZE, row * SQUARE_SIZE, SQUARE_SIZE, SQUARE_SIZE);

                lightSquare = !lightSquare;
            }
        }
        g2.setColor(new Color(119, 73, 119));
        g2.fillRect(800, 0, 300, 800);

    }
}
