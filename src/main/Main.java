package main;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String[] options = {"Player vs Player", "Player vs Stupid AI"};
            int choice = JOptionPane.showOptionDialog(null, "Choose game mode:", "Chess Mode", 
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            boolean aiMode = (choice == 1);  
            JFrame window = new JFrame("Simple Chess Application");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);
            GamePanel gp = new GamePanel(aiMode);
            window.add(gp);
            window.pack();

            window.setLocationRelativeTo(null);
            window.setVisible(true);

            gp.launchGame();
        });
    }
}