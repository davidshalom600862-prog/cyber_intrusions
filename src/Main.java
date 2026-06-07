import javax.swing.JFrame;

public class Main {
    public static void main(String[] args) {
JFrame window = new JFrame();
window.setTitle("cyber Intrusions");
window.setExtendedState(JFrame.MAXIMIZED_BOTH);
window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
//window.setLocationRelativeTo(null);
MenuScreen menu = new MenuScreen(window);
window.add(menu);
        window.setVisible(true);
    }
}